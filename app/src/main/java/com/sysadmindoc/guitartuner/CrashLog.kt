package com.sysadmindoc.guitartuner

import android.content.Context
import android.os.Build
import java.io.File
import java.time.Instant

/**
 * Keeps the last few crashes in the app's private storage so a user can attach one to a bug
 * report. Nothing is sent anywhere. Exception messages are left out on purpose: they can carry
 * text the user typed (a tuning name, say), and the class names and line numbers are enough.
 */
object CrashLog {
    const val MaxCrashes = 5
    private const val FolderName = "crashes"
    private const val FilePrefix = "crash-"

    /** Called from the Application's attachBaseContext, before anything else can crash. */
    fun install(context: Context) {
        // Robolectric builds the Application for every test. Its handler isn't ours to replace.
        if (Build.FINGERPRINT == "robolectric") return
        val folder = folder(context)
        val appVersion = appVersion(context)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                record(folder, appVersion, androidVersion(), thread.name, error, System.currentTimeMillis())
            } catch (_: Exception) {
                // A full disk can't stop the crash from reaching the system handler below.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Writes one crash report and keeps only the newest [MaxCrashes]. */
    fun record(
        folder: File,
        appVersion: String,
        androidVersion: String,
        threadName: String,
        error: Throwable,
        timeMillis: Long,
    ): File {
        folder.mkdirs()
        val report = buildString {
            appendLine("GuitarTuner $appVersion")
            appendLine(androidVersion)
            appendLine("Time: ${Instant.ofEpochMilli(timeMillis)}")
            appendLine("Thread: $threadName")
            appendLine()
            appendThrowable(error, prefix = "")
        }
        val file = File(folder, "$FilePrefix$timeMillis.txt")
        file.writeText(report)
        reports(folder).drop(MaxCrashes).forEach { it.delete() }
        return file
    }

    fun folder(context: Context): File = File(context.filesDir, FolderName)

    /** Newest first. */
    fun reports(folder: File): List<File> =
        folder.listFiles { file -> file.name.startsWith(FilePrefix) }
            ?.sortedByDescending { it.name.removePrefix(FilePrefix).removeSuffix(".txt").toLongOrNull() ?: 0L }
            ?: emptyList()

    /** Every kept report in one block of text, newest first, ready to share. */
    fun combinedText(folder: File): String =
        reports(folder).joinToString(separator = "\n----\n\n") { it.readText() }

    fun deleteAll(folder: File) {
        reports(folder).forEach { it.delete() }
    }

    private fun StringBuilder.appendThrowable(error: Throwable, prefix: String) {
        appendLine("$prefix${error.javaClass.name}")
        error.stackTrace.forEach { appendLine("    at $it") }
        val cause = error.cause
        if (cause != null && cause !== error) appendThrowable(cause, prefix = "Caused by: ")
    }

    private fun appVersion(context: Context): String = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        "${info.versionName} ($code)"
    } catch (_: Exception) {
        "unknown version"
    }

    private fun androidVersion(): String =
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}"
}

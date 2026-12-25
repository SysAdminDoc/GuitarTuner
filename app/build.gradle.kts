import com.android.build.api.artifact.SingleArtifact
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.util.Locale

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.cyclonedx.bom")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.sysadmindoc.guitartuner"
    compileSdk = 37
    // Compose 1.13 (BOM 2026.12.00) only compiles against Android 37.1 or newer.
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.sysadmindoc.guitartuner"
        minSdk = 26
        targetSdk = 37
        versionCode = 8
        versionName = "0.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    val releaseKeystorePath = providers.environmentVariable("GUITARTUNER_KEYSTORE_PATH")
    val releaseKeystorePassword = providers.environmentVariable("GUITARTUNER_KEYSTORE_PASSWORD")
    val releaseKeyAlias = providers.environmentVariable("GUITARTUNER_KEY_ALIAS")
    val releaseKeyPassword = providers.environmentVariable("GUITARTUNER_KEY_PASSWORD")
    val hasReleaseSigning = listOf(
        releaseKeystorePath,
        releaseKeystorePassword,
        releaseKeyAlias,
        releaseKeyPassword,
    ).all { it.orNull?.isNotBlank() == true }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath.get())
                storePassword = releaseKeystorePassword.get()
                keyAlias = releaseKeyAlias.get()
                keyPassword = releaseKeyPassword.get()
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }

        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildTypes.configureEach {
        vcsInfo {
            include = false
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            // Robolectric renders the Compose screens on the JVM and needs the merged resources.
            isIncludeAndroidResources = true
            all { it.maxHeapSize = "1024m" }
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    // Installs the bundled baseline profile on first launch; sideloaded installs get no other way.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")

    baselineProfile(project(":baselineprofile"))
}

// The SBOM lists what ships in the release APK. Left unscoped, the task walks every
// configuration (lint, R8, compiler tooling) and resolves hundreds of build-tool POMs
// that gradle/verification-metadata.xml rightly doesn't cover. Plugin 3.x builds the
// app's own (direct) SBOM first and aggregates it; both are written as JSON only.
// Without these the SBOM names its root component "app", version "unspecified".
tasks.withType<org.cyclonedx.gradle.BaseCyclonedxTask>().configureEach {
    componentGroup = "com.sysadmindoc"
    componentName = "GuitarTuner"
    componentVersion = android.defaultConfig.versionName
    projectType = org.cyclonedx.model.Component.Type.APPLICATION
}

tasks.cyclonedxDirectBom {
    includeConfigs = listOf("releaseRuntimeClasspath")
    xmlOutput.convention(null as RegularFile?)
}

tasks.cyclonedxBom {
    xmlOutput.convention(null as RegularFile?)
}

androidComponents {
    onVariants(selector().all()) { variant ->
        val variantName = variant.name.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
        val verifyManifestTask = tasks.register<VerifyMergedManifestPermissionsTask>(
            "verify${variantName}MergedManifestPermissions",
        ) {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        tasks.named("check").configure {
            dependsOn(verifyManifestTask)
        }
    }
}

abstract class VerifyMergedManifestPermissionsTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifestText = mergedManifest.get().asFile.readText()
        val permissions = Regex("""<uses-permission(?:-sdk-\d+)?\s+[^>]*android:name="([^"]+)"""")
            .findAll(manifestText)
            .map { it.groupValues[1] }
            .filter { it.startsWith("android.permission.") }
            .toSet()

        val requiredPermission = "android.permission.RECORD_AUDIO"
        val unexpectedPermissions = permissions - requiredPermission
        if (requiredPermission !in permissions) {
            throw GradleException("Merged manifest must declare $requiredPermission.")
        }
        if (unexpectedPermissions.isNotEmpty()) {
            throw GradleException(
                "Merged manifest declares disallowed Android permissions: " +
                    unexpectedPermissions.sorted().joinToString(),
            )
        }
        if (Regex("""android:foregroundServiceType="[^"]*\bmicrophone\b[^"]*"""")
                .containsMatchIn(manifestText)
        ) {
            throw GradleException("Microphone foreground services are not allowed for the MVP tuner.")
        }
    }
}

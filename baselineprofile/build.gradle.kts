plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.sysadmindoc.guitartuner.baselineprofile"
    compileSdk = 37
    compileSdkMinor = 2
    targetProjectPath = ":app"

    defaultConfig {
        // Profile collection without root needs Android 9 or newer.
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

// Generation and the startup benchmark run on a real phone. Set ANDROID_SERIAL
// first: connected tasks install on every attached device and uninstall after.
baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.4.1")
}

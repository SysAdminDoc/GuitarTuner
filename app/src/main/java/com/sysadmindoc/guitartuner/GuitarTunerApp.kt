package com.sysadmindoc.guitartuner

import android.app.Application
import android.content.Context

class GuitarTunerApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        CrashLog.install(this)
    }
}

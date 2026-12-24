package com.kushal.lumen

import android.app.Application
import com.kushal.lumen.engine.LumenRuntime

class LumenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LumenRuntime.init(this)
    }
}

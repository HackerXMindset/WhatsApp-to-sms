package dev.nokiabridge

import android.app.Application
import dev.nokiabridge.core.Store

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}

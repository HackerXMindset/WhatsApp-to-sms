package io.github.hackerxmindset.bridge

import android.app.Application
import io.github.hackerxmindset.bridge.core.Store

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}

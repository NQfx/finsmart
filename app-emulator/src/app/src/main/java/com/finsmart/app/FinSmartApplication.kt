package com.finsmart.app

import android.app.Application
import com.finsmart.app.core.AppContainer

class FinSmartApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

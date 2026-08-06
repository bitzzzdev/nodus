package com.nodus.app

import android.app.Application
import com.nodus.app.di.AppContainer

class NodusApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
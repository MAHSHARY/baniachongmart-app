package com.baniachongmart.app

import android.app.Application

class BaniachongMartApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: BaniachongMartApp
            private set
    }
}

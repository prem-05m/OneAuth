package com.oneauth.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OneAuthApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // SQLCipher is initialized lazily via Room's SupportFactory
        // Security provider loaded by CryptoManager on first use
    }
}

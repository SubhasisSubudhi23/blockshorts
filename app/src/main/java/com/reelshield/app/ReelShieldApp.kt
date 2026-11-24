package com.reelshield.app

import android.app.Application

class ReelShieldApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: ReelShieldApp
            private set
    }
}

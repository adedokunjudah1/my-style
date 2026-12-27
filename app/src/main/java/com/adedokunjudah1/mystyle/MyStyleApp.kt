package com.adedokunjudah1.mystyle

import android.app.Application

class MyStyleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        JobStore.init(this)
        Notifications.createChannels(this)
    }
}

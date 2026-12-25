package com.example

import android.app.Application
import com.example.data.worker.VybeTransferService

class VybeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        VybeTransferService.ensureNotificationChannel(this)
        container = AppContainer(this)
    }
}

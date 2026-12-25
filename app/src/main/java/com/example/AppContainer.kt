package com.example

import android.content.Context
import com.example.clipboard.ClipboardMonitor
import com.example.data.backend.BackendClient
import com.example.data.engine.EngineRouter
import com.example.data.engine.LocalMediaEngine
import com.example.data.local.VybeDatabase
import com.example.data.local.VybePreferences
import com.example.data.repository.VybeRepository
import com.example.player.VybePlayerController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: VybeDatabase = VybeDatabase.getInstance(appContext)
    val preferences: VybePreferences = VybePreferences(appContext)
    val localEngine: LocalMediaEngine = LocalMediaEngine(appContext)
    val backendClient: BackendClient = BackendClient()
    val engineRouter: EngineRouter = EngineRouter(localEngine, backendClient)
    val repository: VybeRepository = VybeRepository(
        context = appContext,
        database = database,
        preferences = preferences,
        localEngine = localEngine,
        backendClient = backendClient,
        engineRouter = engineRouter,
    )
    val clipboardMonitor: ClipboardMonitor = ClipboardMonitor(appContext)
    val playerController: VybePlayerController = VybePlayerController(appContext)
}

package ru.eventnearby

import android.app.Application
import org.osmdroid.config.Configuration
import java.io.File

class EventNearbyApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        val configuration = Configuration.getInstance()
        configuration.userAgentValue = packageName
        configuration.osmdroidBasePath = File(cacheDir, "osmdroid")
        configuration.osmdroidTileCache = File(cacheDir, "osmdroid/tiles")

        container = AppContainer(this)
    }
}
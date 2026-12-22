package com.shinobilegacy.rpg

import android.app.Application
import com.shinobilegacy.rpg.di.AppContainer

class ShinobiLegacyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

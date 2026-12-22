package com.shinobilegacy.rpg.di

import android.content.Context
import com.shinobilegacy.rpg.data.backup.SaveBackupManager
import com.shinobilegacy.rpg.data.content.ContentAssetLoader
import com.shinobilegacy.rpg.data.local.ShinobiDatabase
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.domain.repository.SettingsRepository
import java.io.File

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: ShinobiDatabase by lazy {
        ShinobiDatabase.build(appContext)
    }

    val contentAssetLoader: ContentAssetLoader by lazy {
        ContentAssetLoader(appContext)
    }

    val backupManager: SaveBackupManager by lazy {
        SaveBackupManager(File(appContext.filesDir, "backups"))
    }

    val saveRepository: SaveRepository by lazy {
        SaveRepository(
            database = database,
            contentLoader = contentAssetLoader,
            backupManager = backupManager
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }
}

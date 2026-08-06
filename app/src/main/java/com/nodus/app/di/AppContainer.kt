package com.nodus.app.di

import android.content.Context
import com.nodus.app.data.NodusRepository
import com.nodus.app.data.PhotoStore
import com.nodus.app.data.SettingsRepository
import com.nodus.app.data.db.NodusDatabase

/** Simple manual dependency-injection container. */
class AppContainer(context: Context) {

    private val database: NodusDatabase = NodusDatabase.build(context)

    val settingsRepository: SettingsRepository = SettingsRepository(context)
    val photoStore: PhotoStore = PhotoStore(context)

    val repository: NodusRepository = NodusRepository(
        folderDao = database.folderDao(),
        boardDao = database.boardDao(),
        blockDao = database.blockDao(),
        connectionDao = database.connectionDao(),
    )
}
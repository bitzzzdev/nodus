package com.nodus.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.Board
import com.nodus.app.domain.model.Connection
import com.nodus.app.domain.model.Folder

@Database(
    entities = [
        Folder::class,
        Board::class,
        Block::class,
        Connection::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class NodusDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun boardDao(): BoardDao
    abstract fun blockDao(): BlockDao
    abstract fun connectionDao(): ConnectionDao

    companion object {
        fun build(context: Context): NodusDatabase =
            Room.databaseBuilder(context, NodusDatabase::class.java, "nodus.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
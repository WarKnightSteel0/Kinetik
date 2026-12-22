package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.MediaItemEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistItemCrossRef

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistItemCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KinetikDatabase : RoomDatabase() {
    abstract fun kinetikDao(): KinetikDao

    companion object {
        @Volatile
        private var INSTANCE: KinetikDatabase? = null

        fun getInstance(context: Context): KinetikDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KinetikDatabase::class.java,
                    "kinetik_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

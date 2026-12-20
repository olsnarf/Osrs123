package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    PlayerProfileEntity::class,
    ContainerSlotEntity::class,
    SkillProgressEntity::class,
    WorldSpawnEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ElvargDatabase : RoomDatabase() {
  abstract fun dao(): ElvargDao

  companion object {
    @Volatile
    private var INSTANCE: ElvargDatabase? = null

    fun getInstance(context: Context): ElvargDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ElvargDatabase::class.java,
          "elvarg_317.db",
        ).build().also { INSTANCE = it }
      }
  }
}

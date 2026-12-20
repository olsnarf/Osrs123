package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ElvargDao {
  @Query("SELECT * FROM player_profile WHERE id = 1")
  fun observeProfile(): Flow<PlayerProfileEntity?>

  @Query("SELECT * FROM player_profile WHERE id = 1")
  suspend fun getProfile(): PlayerProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: PlayerProfileEntity)

  @Query("SELECT * FROM container_slot ORDER BY containerType, slotIndex")
  suspend fun getAllSlots(): List<ContainerSlotEntity>

  @Query("DELETE FROM container_slot")
  suspend fun clearSlots()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSlots(slots: List<ContainerSlotEntity>)

  @Query("SELECT * FROM skill_progress ORDER BY skillId")
  suspend fun getAllSkills(): List<SkillProgressEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSkills(skills: List<SkillProgressEntity>)

  @Query("SELECT * FROM world_spawn ORDER BY uid")
  suspend fun getAllSpawns(): List<WorldSpawnEntity>

  @Query("DELETE FROM world_spawn")
  suspend fun clearSpawns()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSpawns(spawns: List<WorldSpawnEntity>)

  @Query("DELETE FROM player_profile")
  suspend fun clearProfile()

  @Query("DELETE FROM skill_progress")
  suspend fun clearSkills()
}

package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
  @PrimaryKey val id: Int = 1,
  val playerName: String,
  val clanChannel: String,
  val posX: Int,
  val posY: Int,
  val posZ: Int,
  val currentHp: Int,
  val runEnergy: Int,
  val isRunning: Boolean,
  val tickIntervalMs: Long,
  val updatedAtMs: Long,
)

@Entity(tableName = "container_slot", primaryKeys = ["containerType", "slotIndex"])
data class ContainerSlotEntity(
  val containerType: String, // "INV", "EQ", "BANK"
  val slotIndex: Int,
  val itemId: Int,
  val amount: Int,
)

@Entity(tableName = "skill_progress")
data class SkillProgressEntity(
  @PrimaryKey val skillId: Int,
  val currentLevel: Int,
  val maxLevel: Int,
  val experience: Int,
)

@Entity(tableName = "world_spawn")
data class WorldSpawnEntity(
  @PrimaryKey(autoGenerate = true) val uid: Long = 0,
  val spawnKind: String, // "NPC" or "OBJ"
  val defId: Int,
  val name: String,
  val posX: Int,
  val posY: Int,
  val posZ: Int,
)

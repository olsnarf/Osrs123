package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.engine.GameState
import com.example.game.model.Hitmask
import com.example.game.model.NpcRole
import com.example.game.model.Position
import com.example.game.model.TileType
import com.example.game.model.WorldObjectKind
import com.example.game.movement.RegionClipping
import com.example.game.teleport.TabData
import com.example.ui.components.CompactBannerChip
import com.example.ui.components.DialogueParchmentBox
import com.example.ui.components.StatOrbRow
import com.example.ui.theme.AltarGold
import com.example.ui.theme.AncientAltarViolet
import com.example.ui.theme.CastleFloor
import com.example.ui.theme.CastleWall
import com.example.ui.theme.EnergyAmber
import com.example.ui.theme.FarmSoil
import com.example.ui.theme.FurnaceGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GrassAlt
import com.example.ui.theme.GrassBase
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.HitBlueBlock
import com.example.ui.theme.HitPurpleDisease
import com.example.ui.theme.MagicAzure
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.PathStone
import com.example.ui.theme.PoisonLime
import com.example.ui.theme.PrayerCyan
import com.example.ui.theme.StoneVoid
import com.example.ui.theme.TreeCanopy
import com.example.ui.theme.TreeHighlight
import com.example.ui.theme.WaterEdge
import com.example.ui.theme.WaterRiver
import com.example.ui.theme.WildernessAsh
import com.example.ui.theme.WildernessAshAlt
import com.example.ui.theme.WildernessDitch
import com.example.ui.theme.WildernessEmber
import com.example.ui.theme.WoodBridge

@Composable
fun WorldScreen(
  state: GameState,
  clipping: RegionClipping,
  onWalkTo: (Int, Int) -> Unit,
  onInteractNpc: (Long) -> Unit,
  onInteractObject: (com.example.game.model.WorldObject) -> Unit,
  onPickupGroundItem: (Long) -> Unit,
  onToggleRun: () -> Unit,
  onToggleSpecial: () -> Unit,
  onStepTick: () -> Unit,
  onQuickTab: (TabData) -> Unit,
  onOpenBank: () -> Unit,
  onOpenShop: () -> Unit,
  onAdvanceDialogue: () -> Unit,
  onSelectDialogueOption: (String) -> Unit,
  onDismissDialogue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var cameraCenterX by remember { mutableStateOf(state.playerPosition.x.toFloat()) }
  var cameraCenterY by remember { mutableStateOf(state.playerPosition.y.toFloat()) }
  var followPlayer by remember { mutableStateOf(true) }
  val textMeasurer = rememberTextMeasurer()

  val activeCenterX = if (followPlayer) state.playerPosition.x.toFloat() else cameraCenterX
  val activeCenterY = if (followPlayer) state.playerPosition.y.toFloat() else cameraCenterY

  Box(modifier = modifier.fillMaxSize().background(StoneVoid)) {
    // Full-bleed interactive Lumbridge Canvas tile map
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .testTag("lumbridge_map_canvas")
        .pointerInput(Unit) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            val tilePx = (size.width / 15f).coerceIn(48f, 96f)
            if (followPlayer) {
              cameraCenterX = state.playerPosition.x.toFloat()
              cameraCenterY = state.playerPosition.y.toFloat()
              followPlayer = false
            }
            cameraCenterX = (cameraCenterX - dragAmount.x / tilePx).coerceIn(
              RegionClipping.MIN_X.toFloat(),
              RegionClipping.MAX_X.toFloat(),
            )
            cameraCenterY = (cameraCenterY + dragAmount.y / tilePx).coerceIn(
              RegionClipping.MIN_Y.toFloat(),
              RegionClipping.MAX_Y.toFloat(),
            )
          }
        }
        .pointerInput(state.npcs, state.objects, state.groundItems, activeCenterX, activeCenterY) {
          detectTapGestures { tap ->
            val tilePx = (size.width / 15f).coerceIn(48f, 96f)
            val worldX = Math.round(activeCenterX + (tap.x - size.width / 2f) / tilePx)
            val worldY = Math.round(activeCenterY - (tap.y - size.height / 2f) / tilePx)
            val tappedPos = Position(worldX, worldY, 0)

            // Prioritize ground items -> NPCs -> Objects -> Walk
            val ground = state.groundItems.firstOrNull { !it.hasBeenPickedUp && it.position == tappedPos }
            if (ground != null) {
              onPickupGroundItem(ground.uid)
              return@detectTapGestures
            }
            val npc = state.npcs.firstOrNull { it.alive && it.position == tappedPos }
            if (npc != null) {
              onInteractNpc(npc.uid)
              return@detectTapGestures
            }
            val obj = state.objects.firstOrNull { it.position == tappedPos }
            if (obj != null) {
              onInteractObject(obj)
              return@detectTapGestures
            }
            if (clipping.inBounds(worldX, worldY)) {
              onWalkTo(worldX, worldY)
            }
          }
        },
    ) {
      val tilePx = (size.width / 15f).coerceIn(48f, 96f)
      val halfCols = (size.width / tilePx / 2f).toInt() + 2
      val halfRows = (size.height / tilePx / 2f).toInt() + 2
      val minX = (activeCenterX.toInt() - halfCols).coerceAtLeast(RegionClipping.MIN_X)
      val maxX = (activeCenterX.toInt() + halfCols).coerceAtMost(RegionClipping.MAX_X)
      val minY = (activeCenterY.toInt() - halfRows).coerceAtLeast(RegionClipping.MIN_Y)
      val maxY = (activeCenterY.toInt() + halfRows).coerceAtMost(RegionClipping.MAX_Y)

      fun screenOffset(wx: Int, wy: Int): Offset = Offset(
        x = size.width / 2f + (wx - activeCenterX) * tilePx - tilePx / 2f,
        y = size.height / 2f - (wy - activeCenterY) * tilePx - tilePx / 2f,
      )

      // 1. Terrain Tiles
      for (wx in minX..maxX) {
        for (wy in minY..maxY) {
          val tile = clipping.getTile(wx, wy)
          val topLeft = screenOffset(wx, wy)
          val color = when (tile) {
            TileType.GRASS -> GrassBase
            TileType.GRASS_ALT -> GrassAlt
            TileType.PATH -> PathStone
            TileType.CASTLE_FLOOR -> CastleFloor
            TileType.CASTLE_WALL -> CastleWall
            TileType.WATER -> if ((wx + wy + state.serverTick.toInt()) % 3 == 0) WaterEdge else WaterRiver
            TileType.BRIDGE -> WoodBridge
            TileType.FARM -> FarmSoil
            TileType.TREE_TILE -> GrassBase
            TileType.FENCE -> GrassAlt
            TileType.WILDERNESS -> WildernessAsh
            TileType.WILDERNESS_ALT -> WildernessAshAlt
            TileType.WILDERNESS_DITCH -> WildernessDitch
            TileType.WILDERNESS_WALL -> CastleWall
          }
          drawRect(color = color, topLeft = topLeft, size = Size(tilePx + 1f, tilePx + 1f))
          // Subtle tile grid border for classic tactical clarity
          drawRect(
            color = Color.Black.copy(alpha = 0.12f),
            topLeft = topLeft,
            size = Size(tilePx, tilePx),
            style = Stroke(width = 1f),
          )
          // Wall bevel / Tree canopy / Fence rails
          if (tile == TileType.CASTLE_WALL) {
            drawRect(
              color = Color.White.copy(alpha = 0.10f),
              topLeft = topLeft + Offset(2f, 2f),
              size = Size(tilePx - 4f, tilePx * 0.35f),
            )
          } else if (tile == TileType.TREE_TILE) {
            val center = topLeft + Offset(tilePx / 2f, tilePx / 2f)
            drawCircle(color = TreeCanopy, radius = tilePx * 0.44f, center = center)
            drawCircle(color = TreeHighlight, radius = tilePx * 0.25f, center = center - Offset(tilePx * 0.1f, tilePx * 0.1f))
          } else if (tile == TileType.FENCE) {
            drawRect(
              color = WoodBridge,
              topLeft = topLeft + Offset(tilePx * 0.15f, tilePx * 0.38f),
              size = Size(tilePx * 0.7f, tilePx * 0.24f),
            )
          } else if (tile == TileType.WILDERNESS_DITCH) {
            drawRect(
              color = WildernessEmber.copy(alpha = 0.65f),
              topLeft = topLeft + Offset(0f, tilePx * 0.12f),
              size = Size(tilePx, tilePx * 0.12f),
            )
            drawRect(
              color = WildernessEmber.copy(alpha = 0.45f),
              topLeft = topLeft + Offset(0f, tilePx * 0.76f),
              size = Size(tilePx, tilePx * 0.12f),
            )
          }
        }
      }

      // 2. Queued RS317PathFinder path breadcrumbs & destination marker
      state.queuedPath.forEachIndexed { idx, step ->
        val c = screenOffset(step.x, step.y) + Offset(tilePx / 2f, tilePx / 2f)
        if (idx == state.queuedPath.lastIndex) {
          drawCircle(color = GoldBright.copy(alpha = 0.32f), radius = tilePx * 0.36f, center = c)
          drawCircle(color = GoldBright, radius = tilePx * 0.36f, center = c, style = Stroke(width = 3f))
        } else {
          drawCircle(color = GoldPrimary.copy(alpha = 0.55f), radius = tilePx * 0.1f, center = c)
        }
      }

      // 3. Interactive World Objects (including Lumbridge Object #381)
      state.objects.forEach { obj ->
        val topLeft = screenOffset(obj.position.x, obj.position.y)
        val center = topLeft + Offset(tilePx / 2f, tilePx / 2f)
        val col = when (obj.kind) {
          WorldObjectKind.BANK_BOOTH -> GoldPrimary
          WorldObjectKind.ALTAR -> AltarGold
          WorldObjectKind.ANCIENT_ALTAR -> AncientAltarViolet
          WorldObjectKind.PORTAL_14911 -> WildernessEmber
          WorldObjectKind.FURNACE -> FurnaceGlow
          WorldObjectKind.ANVIL -> Color.LightGray
          WorldObjectKind.TEST_OBJECT_381 -> MagicAzure
          WorldObjectKind.OAK_TREE, WorldObjectKind.TREE -> HerbEmerald
          else -> ParchmentLight
        }
        drawRoundRect(
          color = col,
          topLeft = topLeft + Offset(tilePx * 0.14f, tilePx * 0.14f),
          size = Size(tilePx * 0.72f, tilePx * 0.72f),
          cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
          color = StoneVoid.copy(alpha = 0.75f),
          topLeft = topLeft + Offset(tilePx * 0.14f, tilePx * 0.14f),
          size = Size(tilePx * 0.72f, tilePx * 0.72f),
          cornerRadius = CornerRadius(8f, 8f),
          style = Stroke(width = 2f),
        )
        val tag = when (obj.kind) {
          WorldObjectKind.BANK_BOOTH -> "$"
          WorldObjectKind.ALTAR -> "+"
          WorldObjectKind.ANCIENT_ALTAR -> "A*"
          WorldObjectKind.PORTAL_14911 -> "P"
          WorldObjectKind.FURNACE -> "F"
          WorldObjectKind.ANVIL -> "A"
          WorldObjectKind.TEST_OBJECT_381 -> "381"
          WorldObjectKind.OAK_TREE, WorldObjectKind.TREE -> "T"
          else -> "O"
        }
        val measured = textMeasurer.measure(
          tag,
          style = TextStyle(color = StoneVoid, fontWeight = FontWeight.Bold, fontSize = 11.sp),
        )
        drawText(measured, topLeft = center - Offset(measured.size.width / 2f, measured.size.height / 2f))
      }

      // 4. Ground Items (classic red dot / gold pill)
      state.groundItems.filter { !it.hasBeenPickedUp }.forEach { g ->
        val center = screenOffset(g.position.x, g.position.y) + Offset(tilePx / 2f, tilePx / 2f)
        drawCircle(color = if (g.item.id == 995) EnergyAmber else HealthCrimson, radius = tilePx * 0.18f, center = center)
        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = tilePx * 0.18f, center = center, style = Stroke(width = 1.5f))
      }

      // 5. NPCs
      state.npcs.filter { it.alive }.forEach { npc ->
        val topLeft = screenOffset(npc.position.x, npc.position.y)
        val center = topLeft + Offset(tilePx / 2f, tilePx / 2f)
        val bodyColor = when (npc.role) {
          NpcRole.EMBLEM_TRADER -> AncientAltarViolet
          NpcRole.HEALER -> HerbEmerald
          NpcRole.GUIDE -> PrayerCyan
          NpcRole.BANKER -> GoldPrimary
          NpcRole.SHOPKEEPER, NpcRole.ARMOUR_SHOP, NpcRole.RANGE_SHOP, NpcRole.MAGE_SHOP, NpcRole.JEWELRY_SHOP -> EnergyAmber
          NpcRole.DUKE -> MagicAzure
          NpcRole.MONSTER, NpcRole.PKER -> HealthCrimson
          else -> ParchmentLight
        }
        drawCircle(color = StoneVoid.copy(alpha = 0.5f), radius = tilePx * 0.34f, center = center + Offset(0f, 3f))
        drawCircle(color = bodyColor, radius = tilePx * 0.31f, center = center)
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = tilePx * 0.31f, center = center, style = Stroke(width = 2f))

        // Mini HP bar when damaged
        if (npc.currentHp < npc.maxHp) {
          val barW = tilePx * 0.85f
          val barTopLeft = Offset(center.x - barW / 2f, topLeft.y - 10f)
          drawRect(HealthCrimson, barTopLeft, Size(barW, 6f))
          val pct = (npc.currentHp.toFloat() / npc.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
          drawRect(HerbEmerald, barTopLeft, Size(barW * pct, 6f))
        }

        // NPC compact label
        val labelText = if (npc.combatLevel > 0) "${npc.name} (${npc.combatLevel})" else npc.name
        val measured = textMeasurer.measure(
          labelText,
          style = TextStyle(color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 9.sp),
        )
        val lx = center.x - measured.size.width / 2f
        val ly = topLeft.y + tilePx + 1f
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.55f),
          topLeft = Offset(lx - 4f, ly - 1f),
          size = Size(measured.size.width + 8f, measured.size.height + 2f),
          cornerRadius = CornerRadius(4f, 4f),
        )
        drawText(measured, topLeft = Offset(lx, ly))
      }

      // 6. Player dot & ring
      val pTop = screenOffset(state.playerPosition.x, state.playerPosition.y)
      val pCenter = pTop + Offset(tilePx / 2f, tilePx / 2f)
      drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = tilePx * 0.38f, center = pCenter + Offset(0f, 3f))
      drawCircle(color = ParchmentLight, radius = tilePx * 0.34f, center = pCenter)
      drawCircle(color = GoldPrimary, radius = tilePx * 0.34f, center = pCenter, style = Stroke(width = 4f))
      drawCircle(color = GoldPrimary, radius = tilePx * 0.14f, center = pCenter)

      // 7. Hitmask damage splats
      state.hitSplats.forEach { splat ->
        val c = screenOffset(splat.position.x, splat.position.y) + Offset(tilePx / 2f, tilePx * 0.12f)
        val splatColor = when (splat.mask) {
          Hitmask.NONE -> HitBlueBlock
          Hitmask.DARK_GREEN, Hitmask.RED2 -> PoisonLime
          Hitmask.DARK_PURPLE -> HitPurpleDisease
          Hitmask.CRITICAL, Hitmask.DARK_CRIT -> EnergyAmber
          else -> HealthCrimson
        }
        drawCircle(color = splatColor, radius = 18f, center = c)
        drawCircle(color = Color.White, radius = 18f, center = c, style = Stroke(width = 1.5f))
        val m = textMeasurer.measure(
          splat.damage.toString(),
          style = TextStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        )
        drawText(m, topLeft = c - Offset(m.size.width / 2f, m.size.height / 2f))
      }

      // 8. Teleport / Altar graphic pulse
      state.graphicEffects.forEach { g ->
        val c = screenOffset(g.position.x, g.position.y) + Offset(tilePx / 2f, tilePx / 2f)
        drawCircle(color = MagicAzure.copy(alpha = 0.35f), radius = tilePx * 0.65f, center = c)
        drawCircle(color = GoldBright, radius = tilePx * 0.65f, center = c, style = Stroke(width = 2.5f))
      }
    }

    // Top HUD: Lumbridge Header Strip + Stat Orbs + Tick Counter
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Illustrated Lumbridge Banner Card (compact)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.height(62.dp).fillMaxWidth()) {
          Image(
            painter = painterResource(R.drawable.img_edgeville_banner),
            contentDescription = stringResource(R.string.desc_lumbridge_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  listOf(
                    StoneVoid.copy(alpha = 0.90f),
                    StoneVoid.copy(alpha = 0.65f),
                    StoneVoid.copy(alpha = 0.30f),
                  ),
                ),
              ),
          )
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.world_title),
                style = MaterialTheme.typography.titleLarge,
                color = GoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "(${state.playerPosition.x}, ${state.playerPosition.y}) • ${state.pkPoints} PKP" +
                  (if (state.isSkulled) " • SKULLED" else ""),
                style = MaterialTheme.typography.labelSmall,
                color = if (state.isSkulled) WildernessEmber else ParchmentLight,
              )
            }
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
              border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
              modifier = Modifier
                .height(48.dp)
                .clickable(onClick = onStepTick)
                .testTag("world_tick_pill"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (state.isEngineRunning) HerbEmerald else EnergyAmber),
                )
                Text(
                  text = "T${state.serverTick}",
                  style = MaterialTheme.typography.labelMedium,
                  color = GoldBright,
                )
                Icon(
                  imageVector = Icons.Filled.SkipNext,
                  contentDescription = stringResource(R.string.desc_step_tick),
                  tint = GoldBright,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      // Orbs + Quick Actions Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatOrbRow(
          hp = state.currentHp,
          maxHp = state.maxHp,
          prayer = state.currentPrayer,
          maxPrayer = state.maxPrayer,
          runEnergy = state.runEnergy,
          isRunning = state.isRunning,
          onToggleRun = onToggleRun,
        )
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          IconButton(
            onClick = {
              followPlayer = true
              cameraCenterX = state.playerPosition.x.toFloat()
              cameraCenterY = state.playerPosition.y.toFloat()
            },
            modifier = Modifier.testTag("center_camera_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.MyLocation,
              contentDescription = stringResource(R.string.desc_center_camera),
              tint = if (followPlayer) GoldBright else ParchmentLight,
            )
          }
        }
      }

      // Event Banner (Level Up / Teleported)
      AnimatedVisibility(
        visible = state.activeBanner != null,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        state.activeBanner?.let { banner ->
          CompactBannerChip(title = banner.title, subtitle = banner.subtitle)
        }
      }
    }

    // Bottom HUD: Dialogue Box OR Quick Action Bar + Latest Chat Line
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val dialogue = state.activeDialogue
      if (dialogue != null) {
        DialogueParchmentBox(
          step = dialogue,
          onContinue = onAdvanceDialogue,
          onSelectOption = onSelectDialogueOption,
          onDismiss = onDismissDialogue,
        )
      } else {
        // Quick Bank / Shop / Special Attack / Tele-tab Action Strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (state.wildernessLevel > 0) {
            QuickWorldChip(
              Icons.Filled.Warning,
              "WILD ${state.wildernessLevel}",
              WildernessEmber,
              "wilderness_level_chip",
            ) {}
          }
          QuickWorldChip(
            Icons.Filled.FlashOn,
            if (state.isSpecialActivated) "SPEC ON ${state.specialEnergy}%" else "SPEC ${state.specialEnergy}%",
            if (state.isSpecialActivated) EnergyAmber else PrayerCyan,
            "special_attack_chip",
            onToggleSpecial,
          )
          QuickWorldChip(Icons.Filled.AccountBalance, stringResource(R.string.action_bank), GoldPrimary, "quick_bank_chip", onOpenBank)
          QuickWorldChip(Icons.Filled.Storefront, stringResource(R.string.action_shop), EnergyAmber, "quick_shop_chip", onOpenShop)
          QuickWorldChip(Icons.Filled.AutoFixHigh, "Edge", MagicAzure, "quick_home_tab") { onQuickTab(TabData.HOME) }
          QuickWorldChip(Icons.Filled.AutoFixHigh, "Varrock", MagicAzure, "quick_varrock_tab") { onQuickTab(TabData.VARROCK) }
        }

        // Latest Chat Log Strip
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            state.chatMessages.take(2).reversed().forEachIndexed { idx, line ->
              Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = if (idx == 1) ParchmentLight else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickWorldChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    modifier = Modifier
      .height(48.dp)
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
      Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
  }
}

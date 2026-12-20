package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.EnterSyntaxDialog
import com.example.ui.screens.CharacterScreen
import com.example.ui.screens.DefinitionsScreen
import com.example.ui.screens.ServerScreen
import com.example.ui.screens.WorldScreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.StoneDeep

private data class NavItemSpec(
  val destination: AppDestination,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val navItems = listOf(
  NavItemSpec(AppDestination.WORLD, R.string.nav_world, Icons.Filled.Explore, Icons.Outlined.Explore),
  NavItemSpec(AppDestination.CHARACTER, R.string.nav_character, Icons.Filled.Shield, Icons.Outlined.Shield),
  NavItemSpec(AppDestination.DEFINITIONS, R.string.nav_definitions, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
  NavItemSpec(AppDestination.SERVER, R.string.nav_server, Icons.Filled.Dns, Icons.Outlined.Dns),
)

@Composable
fun ElvargApp(vm: ElvargViewModel = viewModel()) {
  val state by vm.gameState.collectAsStateWithLifecycle()
  val destination by vm.currentDestination.collectAsStateWithLifecycle()
  val catalog by vm.catalogState.collectAsStateWithLifecycle()
  val characterTab by vm.characterTab.collectAsStateWithLifecycle()
  val serverTab by vm.serverTab.collectAsStateWithLifecycle()

  // Return to World screen when pressing back on secondary destinations
  BackHandler(enabled = destination != AppDestination.WORLD && state.activeSyntaxPrompt == null && state.activeDialogue == null) {
    vm.navigate(AppDestination.WORLD)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    if (useRail) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        NavigationRail(
          containerColor = StoneDeep,
        ) {
          navItems.forEach { item ->
            val selected = destination == item.destination
            val label = stringResource(item.labelRes)
            NavigationRailItem(
              selected = selected,
              onClick = { vm.navigate(item.destination) },
              icon = {
                Icon(
                  imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = label,
                )
              },
              label = { Text(label, maxLines = 1) },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = GoldBright,
                selectedTextColor = GoldBright,
                indicatorColor = GoldContainer,
              ),
              modifier = Modifier.testTag("nav_${item.destination.route}"),
            )
          }
        }
        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          AppContent(
            destination = destination,
            vm = vm,
            state = state,
            catalog = catalog,
            characterTab = characterTab,
            serverTab = serverTab,
          )
        }
      }
    } else {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          NavigationBar(containerColor = StoneDeep) {
            navItems.forEach { item ->
              val selected = destination == item.destination
              val label = stringResource(item.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { vm.navigate(item.destination) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = GoldBright,
                  selectedTextColor = GoldBright,
                  indicatorColor = GoldContainer,
                ),
                modifier = Modifier.testTag("nav_${item.destination.route}"),
              )
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          AppContent(
            destination = destination,
            vm = vm,
            state = state,
            catalog = catalog,
            characterTab = characterTab,
            serverTab = serverTab,
          )
        }
      }
    }

    // Global EnterSyntax Modal Overlay (BankX, WithdrawBankX, BuyX, SellX, PriceCheckX, SearchBank, JoinClanChat)
    state.activeSyntaxPrompt?.let { prompt ->
      EnterSyntaxDialog(
        prompt = prompt,
        onSubmit = vm::submitSyntax,
        onDismiss = vm::dismissSyntax,
      )
    }
  }
}

@Composable
private fun AppContent(
  destination: AppDestination,
  vm: ElvargViewModel,
  state: com.example.game.engine.GameState,
  catalog: CatalogUiState,
  characterTab: Int,
  serverTab: Int,
) {
  when (destination) {
    AppDestination.WORLD -> WorldScreen(
      state = state,
      clipping = vm.engine.clipping,
      onWalkTo = vm::walkTo,
      onInteractNpc = vm::interactNpc,
      onInteractObject = vm::interactObject,
      onPickupGroundItem = vm::pickupGroundItem,
      onToggleRun = vm::toggleRun,
      onToggleSpecial = vm::toggleSpecial,
      onStepTick = vm::stepOneTick,
      onQuickTab = vm::castTabQuick,
      onOpenBank = {
        vm.selectCharacterTab(4)
        vm.navigate(AppDestination.CHARACTER)
      },
      onOpenShop = {
        vm.selectCharacterTab(5)
        vm.navigate(AppDestination.CHARACTER)
      },
      onAdvanceDialogue = vm::advanceDialogue,
      onSelectDialogueOption = vm::selectDialogueOption,
      onDismissDialogue = vm::dismissDialogue,
    )
    AppDestination.CHARACTER -> CharacterScreen(
      state = state,
      selectedTab = characterTab,
      onSelectTab = vm::selectCharacterTab,
      resolveItemName = vm::resolveItemName,
      onUseInventoryItem = vm::useInventoryItem,
      onDropItem = vm::dropItem,
      onUnequipSlot = vm::unequipSlot,
      onOperateEquipped = vm::operateEquipped,
      onDepositItem = vm::depositItem,
      onWithdrawItem = vm::withdrawItem,
      onBuyItem = vm::buyFromShop,
      onSellItem = vm::sellToShop,
      onSelectShop = vm::selectShop,
      onOpenSyntax = vm::openSyntax,
      onClearBankSearch = vm::clearBankSearch,
      onCastTeleport = { dest, label, type ->
        vm.castTeleport(dest, label, type)
        vm.navigate(AppDestination.WORLD)
      },
      onMaxStats = vm::maxPlayerStats,
    )
    AppDestination.DEFINITIONS -> DefinitionsScreen(
      catalog = catalog,
      onSelectKind = vm::selectCatalogKind,
      onQueryChange = vm::updateCatalogQuery,
      onSpawnItem = vm::spawnCatalogItem,
      onDropItem = vm::dropCatalogItem,
      onSpawnNpc = vm::spawnCatalogNpc,
      onSpawnObject = vm::spawnCatalogObject,
    )
    AppDestination.SERVER -> ServerScreen(
      state = state,
      selectedTab = serverTab,
      onSelectTab = vm::selectServerTab,
      onToggleEngine = vm::toggleEngineRunning,
      onStepTick = vm::stepOneTick,
      onSetInterval = vm::setTickInterval,
      onSaveWorld = vm::saveWorld,
      onResetWorld = vm::resetWorld,
      onQueueOnDemand = vm::queueOnDemand,
      onQueueJagGrab = vm::queueJagGrab,
      onOpenClanPrompt = vm::openSyntax,
      onSetRights = vm::setPlayerRights,
      onExecuteCommand = vm::executeCommand,
    )
  }
}

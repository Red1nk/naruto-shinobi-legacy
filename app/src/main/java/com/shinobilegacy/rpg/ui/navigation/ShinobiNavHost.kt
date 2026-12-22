package com.shinobilegacy.rpg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.shinobilegacy.rpg.di.AppContainer
import com.shinobilegacy.rpg.ui.screen.clan.ClanInfoScreen
import com.shinobilegacy.rpg.ui.screen.combat.CombatScreen
import com.shinobilegacy.rpg.ui.screen.creation.CharacterCreationScreen
import com.shinobilegacy.rpg.ui.screen.dashboard.DashboardScreen
import com.shinobilegacy.rpg.ui.screen.family.FamilyHistoryScreen
import com.shinobilegacy.rpg.ui.screen.inventory.InventoryScreen
import com.shinobilegacy.rpg.ui.screen.journal.JournalScreen
import com.shinobilegacy.rpg.ui.screen.jutsu.JutsuLibraryScreen
import com.shinobilegacy.rpg.ui.screen.legacy.LegacyHallScreen
import com.shinobilegacy.rpg.ui.screen.mainmenu.MainMenuScreen
import com.shinobilegacy.rpg.ui.screen.missions.MissionBoardScreen
import com.shinobilegacy.rpg.ui.screen.relationships.NpcProfileScreen
import com.shinobilegacy.rpg.ui.screen.relationships.RelationshipsScreen
import com.shinobilegacy.rpg.ui.screen.saveslots.SaveSlotsScreen
import com.shinobilegacy.rpg.ui.screen.settings.SettingsScreen
import com.shinobilegacy.rpg.ui.screen.stats.CharacterStatsScreen
import com.shinobilegacy.rpg.ui.screen.training.TrainingScreen
import com.shinobilegacy.rpg.ui.screen.worldhistory.WorldHistoryScreen
import com.shinobilegacy.rpg.ui.screen.worldmap.WorldMapScreen

@Composable
fun ShinobiNavHost(
    navController: NavHostController,
    container: AppContainer
) {
    NavHost(
        navController = navController,
        startDestination = NavRoutes.MAIN_MENU
    ) {
        composable(NavRoutes.MAIN_MENU) {
            MainMenuScreen(
                saveRepository = container.saveRepository,
                onOpenDashboard = { slotId ->
                    navController.navigate(NavRoutes.dashboard(slotId))
                },
                onOpenCharacterCreation = {
                    navController.navigate(NavRoutes.CHARACTER_CREATION)
                },
                onOpenSaveSlots = {
                    navController.navigate(NavRoutes.SAVE_SLOTS)
                },
                onOpenLegacyHall = {
                    navController.navigate(NavRoutes.LEGACY_HALL)
                },
                onOpenSettings = {
                    navController.navigate(NavRoutes.SETTINGS)
                }
            )
        }

        composable(NavRoutes.CHARACTER_CREATION) {
            CharacterCreationScreen(
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() },
                onCharacterCreated = { slotId ->
                    navController.navigate(NavRoutes.dashboard(slotId)) {
                        popUpTo(NavRoutes.MAIN_MENU) { inclusive = false }
                    }
                }
            )
        }

        composable(NavRoutes.SAVE_SLOTS) {
            SaveSlotsScreen(
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() },
                onOpenDashboard = { slotId ->
                    navController.navigate(NavRoutes.dashboard(slotId))
                }
            )
        }

        composable(
            route = NavRoutes.DASHBOARD,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            DashboardScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onOpenStats = {
                    navController.navigate(NavRoutes.characterStats(slotId))
                },
                onOpenTraining = {
                    navController.navigate(NavRoutes.training(slotId))
                },
                onOpenJutsuLibrary = {
                    navController.navigate(NavRoutes.jutsuLibrary(slotId))
                },
                onOpenCombat = {
                    navController.navigate(NavRoutes.combat(slotId))
                },
                onOpenWorldMap = {
                    navController.navigate(NavRoutes.worldMap(slotId))
                },
                onOpenMissions = {
                    navController.navigate(NavRoutes.missionBoard(slotId))
                },
                onOpenJournal = {
                    navController.navigate(NavRoutes.journal(slotId))
                },
                onOpenRelationships = {
                    navController.navigate(NavRoutes.relationships(slotId))
                },
                onOpenWorldHistory = {
                    navController.navigate(NavRoutes.worldHistory(slotId))
                },
                onOpenFamilyHistory = {
                    navController.navigate(NavRoutes.familyHistory(slotId))
                },
                onOpenInventory = {
                    navController.navigate(NavRoutes.inventory(slotId))
                },
                onOpenClanInfo = {
                    navController.navigate(NavRoutes.clanInfo(slotId))
                },
                onReturnToMainMenu = {
                    navController.popBackStack(NavRoutes.MAIN_MENU, inclusive = false)
                }
            )
        }

        composable(
            route = NavRoutes.CHARACTER_STATS,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            CharacterStatsScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.TRAINING,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            TrainingScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.JUTSU_LIBRARY,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            JutsuLibraryScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.COMBAT,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            CombatScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() },
                onCharacterDied = {
                    navController.navigate(NavRoutes.LEGACY_HALL) {
                        popUpTo(NavRoutes.MAIN_MENU) { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = NavRoutes.WORLD_MAP,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            WorldMapScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.MISSION_BOARD,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            MissionBoardScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.JOURNAL,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            JournalScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.RELATIONSHIPS,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            RelationshipsScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() },
                onOpenNpcProfile = { npcId ->
                    navController.navigate(NavRoutes.npcProfile(slotId, npcId))
                }
            )
        }

        composable(
            route = NavRoutes.NPC_PROFILE,
            arguments = listOf(
                navArgument("slotId") { type = NavType.StringType },
                navArgument("npcId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            val npcId = backStackEntry.arguments?.getString("npcId").orEmpty()
            NpcProfileScreen(
                slotId = slotId,
                npcId = npcId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.WORLD_HISTORY,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            WorldHistoryScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.FAMILY_HISTORY,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            FamilyHistoryScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.INVENTORY,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            InventoryScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.CLAN_INFO,
            arguments = listOf(navArgument("slotId") { type = NavType.StringType })
        ) { backStackEntry ->
            val slotId = backStackEntry.arguments?.getString("slotId").orEmpty()
            ClanInfoScreen(
                slotId = slotId,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.LEGACY_HALL) {
            LegacyHallScreen(
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() },
                onOpenDashboard = { newSlotId ->
                    navController.navigate(NavRoutes.dashboard(newSlotId)) {
                        popUpTo(NavRoutes.MAIN_MENU) { inclusive = false }
                    }
                },
                onStartNewWorld = {
                    navController.navigate(NavRoutes.CHARACTER_CREATION)
                }
            )
        }

        composable(NavRoutes.SETTINGS) {
            SettingsScreen(
                settingsRepository = container.settingsRepository,
                saveRepository = container.saveRepository,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

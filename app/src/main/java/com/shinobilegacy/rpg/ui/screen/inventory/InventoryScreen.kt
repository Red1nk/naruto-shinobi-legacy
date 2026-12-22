package com.shinobilegacy.rpg.ui.screen.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shinobilegacy.rpg.domain.logic.EconomyEngine
import com.shinobilegacy.rpg.domain.model.ShopType
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val session by remember(slotId) { saveRepository.observeActiveSession(slotId) }.collectAsState(initial = null)
    val charId = session?.characterId
    LaunchedEffect(charId) {
        if (charId != null) saveRepository.ensureStarterInventorySeeded(charId)
    }
    val ownedItems by remember(charId) {
        if (charId == null) flowOf(emptyList()) else saveRepository.observeInventory(charId)
    }.collectAsState(initial = emptyList())
    val progression by remember(charId) {
        if (charId == null) flowOf(null) else saveRepository.observeProgression(charId)
    }.collectAsState(initial = null)

    val allItems = remember { saveRepository.getAllItems() }
    val itemMap = remember(allItems) { allItems.associateBy { it.id } }
    val allRecipes = remember { saveRepository.getAllRecipes() }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedShop by remember { mutableStateOf(ShopType.GENERAL_STORE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory, Gear & Shops") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val s = session
        if (s == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
            ) {
                Text("Opening shinobi pack...")
            }
            return@Scaffold
        }

        val equippedDefs = ownedItems.filter { it.isEquipped }.mapNotNull { itemMap[it.itemId] }
        val bonuses = EconomyEngine.computeEquipmentBonuses(equippedDefs)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Currency & Gear Summary Bar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, KonohaAmber)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Funds: ${s.ryo} Ryō", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                        Text(s.currentLocation, style = MaterialTheme.typography.labelMedium, color = ChakraBlue)
                    }
                    Text(
                        text = "Equipped Bonuses: ATK +${bonuses.attackBonus} • DEF +${bonuses.defenseBonus} • SPD ${if (bonuses.speedBonus >= 0) "+${bonuses.speedBonus}" else "${bonuses.speedBonus}"} • CK +${bonuses.chakraBonus}",
                        style = MaterialTheme.typography.labelMedium,
                        color = JadeStamina
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pack (${ownedItems.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Shops") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Crafting (${allRecipes.size})") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }
                        if (ownedItems.isEmpty()) {
                            item {
                                Text("Your shinobi pack is empty.", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            items(ownedItems, key = { it.itemId }) { owned ->
                                val def = itemMap[owned.itemId] ?: return@items
                                val isConsumable = def.hpRestore > 0 || def.chakraRestore > 0 || def.staminaRestore > 0 || def.curesMinorInjury
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                    border = BorderStroke(1.dp, if (owned.isEquipped) JadeStamina else ScrollBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "${def.name} (x${owned.quantity})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (owned.isEquipped) "EQUIPPED" else def.category.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (owned.isEquipped) JadeStamina else KonohaGold
                                            )
                                        }
                                        Text(def.description, style = MaterialTheme.typography.bodyMedium)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (def.equipSlot != null) {
                                                Button(
                                                    onClick = {
                                                        scope.launch {
                                                            when (val res = saveRepository.toggleEquipItem(slotId, def.id)) {
                                                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) { Text(if (owned.isEquipped) "Unequip" else "Equip") }
                                            }
                                            if (isConsumable) {
                                                Button(
                                                    onClick = {
                                                        scope.launch {
                                                            when (val res = saveRepository.useConsumableItem(slotId, def.id)) {
                                                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Use") }
                                            }
                                            if (def.buyPrice > 0L) {
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            when (val res = saveRepository.sellItem(slotId, def.id)) {
                                                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Sell (+${EconomyEngine.sellPriceOf(def)})") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                    }
                }

                1 -> {
                    val shopError = EconomyEngine.isShopAccessible(selectedShop, s.isRogue, s.currentLocationId, s.villageReputation)
                    val stock = allItems.filter { it.shopType == selectedShop }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShopType.entries.forEach { st ->
                                FilterChip(
                                    selected = selectedShop == st,
                                    onClick = { selectedShop = st },
                                    label = { Text(st.displayName) }
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (shopError != null) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                        border = BorderStroke(1.dp, CrimsonSeal)
                                    ) {
                                        Text(
                                            text = shopError,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CrimsonSeal,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }
                            items(stock, key = { "shop-${it.id}" }) { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                    border = BorderStroke(1.dp, ScrollBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Text("${item.buyPrice} Ryō", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                                        }
                                        Text(item.description, style = MaterialTheme.typography.bodyMedium)
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    when (val res = saveRepository.buyItem(slotId, item.id)) {
                                                        is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                        is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                    }
                                                }
                                            },
                                            enabled = shopError == null && s.ryo >= item.buyPrice,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                        ) { Text("Buy (${item.buyPrice} Ryō)") }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(20.dp)) }
                        }
                    }
                }

                2 -> {
                    val ownedQtyMap = ownedItems.associate { it.itemId to it.quantity }
                    val p = progression
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }
                        items(allRecipes, key = { it.id }) { recipe ->
                            val outItem = itemMap[recipe.outputItemId]
                            val unmet = if (p != null) EconomyEngine.checkCraftEligibility(recipe, ownedQtyMap, p) else emptyList()
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                border = BorderStroke(1.dp, ScrollBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${recipe.outputQuantity}x ${outItem?.name ?: recipe.outputItemId} (${recipe.daysRequired}d)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(recipe.description, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "Requires ${recipe.requiredStatName} ${recipe.requiredStatValue}+",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChakraBlue
                                    )
                                    unmet.forEach { reason ->
                                        Text("• $reason", style = MaterialTheme.typography.labelMedium, color = CrimsonSeal)
                                    }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                when (val res = saveRepository.craftRecipe(slotId, recipe.id)) {
                                                    is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                    is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                }
                                            }
                                        },
                                        enabled = unmet.isEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    ) { Text(if (unmet.isEmpty()) "Craft (${recipe.daysRequired} Day)" else "Missing Requirements") }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                    }
                }
            }
        }
    }
}

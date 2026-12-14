package com.vasant.clearspend.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.*
import kotlin.math.abs

enum class FriendSortOption(val label: String) {
    HIGHEST_PENDING("Highest Pending"),
    NAME_ASC("Name (A–Z)"),
    MOST_ACTIVE("Most Transactions")
}

enum class FriendStatusFilter(val label: String) {
    ALL("All"),
    THEY_OWE_YOU("They Owe You"),
    YOU_OWE_THEM("You Owe Them"),
    SETTLED("Settled"),
    ABOVE_500("₹500+")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FriendsScreen(
    state: ClearSpendUiState,
    onAddFriend: () -> Unit,
    onEditFriend: (FriendEntity) -> Unit,
    onDeleteFriend: (FriendEntity) -> Unit,
    onOpenFriendDetail: (Long) -> Unit,
    onGiveMoney: (Long) -> Unit,
    onReceiveMoney: (Long) -> Unit,
    onSettleFriend: (Long) -> Unit,
    onOpenGroups: () -> Unit
) {
    val currency = state.settings.currencyCode
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(FriendSortOption.HIGHEST_PENDING) }
    var statusFilter by remember { mutableStateOf(FriendStatusFilter.ALL) }
    var contextMenuFriend by remember { mutableStateOf<FriendEntity?>(null) }
    var deletingFriend by remember { mutableStateOf<FriendEntity?>(null) }

    val filteredFriends = remember(state.friends, state.friendBalances, searchQuery, sortOption, statusFilter) {
        val q = searchQuery.trim()
        state.friends
            .map { f ->
                f to (state.friendBalances[f.id] ?: AccountingEngine.calculateFriendBalance(f.id, emptyList(), emptyList()))
            }
            .filter { (f, bal) ->
                val matchesQ = q.isEmpty() || f.name.contains(q, ignoreCase = true) ||
                    f.phone.contains(q, ignoreCase = true) || f.description.contains(q, ignoreCase = true)
                val matchesStatus = when (statusFilter) {
                    FriendStatusFilter.ALL -> true
                    FriendStatusFilter.THEY_OWE_YOU -> bal.label == FriendBalanceLabel.THEY_OWE_YOU
                    FriendStatusFilter.YOU_OWE_THEM -> bal.label == FriendBalanceLabel.YOU_OWE_THEM
                    FriendStatusFilter.SETTLED -> bal.label == FriendBalanceLabel.SETTLED || bal.label == FriendBalanceLabel.NO_PENDING_BALANCE
                    FriendStatusFilter.ABOVE_500 -> abs(bal.netBalancePaise) >= 50_000L
                }
                matchesQ && matchesStatus
            }
            .let { list ->
                when (sortOption) {
                    FriendSortOption.HIGHEST_PENDING -> list.sortedByDescending { abs(it.second.netBalancePaise) }
                    FriendSortOption.NAME_ASC -> list.sortedBy { it.first.name.lowercase() }
                    FriendSortOption.MOST_ACTIVE -> list.sortedByDescending { it.second.transactionCount }
                }
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("friends_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Friends Ledger", style = MaterialTheme.typography.headlineLarge, color = ClearSpendColors.NavyInk)
                    Text("Separate 1-to-1 accounts • zero double counting", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                }
                FilledTonalButton(
                    onClick = onAddFriend,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.SoftIndigo,
                        contentColor = ClearSpendColors.PureWhite
                    ),
                    modifier = Modifier.testTag("add_friend_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add")
                }
            }
        }

        // Optional Groups & Split Expenses Banner (never forced)
        item {
            Surface(
                onClick = onOpenGroups,
                shape = RoundedCornerShape(18.dp),
                color = ClearSpendColors.LavenderSoft,
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand),
                modifier = Modifier.fillMaxWidth().testTag("open_groups_button")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(ClearSpendColors.Lavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = ClearSpendColors.SoftIndigo)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Group & Split Expenses", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                            Text("${state.groups.size} group(s) • Equal, custom & percentage splits", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ClearSpendColors.SoftIndigo)
                }
            }
        }

        // Receivable & Payable Dual Summary
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ClearSpendCard(
                    modifier = Modifier.weight(1f),
                    containerColor = ClearSpendColors.Lavender,
                    borderColor = ClearSpendColors.SoftIndigo.copy(alpha = 0.2f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text("Receivable", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.DeepIndigo)
                    Text("They Owe You", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.DeepIndigo.copy(alpha = 0.7f))
                    Spacer(Modifier.height(6.dp))
                    AnimatedMoneyText(
                        amountPaise = state.dashboard.totalReceivableFromFriendsPaise,
                        currencyCode = currency,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ClearSpendColors.DeepIndigo
                    )
                }
                ClearSpendCard(
                    modifier = Modifier.weight(1f),
                    containerColor = ClearSpendColors.RoseTint,
                    borderColor = ClearSpendColors.SoftRose.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text("Payable", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.DeepRose)
                    Text("You Owe Them", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.DeepRose.copy(alpha = 0.75f))
                    Spacer(Modifier.height(6.dp))
                    AnimatedMoneyText(
                        amountPaise = state.dashboard.totalPayableToFriendsPaise,
                        currencyCode = currency,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ClearSpendColors.DeepRose
                    )
                }
            }
        }

        // Search & Sort Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ClearSpendTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search friends by name or note...",
                    leadingIcon = Icons.Rounded.Search,
                    testTag = "friend_search_input"
                )
                AnimatedDropdownMenu(
                    label = "",
                    selectedItem = sortOption,
                    items = FriendSortOption.entries,
                    itemLabel = { "Sort: ${it.label}" },
                    onItemSelected = { sortOption = it },
                    leadingIcon = Icons.Rounded.Sort
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FriendStatusFilter.entries) { filter ->
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { statusFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClearSpendColors.SoftIndigo,
                                selectedLabelColor = ClearSpendColors.PureWhite,
                                containerColor = ClearSpendColors.PureWhite
                            )
                        )
                    }
                }
            }
        }

        if (filteredFriends.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.PeopleOutline,
                    title = if (state.friends.isEmpty()) "No Friends Yet" else "No Matching Friends",
                    message = if (state.friends.isEmpty()) {
                        "Add your college friends or roommates to keep an accurate receivable & payable ledger."
                    } else {
                        "Clear filters or add a new friend profile."
                    },
                    actionLabel = if (state.friends.isEmpty()) "Add First Friend" else "Reset Filters",
                    onAction = {
                        if (state.friends.isEmpty()) onAddFriend()
                        else {
                            searchQuery = ""
                            statusFilter = FriendStatusFilter.ALL
                        }
                    }
                )
            }
        } else {
            items(filteredFriends, key = { it.first.id }) { (friend, bal) ->
                val pillBg = when (bal.label) {
                    FriendBalanceLabel.THEY_OWE_YOU -> ClearSpendColors.Lavender
                    FriendBalanceLabel.YOU_OWE_THEM -> ClearSpendColors.RoseTint
                    else -> ClearSpendColors.SurfaceWarm
                }
                val pillFg = when (bal.label) {
                    FriendBalanceLabel.THEY_OWE_YOU -> ClearSpendColors.DeepIndigo
                    FriendBalanceLabel.YOU_OWE_THEM -> ClearSpendColors.DeepRose
                    else -> ClearSpendColors.NeutralGrey
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .combinedClickable(
                            onClick = { onOpenFriendDetail(friend.id) },
                            onLongClick = { contextMenuFriend = friend }
                        )
                        .testTag("friend_card_${friend.id}"),
                    shape = RoundedCornerShape(20.dp),
                    color = ClearSpendColors.PureWhite,
                    border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(pillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!friend.photoUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = friend.photoUri,
                                    contentDescription = friend.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    friend.name.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = pillFg
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(friend.name, style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            StatusPill(text = bal.label.displayText, backgroundColor = pillBg, contentColor = pillFg)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (bal.netBalancePaise == 0L) MoneyUtils.formatPaise(0, currency)
                                else MoneyUtils.formatPaise(abs(bal.netBalancePaise), currency),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = pillFg
                            )
                            Text("${bal.transactionCount} entries", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        }
                        PremiumPopupMenu(
                            testTagPrefix = "friend_menu_${friend.id}",
                            actions = listOf(
                                ClearSpendMenuAction("profile", "View Profile", Icons.Rounded.Person) { onOpenFriendDetail(friend.id) },
                                ClearSpendMenuAction("give", "Give Money", Icons.Rounded.ArrowUpward) { onGiveMoney(friend.id) },
                                ClearSpendMenuAction("receive", "Receive Money", Icons.Rounded.ArrowDownward) { onReceiveMoney(friend.id) },
                                ClearSpendMenuAction("settle", "Settle Balance", Icons.Rounded.Handshake) { onSettleFriend(friend.id) },
                                ClearSpendMenuAction("ledger", "View Ledger", Icons.Rounded.ReceiptLong) { onOpenFriendDetail(friend.id) },
                                ClearSpendMenuAction("edit", "Edit Friend", Icons.Rounded.Edit) { onEditFriend(friend) },
                                ClearSpendMenuAction("delete", "Delete Friend", Icons.Rounded.DeleteOutline, isDestructive = true) { deletingFriend = friend }
                            )
                        )
                    }
                }
            }
        }
    }

    contextMenuFriend?.let { f ->
        AnimatedContextMenu(
            expanded = true,
            onDismiss = { contextMenuFriend = null },
            title = f.name,
            subtitle = state.friendBalances[f.id]?.label?.displayText,
            actions = listOf(
                ClearSpendMenuAction("profile", "View Profile", Icons.Rounded.Person) { onOpenFriendDetail(f.id) },
                ClearSpendMenuAction("give", "Give Money", Icons.Rounded.ArrowUpward) { onGiveMoney(f.id) },
                ClearSpendMenuAction("receive", "Receive Money", Icons.Rounded.ArrowDownward) { onReceiveMoney(f.id) },
                ClearSpendMenuAction("settle", "Settle Balance", Icons.Rounded.Handshake) { onSettleFriend(f.id) },
                ClearSpendMenuAction("ledger", "View Ledger", Icons.Rounded.ReceiptLong) { onOpenFriendDetail(f.id) },
                ClearSpendMenuAction("edit", "Edit Friend", Icons.Rounded.Edit) { onEditFriend(f) },
                ClearSpendMenuAction("delete", "Delete Friend", Icons.Rounded.DeleteOutline, isDestructive = true) { deletingFriend = f }
            )
        )
    }

    deletingFriend?.let { f ->
        ConfirmDestructiveDialog(
            title = "Delete ${f.name}?",
            message = "This removes ${f.name}'s profile and all linked ledger & settlement records permanently.",
            onConfirm = { onDeleteFriend(f) },
            onDismiss = { deletingFriend = null }
        )
    }
}

@Composable
fun FriendDetailScreen(
    friendId: Long,
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onEditFriend: (FriendEntity) -> Unit,
    onDeleteFriend: (FriendEntity) -> Unit,
    onAddLedgerEntry: (Long, String) -> Unit,
    onEditLedgerEntry: (FriendLedgerEntryEntity) -> Unit,
    onDeleteLedgerEntry: (FriendLedgerEntryEntity) -> Unit,
    onRecordSettlement: (Long) -> Unit,
    onDeleteSettlement: (SettlementEntity) -> Unit,
    onExportFriendPdf: (Long) -> Unit
) {
    val friend = state.friends.firstOrNull { it.id == friendId }
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat

    if (friend == null) {
        Box(modifier = Modifier.fillMaxSize().background(ClearSpendColors.WarmIvory), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Friend not found", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)) { Text("Go Back") }
            }
        }
        return
    }

    val entries = remember(state.ledgerEntries, friendId) { state.ledgerEntries.filter { it.friendId == friendId } }
    val settlements = remember(state.settlements, friendId) { state.settlements.filter { it.friendId == friendId } }
    val auditLogs = remember(state.auditLogs, friendId) { state.auditLogs.filter { it.entityType == "FRIEND" && it.entityId == friendId } }
    val summary = remember(entries, settlements, friendId) {
        AccountingEngine.calculateFriendBalance(friendId, entries, settlements)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var deletingEntry by remember { mutableStateOf<FriendLedgerEntryEntity?>(null) }
    var deletingSettlement by remember { mutableStateOf<SettlementEntity?>(null) }
    var confirmDeleteFriend by remember { mutableStateOf(false) }

    val statusBg = when (summary.label) {
        FriendBalanceLabel.THEY_OWE_YOU -> ClearSpendColors.Lavender
        FriendBalanceLabel.YOU_OWE_THEM -> ClearSpendColors.RoseTint
        else -> ClearSpendColors.SurfaceWarm
    }
    val statusFg = when (summary.label) {
        FriendBalanceLabel.THEY_OWE_YOU -> ClearSpendColors.DeepIndigo
        FriendBalanceLabel.YOU_OWE_THEM -> ClearSpendColors.DeepRose
        else -> ClearSpendColors.NeutralGrey
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("friend_detail_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text(friend.name, style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (friend.phone.isNotBlank() || friend.description.isNotBlank()) {
                            Text(
                                listOf(friend.description, friend.phone).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = ClearSpendColors.NeutralGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(onClick = { onExportFriendPdf(friendId) }) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF Statement", tint = ClearSpendColors.SoftIndigo)
                }
            }
        }

        item {
            ClearSpendCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = ClearSpendColors.PureWhite,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = summary.label.displayText, backgroundColor = statusBg, contentColor = statusFg)
                    Text("Created ${DateUtils.formatDate(friend.createdAt, dateFormat)}", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                }
                Spacer(Modifier.height(10.dp))
                AnimatedMoneyText(
                    amountPaise = abs(summary.netBalancePaise),
                    currencyCode = currency,
                    style = MaterialTheme.typography.displayMedium,
                    color = statusFg
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onAddLedgerEntry(friendId, LedgerEntryType.GIVE_MONEY) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) { Text("Give", maxLines = 1) }
                    OutlinedButton(
                        onClick = { onAddLedgerEntry(friendId, LedgerEntryType.RECEIVE_MONEY) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ClearSpendColors.SoftIndigo),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) { Text("Receive", color = ClearSpendColors.SoftIndigo, maxLines = 1) }
                    FilledTonalButton(
                        onClick = { onRecordSettlement(friendId) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ClearSpendColors.Lavender,
                            contentColor = ClearSpendColors.DeepIndigo
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) { Text("Settle", maxLines = 1) }
                }
            }
        }

        item {
            MorphingContextMenu(
                triggerLabel = "More Friend Ledger Actions",
                triggerIcon = Icons.Rounded.AutoAwesomeMotion,
                modifier = Modifier.fillMaxWidth(),
                actions = listOf(
                    ClearSpendMenuAction("exp_for", "Add Expense for ${friend.name}", Icons.Rounded.ShoppingBag) {
                        onAddLedgerEntry(friendId, LedgerEntryType.EXPENSE_FOR_FRIEND)
                    },
                    ClearSpendMenuAction("exp_by", "Add Expense Paid by ${friend.name}", Icons.Rounded.CreditCard) {
                        onAddLedgerEntry(friendId, LedgerEntryType.EXPENSE_PAID_BY_FRIEND)
                    },
                    ClearSpendMenuAction("pdf", "Export PDF Statement", Icons.Rounded.PictureAsPdf) {
                        onExportFriendPdf(friendId)
                    },
                    ClearSpendMenuAction("edit_friend", "Edit Friend Profile", Icons.Rounded.Edit) {
                        onEditFriend(friend)
                    },
                    ClearSpendMenuAction("delete_friend", "Delete Friend", Icons.Rounded.DeleteOutline, isDestructive = true) {
                        confirmDeleteFriend = true
                    }
                )
            )
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Accounting Breakdown", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(10.dp))
                BreakdownRow("Money I gave ${friend.name}", MoneyUtils.formatPaise(summary.totalIGaveThemPaise, currency))
                BreakdownRow("Money ${friend.name} gave me", MoneyUtils.formatPaise(summary.totalTheyGaveMePaise, currency))
                BreakdownRow("Expenses I spent on them", MoneyUtils.formatPaise(summary.totalISpentOnThemPaise, currency))
                BreakdownRow("Expenses they spent on me", MoneyUtils.formatPaise(summary.totalTheySpentOnMePaise, currency))
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(vertical = 8.dp))
                BreakdownRow("Pending Receivable (They owe me)", MoneyUtils.formatPaise(summary.pendingReceivablePaise, currency), ClearSpendColors.DeepIndigo)
                BreakdownRow("Pending Payable (I owe them)", MoneyUtils.formatPaise(summary.pendingPayablePaise, currency), ClearSpendColors.DeepRose)
                BreakdownRow("Total Settled Amount", MoneyUtils.formatPaise(summary.settledAmountPaise, currency), ClearSpendColors.NavyInk)
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Ledger (${entries.size})", "Settlements (${settlements.size})", "Audit (${auditLogs.size})").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.SoftIndigo,
                            selectedLabelColor = ClearSpendColors.PureWhite,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (entries.isEmpty()) {
                    item {
                        ClearSpendEmptyState(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No Ledger Entries",
                            message = "Record money given, received, or shared expenses with ${friend.name}."
                        )
                    }
                } else {
                    items(entries, key = { it.id }) { entry ->
                        val isOutflowToFriend = entry.entryType == LedgerEntryType.GIVE_MONEY || entry.entryType == LedgerEntryType.EXPENSE_FOR_FRIEND
                        val typeTitle = when (entry.entryType) {
                            LedgerEntryType.GIVE_MONEY -> "I Gave Money"
                            LedgerEntryType.RECEIVE_MONEY -> "They Gave Me"
                            LedgerEntryType.EXPENSE_FOR_FRIEND -> "Spent for Friend"
                            LedgerEntryType.EXPENSE_PAID_BY_FRIEND -> "Paid by Friend"
                            else -> "Entry"
                        }
                        ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isOutflowToFriend) ClearSpendColors.Lavender else ClearSpendColors.RoseTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isOutflowToFriend) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                        contentDescription = null,
                                        tint = if (isOutflowToFriend) ClearSpendColors.DeepIndigo else ClearSpendColors.DeepRose,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.description, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "$typeTitle • ${entry.paymentMethod} • ${DateUtils.formatDate(entry.dateMillis, dateFormat)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ClearSpendColors.NeutralGrey
                                    )
                                    if (entry.dueDateMillis != null) {
                                        Text("Due: ${DateUtils.formatDate(entry.dueDateMillis, dateFormat)}", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.WarmAmber)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        MoneyUtils.formatPaise(entry.amountPaise, currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isOutflowToFriend) ClearSpendColors.DeepIndigo else ClearSpendColors.DeepRose
                                    )
                                    StatusPill(
                                        text = entry.status,
                                        backgroundColor = ClearSpendColors.SurfaceWarm,
                                        contentColor = ClearSpendColors.NeutralGrey
                                    )
                                }
                                PremiumPopupMenu(
                                    testTagPrefix = "ledger_entry_menu_${entry.id}",
                                    actions = listOf(
                                        ClearSpendMenuAction("edit", "Edit Entry", Icons.Rounded.Edit) { onEditLedgerEntry(entry) },
                                        ClearSpendMenuAction("delete", "Delete Entry", Icons.Rounded.DeleteOutline, isDestructive = true) { deletingEntry = entry }
                                    )
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (settlements.isEmpty()) {
                    item {
                        ClearSpendEmptyState(
                            icon = Icons.Rounded.Handshake,
                            title = "No Settlements Recorded",
                            message = "Record partial or full repayments while keeping original transactions intact.",
                            actionLabel = "Record Settlement",
                            onAction = { onRecordSettlement(friendId) }
                        )
                    }
                } else {
                    items(settlements, key = { it.id }) { s ->
                        val isIncoming = s.direction == SettlementDirection.FRIEND_PAID_ME
                        ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isIncoming) "${friend.name} returned money" else "You paid ${friend.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ClearSpendColors.NavyInk
                                    )
                                    Text(
                                        "${s.paymentMethod} • ${DateUtils.formatDateTime(s.dateMillis, dateFormat)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ClearSpendColors.NeutralGrey
                                    )
                                    if (s.notes.isNotBlank()) {
                                        Text(s.notes, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        MoneyUtils.formatPaise(s.amountPaise, currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ClearSpendColors.SoftIndigo
                                    )
                                    IconButton(onClick = { deletingSettlement = s }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete settlement", tint = ClearSpendColors.DeepRose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (auditLogs.isEmpty()) {
                    item {
                        ClearSpendEmptyState(
                            icon = Icons.Rounded.History,
                            title = "Audit History",
                            message = "Every creation, edit, settlement, and deletion for ${friend.name} is logged automatically."
                        )
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(log.action, ClearSpendColors.Lavender, ClearSpendColors.DeepIndigo)
                                Text(DateUtils.formatDateTime(log.timestamp, dateFormat), style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(log.summary, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NavyInk)
                        }
                    }
                }
            }
        }
    }

    deletingEntry?.let { entry ->
        ConfirmDestructiveDialog(
            title = "Delete Ledger Entry?",
            message = "Remove '${entry.description}' (${MoneyUtils.formatPaise(entry.amountPaise, currency)})? Balances will recalculate immediately.",
            onConfirm = { onDeleteLedgerEntry(entry) },
            onDismiss = { deletingEntry = null }
        )
    }

    deletingSettlement?.let { s ->
        ConfirmDestructiveDialog(
            title = "Delete Settlement?",
            message = "Remove settlement of ${MoneyUtils.formatPaise(s.amountPaise, currency)}?",
            onConfirm = { onDeleteSettlement(s) },
            onDismiss = { deletingSettlement = null }
        )
    }

    if (confirmDeleteFriend) {
        ConfirmDestructiveDialog(
            title = "Delete ${friend.name}?",
            message = "This will permanently remove ${friend.name} and all ledger entries.",
            onConfirm = {
                onDeleteFriend(friend)
                onBack()
            },
            onDismiss = { confirmDeleteFriend = false }
        )
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = ClearSpendColors.NavyInk) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}

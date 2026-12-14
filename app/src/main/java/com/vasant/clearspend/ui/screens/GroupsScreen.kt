package com.vasant.clearspend.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.AccountingEngine
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.MoneyUtils

@Composable
fun GroupsScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onCreateGroup: (String, String, List<FriendEntity>) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onAddGroupExpense: (GroupExpenseEntity) -> Unit,
    onDeleteGroupExpense: (Long) -> Unit,
    onSettleGroupAll: (Long) -> Unit
) {
    val currency = state.settings.currencyCode
    var selectedGroupId by remember { mutableStateOf<Long?>(null) }
    var showCreateGroupSheet by remember { mutableStateOf(false) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var deletingGroup by remember { mutableStateOf<GroupEntity?>(null) }

    val activeGroup = state.groups.firstOrNull { it.id == selectedGroupId }

    if (activeGroup != null) {
        // Intercept hardware/gesture Back press so user returns to Groups list instead of exiting GroupsScreen
        BackHandler { selectedGroupId = null }

        val members = remember(state.groupMembers, activeGroup.id) { state.groupMembers.filter { it.groupId == activeGroup.id } }
        val expenses = remember(state.groupExpenses, activeGroup.id) { state.groupExpenses.filter { it.groupId == activeGroup.id } }
        val balances = remember(members, expenses) { AccountingEngine.calculateGroupBalances(members, expenses) }
        val simplified = remember(balances) { AccountingEngine.simplifyGroupDebts(balances) }

        LazyColumn(
            modifier = Modifier.fillMaxSize().background(ClearSpendColors.WarmIvory).testTag("group_detail_screen"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { selectedGroupId = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to groups", tint = ClearSpendColors.NavyInk)
                        }
                        Column {
                            Text(activeGroup.name, style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                            Text("${members.size} members • ${expenses.size} shared expenses", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                        }
                    }
                    FilledTonalButton(
                        onClick = { showAddExpenseSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = ClearSpendColors.SoftIndigo, contentColor = ClearSpendColors.PureWhite)
                    ) { Text("Split") }
                }
            }

            item {
                ClearSpendCard(modifier = Modifier.fillMaxWidth(), containerColor = ClearSpendColors.LavenderSoft) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Simplified Settlements", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                        if (simplified.isNotEmpty()) {
                            TextButton(onClick = { onSettleGroupAll(activeGroup.id) }) {
                                Text("Settle All", color = ClearSpendColors.SoftIndigo)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (simplified.isEmpty()) {
                        Text("All group balances are settled!", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.DeepIndigo)
                    } else {
                        simplified.forEach { tr ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${tr.fromMember.memberName} → ${tr.toMember.memberName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = ClearSpendColors.NavyInk
                                )
                                Text(
                                    MoneyUtils.formatPaise(tr.amountPaise, currency),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ClearSpendColors.SoftIndigo
                                )
                            }
                        }
                    }
                }
            }

            item {
                ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Member Balances", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                    Spacer(Modifier.height(8.dp))
                    balances.forEach { mb ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(mb.member.memberName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
                                Text(
                                    "Paid ${MoneyUtils.formatPaise(mb.paidPaise, currency)} • Share ${MoneyUtils.formatPaise(mb.sharePaise, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClearSpendColors.NeutralGrey
                                )
                            }
                            Text(
                                MoneyUtils.formatPaise(mb.netPaise, currency, showPlusSign = true),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (mb.netPaise >= 0) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                            )
                        }
                    }
                }
            }

            item { Text("Group Expenses", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk) }

            if (expenses.isEmpty()) {
                item {
                    ClearSpendEmptyState(
                        icon = Icons.Rounded.Receipt,
                        title = "No Shared Expenses",
                        message = "Add a shared dinner, hostel bill, or trip expense and split equally, by custom amounts, or by percentage.",
                        actionLabel = "Add Split Expense",
                        onAction = { showAddExpenseSheet = true }
                    )
                }
            } else {
                items(expenses, key = { it.id }) { exp ->
                    val payerName = members.firstOrNull { it.id == exp.paidByMemberId }?.memberName ?: "Member"
                    ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                                Text(
                                    "Paid by $payerName • ${exp.splitType} split • ${DateUtils.formatShortDate(exp.dateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ClearSpendColors.NeutralGrey
                                )
                                if (exp.isSettled) {
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill("Settled", ClearSpendColors.Lavender, ClearSpendColors.DeepIndigo)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(MoneyUtils.formatPaise(exp.totalAmountPaise, currency), style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                                IconButton(onClick = { onDeleteGroupExpense(exp.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ClearSpendColors.DeepRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddExpenseSheet) {
            AddGroupExpenseSheet(
                groupId = activeGroup.id,
                members = members,
                currencyCode = currency,
                onDismiss = { showAddExpenseSheet = false },
                onSave = {
                    onAddGroupExpense(it)
                    showAddExpenseSheet = false
                }
            )
        }
        return
    }

    // Group List View
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ClearSpendColors.WarmIvory).testTag("groups_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text("Friend Groups", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                        Text("Optional group expense splitting", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                FilledTonalButton(
                    onClick = { showCreateGroupSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = ClearSpendColors.SoftIndigo, contentColor = ClearSpendColors.PureWhite)
                ) { Text("Create") }
            }
        }

        if (state.groups.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.Groups,
                    title = "No Groups Created",
                    message = "Create groups for College Friends, Hostel Mates, Roommates, or Trips to split bills effortlessly.",
                    actionLabel = "Create Group",
                    onAction = { showCreateGroupSheet = true }
                )
            }
        } else {
            items(state.groups, key = { it.id }) { group ->
                val membersCount = state.groupMembers.count { it.groupId == group.id }
                val totalGroupSpend = state.groupExpenses.filter { it.groupId == group.id }.sumOf { it.totalAmountPaise }
                ClearSpendCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedGroupId = group.id }
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.name, style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            if (group.description.isNotBlank()) {
                                Text(group.description, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                            }
                            Text("$membersCount members • Total ${MoneyUtils.formatPaise(totalGroupSpend, currency)}", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.SoftIndigo)
                        }
                        IconButton(onClick = { deletingGroup = group }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete group", tint = ClearSpendColors.DeepRose)
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroupSheet) {
        CreateGroupSheet(
            friends = state.friends,
            onDismiss = { showCreateGroupSheet = false },
            onCreate = { name, desc, chosen ->
                onCreateGroup(name, desc, chosen)
                showCreateGroupSheet = false
            }
        )
    }

    deletingGroup?.let { g ->
        ConfirmDestructiveDialog(
            title = "Delete Group '${g.name}'?",
            message = "Removes the group and its split expense records.",
            onConfirm = { onDeleteGroup(g.id) },
            onDismiss = { deletingGroup = null }
        )
    }
}

@Composable
private fun CreateGroupSheet(
    friends: List<FriendEntity>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<FriendEntity>) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var error by remember { mutableStateOf<String?>(null) }

    ClearSpendModalSheet(
        title = "Create Friend Group",
        subtitle = "Split hostel, mess & trip bills cleanly",
        headerIcon = Icons.Rounded.Groups,
        onDismiss = onDismiss,
        primaryActionLabel = "Create Group",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionTestTag = "save_group_button",
        errorMessage = error,
        onPrimaryAction = {
            if (name.trim().isEmpty()) {
                error = "Enter a group name."
                return@ClearSpendModalSheet
            }
            onCreate(name.trim(), description.trim(), friends.filter { selectedIds.contains(it.id) })
        }
    ) {
        ClearSpendTextField(
            value = name,
            onValueChange = { name = it; error = null },
            label = "Group Name",
            placeholder = "Hostel Roommates, Goa Trip...",
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = error != null
        )
        ClearSpendTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description (Optional)",
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        Text("Select Friends (You are included automatically)", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
        if (friends.isEmpty()) {
            Text("Tip: Add friends in Friends Ledger to include them here.", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(friends) { f ->
                    val chosen = selectedIds.contains(f.id)
                    FilterChip(
                        selected = chosen,
                        onClick = { if (chosen) selectedIds.remove(f.id) else selectedIds.add(f.id) },
                        label = { Text(f.name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ClearSpendColors.Lavender, selectedLabelColor = ClearSpendColors.DeepIndigo, containerColor = ClearSpendColors.PureWhite)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddGroupExpenseSheet(
    groupId: Long,
    members: List<GroupMemberEntity>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (GroupExpenseEntity) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val symbol = MoneyUtils.currencySpec(currencyCode).symbol
    var title by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var payerId by rememberSaveable(groupId) { mutableStateOf(members.firstOrNull()?.id) }
    val payer = members.firstOrNull { it.id == payerId } ?: members.firstOrNull()
    var splitType by rememberSaveable { mutableStateOf(SplitType.EQUAL) }
    val participantIds = remember(members) { mutableStateListOf<Long>().apply { addAll(members.map { it.id }) } }
    val customInputs = remember(members) { mutableStateMapOf<Long, String>() }
    var error by remember { mutableStateOf<String?>(null) }

    ClearSpendModalSheet(
        title = "Add Split Expense",
        subtitle = "Equal, exact amount, or percentage split",
        headerIcon = Icons.Rounded.CallSplit,
        onDismiss = onDismiss,
        primaryActionLabel = "Save Split Expense",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionTestTag = "save_group_expense_button",
        errorMessage = error,
        onPrimaryAction = {
            val totalPaise = MoneyUtils.parseRupeesToPaise(amountText)
            val p = payer
            if (totalPaise == null || totalPaise <= 0L) {
                error = "Enter a valid total amount."
                return@ClearSpendModalSheet
            }
            if (p == null || participantIds.isEmpty()) {
                error = "Select a payer and at least one participant."
                return@ClearSpendModalSheet
            }
            val splits: Map<Long, Long> = when (splitType) {
                SplitType.EQUAL -> AccountingEngine.splitEqualPaise(totalPaise, participantIds.toList())
                SplitType.EXACT -> {
                    val map = participantIds.associateWith { id ->
                        MoneyUtils.parseRupeesToPaise(customInputs[id].orEmpty()) ?: 0L
                    }
                    if (map.values.sum() != totalPaise) {
                        error = "Custom amounts must sum exactly to ${MoneyUtils.formatPaise(totalPaise, currencyCode)}."
                        return@ClearSpendModalSheet
                    }
                    map
                }
                SplitType.PERCENTAGE -> {
                    val pctMap = participantIds.associateWith { id ->
                        customInputs[id]?.trim()?.toIntOrNull() ?: 0
                    }
                    if (pctMap.values.sum() != 100) {
                        error = "Percentages must sum to 100%."
                        return@ClearSpendModalSheet
                    }
                    AccountingEngine.splitByPercentagePaise(totalPaise, pctMap)
                }
                else -> AccountingEngine.splitEqualPaise(totalPaise, participantIds.toList())
            }
            onSave(
                GroupExpenseEntity(
                    groupId = groupId,
                    title = title.trim().ifBlank { "Shared Expense" },
                    totalAmountPaise = totalPaise,
                    paidByMemberId = p.id,
                    splitType = splitType,
                    splitsJson = AccountingEngine.encodeSplitsJson(splits),
                    dateMillis = System.currentTimeMillis()
                )
            )
        }
    ) {
        ClearSpendTextField(
            value = title,
            onValueChange = { title = it },
            label = "Expense Title",
            placeholder = "Dinner, Cab, Groceries...",
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )
        ClearSpendTextField(
            value = amountText,
            onValueChange = { amountText = it; error = null },
            label = "Total Amount ($currencyCode)",
            prefixText = "$symbol ",
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            isError = error != null
        )
        payer?.let { p ->
            AnimatedDropdownMenu(
                label = "Paid By",
                selectedItem = p,
                items = members,
                itemLabel = { it.memberName },
                onItemSelected = { payerId = it.id }
            )
        }
        Text("Split Method", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(SplitType.EQUAL to "Equal", SplitType.EXACT to "Custom Amt", SplitType.PERCENTAGE to "Percent %").forEach { (key, label) ->
                FilterChip(
                    selected = splitType == key,
                    onClick = { splitType = key; error = null },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ClearSpendColors.SoftIndigo, selectedLabelColor = ClearSpendColors.PureWhite, containerColor = ClearSpendColors.PureWhite)
                )
            }
        }
        Text("Participants", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
        members.forEach { m ->
            val included = participantIds.contains(m.id)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = included,
                        onCheckedChange = { checked ->
                            if (checked) {
                                if (!participantIds.contains(m.id)) participantIds.add(m.id)
                            } else participantIds.remove(m.id)
                        },
                        colors = CheckboxDefaults.colors(checkedColor = ClearSpendColors.SoftIndigo)
                    )
                    Text(m.memberName, style = MaterialTheme.typography.bodyMedium, color = ClearSpendColors.NavyInk)
                }
                if (included && splitType != SplitType.EQUAL) {
                    OutlinedTextField(
                        value = customInputs[m.id] ?: "",
                        onValueChange = { customInputs[m.id] = it; error = null },
                        placeholder = { Text(if (splitType == SplitType.PERCENTAGE) "%" else symbol) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.width(105.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }
    }
}

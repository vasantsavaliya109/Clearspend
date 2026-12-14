package com.vasant.clearspend.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.vasant.clearspend.data.local.ExpenseEntity
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    state: ClearSpendUiState,
    onAddExpense: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onShareExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenRecurring: () -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedMethod by remember { mutableStateOf("All") }
    var inspectingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var contextMenuExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val filtered = remember(state.expenses, searchQuery, selectedCategory, selectedMethod) {
        state.expenses.filter { exp ->
            val q = searchQuery.trim()
            val matchesQ = q.isEmpty() ||
                exp.title.contains(q, ignoreCase = true) ||
                exp.categoryName.contains(q, ignoreCase = true) ||
                exp.notes.contains(q, ignoreCase = true) ||
                exp.description.contains(q, ignoreCase = true) ||
                exp.tags.contains(q, ignoreCase = true)
            val matchesCat = selectedCategory == "All" || exp.categoryName == selectedCategory
            val matchesMethod = selectedMethod == "All" || exp.paymentMethod == selectedMethod
            matchesQ && matchesCat && matchesMethod
        }
    }

    val filteredTotal = remember(filtered) { filtered.sumOf { it.amountPaise } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("expenses_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily Expenses", style = MaterialTheme.typography.headlineLarge, color = ClearSpendColors.NavyInk)
                    Text("${filtered.size} transactions • ${MoneyUtils.formatPaise(filteredTotal, currency)}", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                }
                FilledTonalButton(
                    onClick = onOpenRecurring,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.Lavender,
                        contentColor = ClearSpendColors.DeepIndigo
                    )
                ) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recurring")
                }
            }
        }

        // Search Bar
        item {
            ClearSpendTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search expenses, notes, tags...",
                leadingIcon = Icons.Rounded.Search,
                testTag = "expense_search_input"
            )
        }

        // Category Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All Categories") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.SoftIndigo,
                            selectedLabelColor = ClearSpendColors.PureWhite,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
                items(state.expenseCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = if (selectedCategory == cat.name) "All" else cat.name },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }
        }

        // Payment Method Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All") + state.settings.allPaymentMethods) { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(if (method == "All") "All Methods" else method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.NavyInk,
                            selectedLabelColor = ClearSpendColors.PureWhite,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = if (state.expenses.isEmpty()) "No Expenses Recorded" else "No Matching Expenses",
                    message = if (state.expenses.isEmpty()) {
                        "Tap Quick Add to log bus fare, meals, books, or any daily spend."
                    } else {
                        "Try adjusting your search query or clearing active filters."
                    },
                    actionLabel = if (state.expenses.isEmpty()) "Add Expense" else "Reset Filters",
                    onAction = {
                        if (state.expenses.isEmpty()) onAddExpense()
                        else {
                            searchQuery = ""
                            selectedCategory = "All"
                            selectedMethod = "All"
                        }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { expense ->
                val catMeta = state.categories.firstOrNull { it.name == expense.categoryName }
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        when (value) {
                            SwipeToDismissBoxValue.EndToStart -> {
                                onDeleteExpense(expense)
                                true
                            }
                            SwipeToDismissBoxValue.StartToEnd -> {
                                onDuplicateExpense(expense)
                                false
                            }
                            else -> false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        val color by animateColorAsState(
                            targetValue = when (dismissState.targetValue) {
                                SwipeToDismissBoxValue.EndToStart -> ClearSpendColors.RoseTint
                                SwipeToDismissBoxValue.StartToEnd -> ClearSpendColors.Lavender
                                else -> ClearSpendColors.WarmIvory
                            },
                            label = "swipe_bg"
                        )
                        val alignment = when (dismissState.targetValue) {
                            SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                            else -> Alignment.CenterEnd
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(color)
                                .padding(horizontal = 20.dp),
                            contentAlignment = alignment
                        ) {
                            if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = ClearSpendColors.DeepIndigo)
                                    Text("Duplicate", color = ClearSpendColors.DeepIndigo, style = MaterialTheme.typography.labelLarge)
                                }
                            } else if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Delete", color = ClearSpendColors.DeepRose, style = MaterialTheme.typography.labelLarge)
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ClearSpendColors.DeepRose)
                                }
                            }
                        }
                    },
                    content = {
                        ExpenseRowCard(
                            expense = expense,
                            iconKey = catMeta?.iconKey ?: "category",
                            colorHex = catMeta?.colorHex ?: "#6658B5",
                            currencyCode = currency,
                            dateFormat = dateFormat,
                            onViewDetails = { inspectingExpense = expense },
                            onLongPress = { contextMenuExpense = expense },
                            onEdit = { onEditExpense(expense) },
                            onDuplicate = { onDuplicateExpense(expense) },
                            onShare = { onShareExpense(expense) },
                            onDelete = { deletingExpense = expense }
                        )
                    }
                )
            }
        }
    }

    contextMenuExpense?.let { exp ->
        AnimatedContextMenu(
            expanded = true,
            onDismiss = { contextMenuExpense = null },
            title = exp.title,
            subtitle = "${MoneyUtils.formatPaise(exp.amountPaise, currency)} • ${exp.categoryName}",
            actions = listOf(
                ClearSpendMenuAction("view", "View Details", Icons.Rounded.Visibility) { inspectingExpense = exp },
                ClearSpendMenuAction("edit", "Edit", Icons.Rounded.Edit) { onEditExpense(exp) },
                ClearSpendMenuAction("duplicate", "Duplicate", Icons.Rounded.ContentCopy) { onDuplicateExpense(exp) },
                ClearSpendMenuAction("share", "Share", Icons.Rounded.Share) { onShareExpense(exp) },
                ClearSpendMenuAction("delete", "Delete", Icons.Rounded.DeleteOutline, isDestructive = true) { deletingExpense = exp }
            )
        )
    }

    inspectingExpense?.let { exp ->
        ExpenseDetailDialog(
            expense = exp,
            currencyCode = currency,
            dateFormat = dateFormat,
            onDismiss = { inspectingExpense = null },
            onEdit = { inspectingExpense = null; onEditExpense(exp) },
            onShare = { onShareExpense(exp) },
            onDelete = { inspectingExpense = null; deletingExpense = exp }
        )
    }

    deletingExpense?.let { exp ->
        ConfirmDestructiveDialog(
            title = "Delete Expense?",
            message = "Delete '${exp.title}' (${MoneyUtils.formatPaise(exp.amountPaise, currency)})? You can undo immediately.",
            onConfirm = { onDeleteExpense(exp) },
            onDismiss = { deletingExpense = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpenseRowCard(
    expense: ExpenseEntity,
    iconKey: String,
    colorHex: String,
    currencyCode: String,
    dateFormat: String,
    onViewDetails: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onViewDetails,
                onLongClick = onLongPress
            ),
        shape = RoundedCornerShape(20.dp),
        color = ClearSpendColors.PureWhite,
        border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(iconKey = iconKey, colorHex = colorHex)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ClearSpendColors.NavyInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (expense.isRecurringGenerated) {
                        Icon(Icons.Rounded.Repeat, contentDescription = "Recurring", tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(14.dp))
                    }
                    if (!expense.receiptUri.isNullOrBlank()) {
                        Icon(Icons.Rounded.Image, contentDescription = "Has receipt", tint = ClearSpendColors.NeutralGrey, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${expense.categoryName} • ${expense.paymentMethod} • ${DateUtils.formatShortDate(expense.dateMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClearSpendColors.NeutralGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "-${MoneyUtils.formatPaise(expense.amountPaise, currencyCode)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ClearSpendColors.DeepRose
                )
                Text(
                    text = DateUtils.formatTime(expense.dateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = ClearSpendColors.NeutralGrey
                )
            }
            PremiumPopupMenu(
                testTagPrefix = "expense_menu_${expense.id}",
                actions = listOf(
                    ClearSpendMenuAction("view", "View Details", Icons.Rounded.Visibility, onClick = onViewDetails),
                    ClearSpendMenuAction("edit", "Edit", Icons.Rounded.Edit, onClick = onEdit),
                    ClearSpendMenuAction("duplicate", "Duplicate", Icons.Rounded.ContentCopy, onClick = onDuplicate),
                    ClearSpendMenuAction("share", "Share", Icons.Rounded.Share, onClick = onShare),
                    ClearSpendMenuAction("delete", "Delete", Icons.Rounded.DeleteOutline, isDestructive = true, onClick = onDelete)
                )
            )
        }
    }
}

@Composable
fun ExpenseDetailDialog(
    expense: ExpenseEntity,
    currencyCode: String,
    dateFormat: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClearSpendColors.PureWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(expense.title, style = MaterialTheme.typography.titleLarge, color = ClearSpendColors.NavyInk)
                Text(
                    MoneyUtils.formatPaise(expense.amountPaise, currencyCode),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ClearSpendColors.DeepRose
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailLine("Category", expense.categoryName)
                DetailLine("Date & Time", DateUtils.formatDateTime(expense.dateMillis, dateFormat))
                DetailLine("Payment Method", expense.paymentMethod)
                DetailLine("Paid By", expense.paidBy)
                if (expense.upiRefId.isNotBlank()) DetailLine("UPI Ref ID", expense.upiRefId)
                if (expense.tags.isNotBlank()) DetailLine("Tags", expense.tags)
                if (expense.description.isNotBlank()) DetailLine("Description", expense.description)
                if (expense.notes.isNotBlank()) DetailLine("Notes", expense.notes)
                if (!expense.receiptUri.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    AsyncImage(
                        model = expense.receiptUri,
                        contentDescription = "Receipt image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onShare) { Text("Share", color = ClearSpendColors.SoftIndigo) }
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Edit") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) { Text("Delete", color = ClearSpendColors.DeepRose) }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
    }
}

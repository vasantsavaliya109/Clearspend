package com.vasant.clearspend.ui.sheets

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.ui.components.AnimatedDropdownMenu
import com.vasant.clearspend.ui.components.ClearSpendModalSheet
import com.vasant.clearspend.ui.components.ClearSpendTextField
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.FriendBalanceSummary
import com.vasant.clearspend.util.MoneyUtils
import java.io.File
import java.io.FileOutputStream

private fun persistPickedImageToInternal(context: Context, uri: Uri, folder: String = "receipts"): String? {
    return try {
        val dir = File(context.filesDir, folder).apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        }
        file.absolutePath
    } catch (_: Exception) {
        uri.toString()
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = ClearSpendColors.NeutralGrey,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorSheet(
    existing: ExpenseEntity?,
    categories: List<CategoryEntity>,
    paymentMethods: List<String>,
    currencyCode: String,
    dateFormat: String,
    onDismiss: () -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onSave: (ExpenseEntity, Boolean) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val currencySymbol = MoneyUtils.currencySpec(currencyCode).symbol
    val categoryNames = remember(categories) {
        val names = categories.map { it.name }
        if (names.isEmpty()) listOf("Transport", "Food", "Breakfast", "Lunch", "Dinner", "Shopping", "Education", "Other") else names
    }

    val existingKey = existing?.id ?: -1L
    var amountText by rememberSaveable(existingKey) {
        mutableStateOf(existing?.let { MoneyUtils.paiseToEditableString(it.amountPaise) } ?: "")
    }
    var title by rememberSaveable(existingKey) { mutableStateOf(existing?.title ?: "") }
    var selectedCategory by rememberSaveable(existingKey) {
        mutableStateOf(existing?.categoryName ?: categoryNames.first())
    }
    var selectedMethod by rememberSaveable(existingKey) {
        mutableStateOf(existing?.paymentMethod ?: paymentMethods.firstOrNull() ?: "UPI")
    }
    var dateMillis by rememberSaveable(existingKey) { mutableStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var upiRef by rememberSaveable(existingKey) { mutableStateOf(existing?.upiRefId ?: "") }
    var description by rememberSaveable(existingKey) { mutableStateOf(existing?.description ?: "") }
    var notes by rememberSaveable(existingKey) { mutableStateOf(existing?.notes ?: "") }
    var tags by rememberSaveable(existingKey) { mutableStateOf(existing?.tags ?: "") }
    var paidBy by rememberSaveable(existingKey) { mutableStateOf(existing?.paidBy ?: "Me") }
    var receiptUri by rememberSaveable(existingKey) { mutableStateOf(existing?.receiptUri) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCustomCategoryInput by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(categoryNames) {
        if (selectedCategory !in categoryNames && categoryNames.isNotEmpty()) {
            selectedCategory = categoryNames.first()
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            receiptUri = persistPickedImageToInternal(context, uri, "receipts")
        }
    }

    fun submitExpense() {
        val paise = MoneyUtils.parseRupeesToPaise(amountText)
        if (paise == null || paise <= 0L) {
            errorText = "Please enter a valid positive amount."
            return
        }
        val finalTitle = title.trim().ifBlank { selectedCategory }
        val catId = categories.firstOrNull { it.name == selectedCategory }?.id ?: 0L
        onSave(
            ExpenseEntity(
                id = existing?.id ?: 0,
                title = finalTitle,
                amountPaise = paise,
                categoryId = catId,
                categoryName = selectedCategory,
                dateMillis = dateMillis,
                paymentMethod = selectedMethod,
                upiRefId = upiRef.trim(),
                description = description.trim(),
                notes = notes.trim(),
                receiptUri = receiptUri,
                tags = tags.trim(),
                paidBy = paidBy.trim().ifBlank { "Me" },
                isRecurringGenerated = existing?.isRecurringGenerated ?: false,
                recurringId = existing?.recurringId,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            ),
            existing != null
        )
        onDismiss()
    }

    ClearSpendModalSheet(
        title = if (existing == null) "Add Expense" else "Edit Expense",
        subtitle = "Log spend accurately to your personal ledger",
        headerIcon = Icons.Rounded.ReceiptLong,
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Save Expense" else "Update Expense",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionTestTag = "save_expense_button",
        errorMessage = errorText,
        onPrimaryAction = { submitExpense() }
    ) {
        // Highlighted Amount & Title Group
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ClearSpendColors.WarmIvory,
            border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClearSpendTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = "Amount ($currencyCode)",
                    placeholder = "e.g. 120 or 45.50",
                    prefixText = "$currencySymbol ",
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    isError = errorText != null,
                    testTag = "expense_amount_input"
                )

                ClearSpendTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = "Title",
                    placeholder = "College bus fare, Canteen lunch, Books...",
                    leadingIcon = Icons.Rounded.EditNote,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    testTag = "expense_title_input"
                )
            }
        }

        // Category Selector + Custom Category
        AnimatedDropdownMenu(
            label = "Category",
            selectedItem = selectedCategory,
            items = categoryNames,
            itemLabel = { it },
            onItemSelected = { selectedCategory = it },
            leadingIcon = Icons.Rounded.Category,
            testTag = "expense_category_dropdown"
        )

        if (!showCustomCategoryInput) {
            TextButton(
                onClick = { showCustomCategoryInput = true },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = ClearSpendColors.SoftIndigo)
                Spacer(Modifier.width(4.dp))
                Text("Create custom category", color = ClearSpendColors.SoftIndigo, style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClearSpendTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = "New Category",
                    placeholder = "Hostel Mess, Xerox...",
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val clean = newCategoryName.trim()
                        if (clean.isNotEmpty()) {
                            onAddCustomCategory(clean)
                            selectedCategory = clean
                            newCategoryName = ""
                            showCustomCategoryInput = false
                            focusManager.clearFocus()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                ) { Text("Add") }
            }
        }

        // Payment Method Chips
        Column {
            SheetSectionLabel("Payment Method")
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods) { method ->
                    val selected = method == selectedMethod
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.PureWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ClearSpendColors.BorderSand,
                            selectedBorderColor = ClearSpendColors.SoftIndigo
                        )
                    )
                }
            }
        }

        // Date Selector Row
        Surface(
            onClick = {
                focusManager.clearFocus()
                showDatePicker = true
            },
            shape = RoundedCornerShape(14.dp),
            color = ClearSpendColors.WarmIvory,
            border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Date & Time", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        Text(
                            DateUtils.formatDateTime(dateMillis, dateFormat),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = ClearSpendColors.NavyInk
                        )
                    }
                }
                Text("Change", style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.SoftIndigo)
            }
        }

        if (selectedMethod.equals("UPI", ignoreCase = true) || selectedMethod.equals("Bank Transfer", ignoreCase = true)) {
            ClearSpendTextField(
                value = upiRef,
                onValueChange = { upiRef = it },
                label = "UPI / Transaction Ref ID (Optional)",
                placeholder = "Manual reference number",
                leadingIcon = Icons.Rounded.Tag,
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )
        }

        SheetSectionLabel("Additional Details (Optional)")

        ClearSpendTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description",
            placeholder = "Short details",
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ClearSpendTextField(
                value = tags,
                onValueChange = { tags = it },
                label = "Tags",
                placeholder = "college, daily",
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f)
            )
            ClearSpendTextField(
                value = paidBy,
                onValueChange = { paidBy = it },
                label = "Paid By",
                placeholder = "Me",
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.weight(1f)
            )
        }

        ClearSpendTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Notes",
            placeholder = "Any extra remarks...",
            singleLine = false,
            maxLines = 3
        )

        // Receipt Photo Picker
        Surface(
            onClick = {
                focusManager.clearFocus()
                receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            shape = RoundedCornerShape(14.dp),
            color = ClearSpendColors.WarmIvory,
            border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (receiptUri != null) {
                        AsyncImage(
                            model = receiptUri,
                            contentDescription = "Receipt thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ClearSpendColors.Lavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = ClearSpendColors.SoftIndigo)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            if (receiptUri != null) "Receipt attached" else "Attach Receipt Photo",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = ClearSpendColors.NavyInk
                        )
                        Text("Optional • stored privately on device", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                if (receiptUri != null) {
                    IconButton(onClick = { receiptUri = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove receipt", tint = ClearSpendColors.DeepRose)
                    }
                } else {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = ClearSpendColors.SoftIndigo)
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { utcPicked ->
                        dateMillis = DateUtils.utcPickerMillisToLocalDate(utcPicked, dateMillis)
                    }
                    showDatePicker = false
                }) { Text("Confirm", color = ClearSpendColors.SoftIndigo) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = ClearSpendColors.NeutralGrey) }
            }
        ) { DatePicker(state = pickerState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeEditorSheet(
    existing: IncomeEntity?,
    categories: List<CategoryEntity>,
    paymentMethods: List<String>,
    currencyCode: String,
    dateFormat: String,
    onDismiss: () -> Unit,
    onSave: (IncomeEntity, Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val currencySymbol = MoneyUtils.currencySpec(currencyCode).symbol
    val incomeCats = remember(categories) {
        val list = categories.map { it.name }
        if (list.isEmpty()) {
            listOf("Pocket Money", "Scholarship", "Family Allowance", "Part-time Work", "Freelancing", "Gift", "Refund", "Other Income")
        } else list
    }

    val existingKey = existing?.id ?: -1L
    var amountText by rememberSaveable(existingKey) {
        mutableStateOf(existing?.let { MoneyUtils.paiseToEditableString(it.amountPaise) } ?: "")
    }
    var title by rememberSaveable(existingKey) { mutableStateOf(existing?.title ?: "") }
    var selectedCategory by rememberSaveable(existingKey) { mutableStateOf(existing?.category ?: incomeCats.first()) }
    var source by rememberSaveable(existingKey) { mutableStateOf(existing?.source ?: "") }
    var selectedMethod by rememberSaveable(existingKey) { mutableStateOf(existing?.paymentMethod ?: "Bank Transfer") }
    var dateMillis by rememberSaveable(existingKey) { mutableStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var notes by rememberSaveable(existingKey) { mutableStateOf(existing?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(incomeCats) {
        if (selectedCategory !in incomeCats && incomeCats.isNotEmpty()) {
            selectedCategory = incomeCats.first()
        }
    }

    ClearSpendModalSheet(
        title = if (existing == null) "Add Income" else "Edit Income",
        subtitle = "Record pocket money, stipend, or earnings",
        headerIcon = Icons.Rounded.AccountBalanceWallet,
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Save Income" else "Update Income",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionTestTag = "save_income_button",
        errorMessage = errorText,
        onPrimaryAction = {
            val paise = MoneyUtils.parseRupeesToPaise(amountText)
            if (paise == null || paise <= 0L) {
                errorText = "Please enter a valid positive amount."
                return@ClearSpendModalSheet
            }
            onSave(
                IncomeEntity(
                    id = existing?.id ?: 0,
                    title = title.trim().ifBlank { selectedCategory },
                    amountPaise = paise,
                    category = selectedCategory,
                    source = source.trim(),
                    dateMillis = dateMillis,
                    paymentMethod = selectedMethod,
                    notes = notes.trim(),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                ),
                existing != null
            )
            onDismiss()
        }
    ) {
        ClearSpendTextField(
            value = amountText,
            onValueChange = { amountText = it; errorText = null },
            label = "Amount ($currencyCode)",
            placeholder = "e.g. 5000",
            prefixText = "$currencySymbol ",
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = errorText != null,
            testTag = "income_amount_input"
        )

        ClearSpendTextField(
            value = title,
            onValueChange = { title = it },
            label = "Title",
            placeholder = "Monthly pocket money, Freelance project...",
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        AnimatedDropdownMenu(
            label = "Income Category",
            selectedItem = selectedCategory,
            items = incomeCats,
            itemLabel = { it },
            onItemSelected = { selectedCategory = it },
            leadingIcon = Icons.Rounded.AccountBalanceWallet
        )

        ClearSpendTextField(
            value = source,
            onValueChange = { source = it },
            label = "Source (Optional)",
            placeholder = "Parents, University, Client...",
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        Column {
            SheetSectionLabel("Received Via")
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods) { method ->
                    val selected = method == selectedMethod
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }
        }

        Surface(
            onClick = {
                focusManager.clearFocus()
                showDatePicker = true
            },
            shape = RoundedCornerShape(14.dp),
            color = ClearSpendColors.WarmIvory,
            border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(DateUtils.formatDate(dateMillis, dateFormat), color = ClearSpendColors.NavyInk)
                Text("Change Date", color = ClearSpendColors.SoftIndigo, style = MaterialTheme.typography.labelLarge)
            }
        }

        ClearSpendTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Notes (Optional)",
            singleLine = false,
            maxLines = 3
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { utcPicked ->
                        dateMillis = DateUtils.utcPickerMillisToLocalDate(utcPicked, dateMillis)
                    }
                    showDatePicker = false
                }) { Text("Confirm", color = ClearSpendColors.SoftIndigo) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
fun FriendEditorSheet(
    existing: FriendEntity?,
    onDismiss: () -> Unit,
    onSave: (FriendEntity, Boolean) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val existingKey = existing?.id ?: -1L
    var name by rememberSaveable(existingKey) { mutableStateOf(existing?.name ?: "") }
    var phone by rememberSaveable(existingKey) { mutableStateOf(existing?.phone ?: "") }
    var description by rememberSaveable(existingKey) { mutableStateOf(existing?.description ?: "") }
    var photoUri by rememberSaveable(existingKey) { mutableStateOf(existing?.photoUri) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = persistPickedImageToInternal(context, uri, "receipts")
    }

    ClearSpendModalSheet(
        title = if (existing == null) "Add Friend to Ledger" else "Edit Friend",
        subtitle = "Keep a dedicated 1-to-1 balance sheet",
        headerIcon = Icons.Rounded.PersonAdd,
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Add Friend" else "Save Changes",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionTestTag = "save_friend_button",
        errorMessage = errorText,
        onPrimaryAction = {
            val clean = name.trim()
            if (clean.isEmpty()) {
                errorText = "Please enter your friend's name."
                return@ClearSpendModalSheet
            }
            onSave(
                FriendEntity(
                    id = existing?.id ?: 0,
                    name = clean,
                    phone = phone.trim(),
                    photoUri = photoUri,
                    description = description.trim(),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                ),
                existing != null
            )
            onDismiss()
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ClearSpendColors.Lavender)
                    .clickable {
                        focusManager.clearFocus()
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Friend photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = "Pick photo", tint = ClearSpendColors.SoftIndigo)
                }
            }
            Column {
                Text("Profile Photo (Optional)", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                Text("Tap avatar to choose from gallery", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            }
        }

        ClearSpendTextField(
            value = name,
            onValueChange = { name = it; errorText = null },
            label = "Friend Name",
            placeholder = "Rahul, Amit, Priya...",
            leadingIcon = Icons.Rounded.Person,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = errorText != null,
            testTag = "friend_name_input"
        )

        ClearSpendTextField(
            value = phone,
            onValueChange = { phone = it },
            label = "Phone Number (Optional)",
            placeholder = "+91 98765 43210",
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            leadingIcon = Icons.Rounded.Phone
        )

        ClearSpendTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description / Tag (Optional)",
            placeholder = "College hostel mate, Roommate...",
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendLedgerEntrySheet(
    friends: List<FriendEntity>,
    initialFriendId: Long?,
    initialEntryType: String,
    existing: FriendLedgerEntryEntity?,
    paymentMethods: List<String>,
    currencyCode: String,
    dateFormat: String,
    onDismiss: () -> Unit,
    onQuickAddFriend: () -> Unit,
    onSave: (FriendLedgerEntryEntity, Boolean, Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val currencySymbol = MoneyUtils.currencySpec(currencyCode).symbol
    val existingKey = existing?.id ?: -1L

    var selectedFriendId by rememberSaveable(existingKey, initialFriendId) {
        mutableStateOf(existing?.friendId ?: initialFriendId ?: friends.firstOrNull()?.id)
    }
    val selectedFriend = friends.firstOrNull { it.id == selectedFriendId } ?: friends.firstOrNull()

    var entryType by rememberSaveable(existingKey, initialEntryType) { mutableStateOf(existing?.entryType ?: initialEntryType) }
    var amountText by rememberSaveable(existingKey) {
        mutableStateOf(existing?.let { MoneyUtils.paiseToEditableString(it.amountPaise) } ?: "")
    }
    var description by rememberSaveable(existingKey) { mutableStateOf(existing?.description ?: "") }
    var category by rememberSaveable(existingKey) { mutableStateOf(existing?.category ?: "Personal") }
    var paymentMethod by rememberSaveable(existingKey) { mutableStateOf(existing?.paymentMethod ?: "UPI") }
    var upiRef by rememberSaveable(existingKey) { mutableStateOf(existing?.upiRefId ?: "") }
    var notes by rememberSaveable(existingKey) { mutableStateOf(existing?.notes ?: "") }
    var dateMillis by rememberSaveable(existingKey) { mutableStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var dueDateMillis by rememberSaveable(existingKey) { mutableStateOf(existing?.dueDateMillis) }
    var createReminder by rememberSaveable(existingKey) { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val entryTypes = listOf(
        LedgerEntryType.GIVE_MONEY to "I Gave Money",
        LedgerEntryType.RECEIVE_MONEY to "They Gave Me",
        LedgerEntryType.EXPENSE_FOR_FRIEND to "Expense for Friend",
        LedgerEntryType.EXPENSE_PAID_BY_FRIEND to "Paid by Friend"
    )

    ClearSpendModalSheet(
        title = if (existing == null) "Friend Ledger Entry" else "Edit Ledger Entry",
        subtitle = "Track borrowing, lending & shared bills",
        headerIcon = Icons.Rounded.SwapHoriz,
        onDismiss = onDismiss,
        primaryActionLabel = if (friends.isEmpty()) "Add Friend Now" else if (existing == null) "Record Entry" else "Update Entry",
        primaryActionIcon = if (friends.isEmpty()) Icons.Rounded.PersonAdd else Icons.Rounded.Check,
        primaryActionTestTag = "save_ledger_entry_button",
        errorMessage = errorText,
        onPrimaryAction = {
            if (friends.isEmpty()) {
                onDismiss()
                onQuickAddFriend()
                return@ClearSpendModalSheet
            }
            val friend = selectedFriend
            val paise = MoneyUtils.parseRupeesToPaise(amountText)
            if (friend == null) {
                errorText = "Please select a friend."
                return@ClearSpendModalSheet
            }
            if (paise == null || paise <= 0L) {
                errorText = "Please enter a valid positive amount."
                return@ClearSpendModalSheet
            }
            val defaultDesc = entryTypes.firstOrNull { it.first == entryType }?.second ?: "Friend transaction"
            onSave(
                FriendLedgerEntryEntity(
                    id = existing?.id ?: 0,
                    friendId = friend.id,
                    amountPaise = paise,
                    entryType = entryType,
                    dateMillis = dateMillis,
                    dueDateMillis = dueDateMillis,
                    description = description.trim().ifBlank { defaultDesc },
                    category = category,
                    paymentMethod = paymentMethod,
                    upiRefId = upiRef.trim(),
                    notes = notes.trim(),
                    status = existing?.status ?: LedgerStatus.PENDING,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                ),
                existing != null,
                createReminder
            )
            onDismiss()
        }
    ) {
        if (friends.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ClearSpendColors.LavenderSoft,
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No friends added yet", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                    Text(
                        "Add a friend first to track borrowing, lending, and settlements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClearSpendColors.NeutralGrey
                    )
                }
            }
        } else {
            selectedFriend?.let { current ->
                AnimatedDropdownMenu(
                    label = "Select Friend",
                    selectedItem = current,
                    items = friends,
                    itemLabel = { it.name },
                    onItemSelected = { selectedFriendId = it.id },
                    leadingIcon = Icons.Rounded.Person
                )
            }

            Column {
                SheetSectionLabel("Transaction Direction")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entryTypes) { (key, label) ->
                        val selected = entryType == key
                        val isReceivable = key == LedgerEntryType.GIVE_MONEY || key == LedgerEntryType.EXPENSE_FOR_FRIEND
                        FilterChip(
                            selected = selected,
                            onClick = { entryType = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isReceivable) ClearSpendColors.Lavender else ClearSpendColors.RoseTint,
                                selectedLabelColor = if (isReceivable) ClearSpendColors.DeepIndigo else ClearSpendColors.DeepRose,
                                containerColor = ClearSpendColors.PureWhite
                            )
                        )
                    }
                }
            }

            ClearSpendTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = "Amount ($currencyCode)",
                placeholder = "e.g. 1500",
                prefixText = "$currencySymbol ",
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = errorText != null,
                testTag = "ledger_amount_input"
            )

            ClearSpendTextField(
                value = description,
                onValueChange = { description = it },
                label = "Description",
                placeholder = "Dinner split, Bus pass loan, Hostel rent...",
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods) { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }

            if (paymentMethod.equals("UPI", ignoreCase = true)) {
                ClearSpendTextField(
                    value = upiRef,
                    onValueChange = { upiRef = it },
                    label = "UPI Reference ID (Optional)",
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
            }

            // Optional Due Date + Repayment Reminder
            Surface(
                onClick = {
                    focusManager.clearFocus()
                    showDueDatePicker = true
                },
                shape = RoundedCornerShape(14.dp),
                color = ClearSpendColors.WarmIvory,
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Due Date (Optional)", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        Text(
                            dueDateMillis?.let { DateUtils.formatDate(it, dateFormat) } ?: "Not set",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClearSpendColors.NavyInk
                        )
                    }
                    if (dueDateMillis != null) {
                        TextButton(onClick = { dueDateMillis = null; createReminder = false }) {
                            Text("Clear", color = ClearSpendColors.DeepRose)
                        }
                    } else {
                        Text("Set Date", color = ClearSpendColors.SoftIndigo, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (dueDateMillis != null && existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Create repayment reminder", style = MaterialTheme.typography.bodyMedium, color = ClearSpendColors.NavyInk)
                    Switch(
                        checked = createReminder,
                        onCheckedChange = { createReminder = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ClearSpendColors.SoftIndigo)
                    )
                }
            }

            ClearSpendTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (Optional)",
                singleLine = false,
                maxLines = 2
            )
        }
    }

    if (showDueDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(dueDateMillis ?: System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { utcPicked ->
                        dueDateMillis = DateUtils.utcPickerMillisToLocalDate(utcPicked, dueDateMillis ?: System.currentTimeMillis())
                    }
                    showDueDatePicker = false
                }) { Text("Set", color = ClearSpendColors.SoftIndigo) }
            },
            dismissButton = { TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
fun SettlementSheet(
    friends: List<FriendEntity>,
    friendBalances: Map<Long, FriendBalanceSummary>,
    initialFriendId: Long?,
    paymentMethods: List<String>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onRecord: (SettlementEntity) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val currencySymbol = MoneyUtils.currencySpec(currencyCode).symbol
    var selectedFriendId by rememberSaveable(initialFriendId) {
        mutableStateOf(initialFriendId ?: friends.firstOrNull()?.id)
    }
    val selectedFriend = friends.firstOrNull { it.id == selectedFriendId } ?: friends.firstOrNull()
    val currentSummary = selectedFriend?.let { friendBalances[it.id] }

    var direction by remember(selectedFriend?.id) {
        mutableStateOf(
            if ((currentSummary?.netBalancePaise ?: 0L) < 0L) {
                SettlementDirection.I_PAID_FRIEND
            } else {
                SettlementDirection.FRIEND_PAID_ME
            }
        )
    }
    var amountText by remember(selectedFriend?.id) {
        val pending = when {
            (currentSummary?.pendingReceivablePaise ?: 0L) > 0L -> currentSummary!!.pendingReceivablePaise
            (currentSummary?.pendingPayablePaise ?: 0L) > 0L -> currentSummary!!.pendingPayablePaise
            else -> 0L
        }
        mutableStateOf(if (pending > 0L) MoneyUtils.paiseToEditableString(pending) else "")
    }
    var paymentMethod by rememberSaveable { mutableStateOf("UPI") }
    var upiRef by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ClearSpendModalSheet(
        title = "Record Settlement",
        subtitle = "Partial or full repayment • preserves ledger history",
        headerIcon = Icons.Rounded.Handshake,
        onDismiss = onDismiss,
        primaryActionLabel = "Confirm Settlement",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionEnabled = friends.isNotEmpty(),
        primaryActionTestTag = "save_settlement_button",
        errorMessage = errorText,
        onPrimaryAction = {
            val friend = selectedFriend
            val paise = MoneyUtils.parseRupeesToPaise(amountText)
            if (friend == null) {
                errorText = "Select a friend."
                return@ClearSpendModalSheet
            }
            if (paise == null || paise <= 0L) {
                errorText = "Enter a valid settlement amount."
                return@ClearSpendModalSheet
            }
            onRecord(
                SettlementEntity(
                    friendId = friend.id,
                    amountPaise = paise,
                    direction = direction,
                    dateMillis = System.currentTimeMillis(),
                    paymentMethod = paymentMethod,
                    upiRefId = upiRef.trim(),
                    notes = notes.trim()
                )
            )
            onDismiss()
        }
    ) {
        if (friends.isEmpty()) {
            Text("Add a friend first to record settlements.", color = ClearSpendColors.NeutralGrey)
        } else {
            selectedFriend?.let { friend ->
                AnimatedDropdownMenu(
                    label = "Friend",
                    selectedItem = friend,
                    items = friends,
                    itemLabel = { it.name },
                    onItemSelected = { selectedFriendId = it.id },
                    leadingIcon = Icons.Rounded.Handshake
                )
            }

            if (currentSummary != null) {
                val pendingAmt = if (currentSummary.pendingReceivablePaise > 0) {
                    currentSummary.pendingReceivablePaise
                } else {
                    currentSummary.pendingPayablePaise
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (currentSummary.netBalancePaise >= 0) ClearSpendColors.LavenderSoft else ClearSpendColors.RoseTint,
                    border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(currentSummary.label.displayText, style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
                            Text(
                                MoneyUtils.formatPaise(pendingAmt, currencyCode),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (currentSummary.netBalancePaise >= 0) ClearSpendColors.DeepIndigo else ClearSpendColors.DeepRose
                            )
                        }
                        if (pendingAmt > 0L) {
                            TextButton(onClick = { amountText = MoneyUtils.paiseToEditableString(pendingAmt); errorText = null }) {
                                Text("Full Amount", color = ClearSpendColors.SoftIndigo)
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = direction == SettlementDirection.FRIEND_PAID_ME,
                    onClick = { direction = SettlementDirection.FRIEND_PAID_ME },
                    label = { Text("Friend Returned Me") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClearSpendColors.Lavender,
                        selectedLabelColor = ClearSpendColors.DeepIndigo,
                        containerColor = ClearSpendColors.PureWhite
                    )
                )
                FilterChip(
                    selected = direction == SettlementDirection.I_PAID_FRIEND,
                    onClick = { direction = SettlementDirection.I_PAID_FRIEND },
                    label = { Text("I Paid Friend") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClearSpendColors.RoseTint,
                        selectedLabelColor = ClearSpendColors.DeepRose,
                        containerColor = ClearSpendColors.PureWhite
                    )
                )
            }

            ClearSpendTextField(
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                label = "Settlement Amount ($currencyCode)",
                placeholder = "Enter full or partial amount",
                prefixText = "$currencySymbol ",
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = errorText != null,
                testTag = "settlement_amount_input"
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods) { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }

            ClearSpendTextField(
                value = upiRef,
                onValueChange = { upiRef = it },
                label = "UPI Reference ID (Optional)",
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )

            ClearSpendTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (Optional)",
                placeholder = "Partial return, Full clearance...",
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
        }
    }
}

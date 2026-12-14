package com.vasant.clearspend.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.data.repository.DatabaseSnapshot
import com.vasant.clearspend.util.AccountingEngine
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.MoneyUtils
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Handles JSON Backup/Restore (with schema validation + legacy VasFlow backup compatibility + Group support),
 * CSV Export, Multi-page PDF Expense Report, PDF Friend Ledger Statement, and Android Share Intents.
 */
object BackupExportManager {

    private const val BACKUP_SCHEMA_VERSION = 2

    fun serializeBackupJson(snapshot: DatabaseSnapshot): String {
        val root = JSONObject()
        root.put("app", "ClearSpend")
        root.put("creator", "Vasant Savaliya")
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("expenses", JSONArray().apply {
            snapshot.expenses.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("amountPaise", e.amountPaise)
                    put("categoryId", e.categoryId)
                    put("categoryName", e.categoryName)
                    put("dateMillis", e.dateMillis)
                    put("paymentMethod", e.paymentMethod)
                    put("upiRefId", e.upiRefId)
                    put("description", e.description)
                    put("notes", e.notes)
                    put("tags", e.tags)
                    put("paidBy", e.paidBy)
                    put("isRecurringGenerated", e.isRecurringGenerated)
                    put("createdAt", e.createdAt)
                })
            }
        })

        root.put("incomes", JSONArray().apply {
            snapshot.incomes.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("title", i.title)
                    put("amountPaise", i.amountPaise)
                    put("category", i.category)
                    put("source", i.source)
                    put("dateMillis", i.dateMillis)
                    put("paymentMethod", i.paymentMethod)
                    put("upiRefId", i.upiRefId)
                    put("notes", i.notes)
                })
            }
        })

        root.put("friends", JSONArray().apply {
            snapshot.friends.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("phone", f.phone)
                    put("description", f.description)
                    put("createdAt", f.createdAt)
                })
            }
        })

        root.put("ledgerEntries", JSONArray().apply {
            snapshot.ledgerEntries.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("friendId", l.friendId)
                    put("amountPaise", l.amountPaise)
                    put("entryType", l.entryType)
                    put("dateMillis", l.dateMillis)
                    put("dueDateMillis", l.dueDateMillis ?: JSONObject.NULL)
                    put("description", l.description)
                    put("category", l.category)
                    put("paymentMethod", l.paymentMethod)
                    put("upiRefId", l.upiRefId)
                    put("notes", l.notes)
                    put("status", l.status)
                })
            }
        })

        root.put("settlements", JSONArray().apply {
            snapshot.settlements.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("friendId", s.friendId)
                    put("amountPaise", s.amountPaise)
                    put("direction", s.direction)
                    put("dateMillis", s.dateMillis)
                    put("paymentMethod", s.paymentMethod)
                    put("upiRefId", s.upiRefId)
                    put("notes", s.notes)
                })
            }
        })

        root.put("groups", JSONArray().apply {
            snapshot.groups.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("description", g.description)
                    put("iconKey", g.iconKey)
                    put("createdAt", g.createdAt)
                })
            }
        })

        root.put("groupMembers", JSONArray().apply {
            snapshot.groupMembers.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("groupId", m.groupId)
                    put("friendId", m.friendId ?: JSONObject.NULL)
                    put("memberName", m.memberName)
                    put("isCurrentUser", m.isCurrentUser)
                })
            }
        })

        root.put("groupExpenses", JSONArray().apply {
            snapshot.groupExpenses.forEach { ge ->
                put(JSONObject().apply {
                    put("id", ge.id)
                    put("groupId", ge.groupId)
                    put("title", ge.title)
                    put("totalAmountPaise", ge.totalAmountPaise)
                    put("paidByMemberId", ge.paidByMemberId)
                    put("splitType", ge.splitType)
                    put("splitsJson", ge.splitsJson)
                    put("dateMillis", ge.dateMillis)
                    put("notes", ge.notes)
                    put("isSettled", ge.isSettled)
                })
            }
        })

        root.put("budgets", JSONArray().apply {
            snapshot.budgets.forEach { b ->
                put(JSONObject().apply {
                    put("name", b.name)
                    put("categoryName", b.categoryName ?: JSONObject.NULL)
                    put("limitPaise", b.limitPaise)
                    put("periodType", b.periodType)
                    put("alertThresholds", b.alertThresholds)
                    put("isActive", b.isActive)
                })
            }
        })

        root.put("categories", JSONArray().apply {
            snapshot.categories.filter { it.isCustom }.forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name)
                    put("iconKey", c.iconKey)
                    put("colorHex", c.colorHex)
                    put("type", c.type)
                })
            }
        })

        root.put("savingsGoals", JSONArray().apply {
            snapshot.savingsGoals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmountPaise", g.targetAmountPaise)
                    put("currentSavedPaise", g.currentSavedPaise)
                    put("targetDateMillis", g.targetDateMillis ?: JSONObject.NULL)
                    put("notes", g.notes)
                })
            }
        })

        root.put("goalContributions", JSONArray().apply {
            snapshot.goalContributions.forEach { c ->
                put(JSONObject().apply {
                    put("goalId", c.goalId)
                    put("amountPaise", c.amountPaise)
                    put("type", c.type)
                    put("dateMillis", c.dateMillis)
                    put("notes", c.notes)
                })
            }
        })

        root.put("recurring", JSONArray().apply {
            snapshot.recurring.forEach { r ->
                put(JSONObject().apply {
                    put("title", r.title)
                    put("amountPaise", r.amountPaise)
                    put("categoryName", r.categoryName)
                    put("paymentMethod", r.paymentMethod)
                    put("frequency", r.frequency)
                    put("nextDueDateMillis", r.nextDueDateMillis)
                    put("lastProcessedKey", r.lastProcessedKey)
                    put("isActive", r.isActive)
                    put("notes", r.notes)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            snapshot.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("title", r.title)
                    put("message", r.message)
                    put("type", r.type)
                    put("dueDateMillis", r.dueDateMillis)
                    put("friendId", r.friendId ?: JSONObject.NULL)
                    put("amountPaise", r.amountPaise ?: JSONObject.NULL)
                    put("isCompleted", r.isCompleted)
                    put("isEnabled", r.isEnabled)
                })
            }
        })

        return root.toString(2)
    }

    fun parseAndValidateBackupJson(json: String): DatabaseSnapshot {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid JSON backup format: ${e.message}")
        }

        val appHeader = root.optString("app")
        if (appHeader != "ClearSpend" && appHeader != "VasFlow") {
            throw IllegalArgumentException("This file is not a valid ClearSpend backup.")
        }
        val version = root.optInt("schemaVersion", -1)
        if (version < 1 || version > BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported ClearSpend backup version: $version")
        }

        val expenses = mutableListOf<ExpenseEntity>()
        val expArr = root.optJSONArray("expenses") ?: JSONArray()
        for (i in 0 until expArr.length()) {
            val o = expArr.getJSONObject(i)
            expenses.add(
                ExpenseEntity(
                    id = o.optLong("id", 0),
                    title = o.getString("title"),
                    amountPaise = o.getLong("amountPaise"),
                    categoryId = o.optLong("categoryId", 0),
                    categoryName = o.optString("categoryName", "Other"),
                    dateMillis = o.getLong("dateMillis"),
                    paymentMethod = o.optString("paymentMethod", "UPI"),
                    upiRefId = o.optString("upiRefId", ""),
                    description = o.optString("description", ""),
                    notes = o.optString("notes", ""),
                    tags = o.optString("tags", ""),
                    paidBy = o.optString("paidBy", "Me"),
                    isRecurringGenerated = o.optBoolean("isRecurringGenerated", false)
                )
            )
        }

        val incomes = mutableListOf<IncomeEntity>()
        val incArr = root.optJSONArray("incomes") ?: JSONArray()
        for (i in 0 until incArr.length()) {
            val o = incArr.getJSONObject(i)
            incomes.add(
                IncomeEntity(
                    id = o.optLong("id", 0),
                    title = o.getString("title"),
                    amountPaise = o.getLong("amountPaise"),
                    category = o.optString("category", "Other Income"),
                    source = o.optString("source", ""),
                    dateMillis = o.getLong("dateMillis"),
                    paymentMethod = o.optString("paymentMethod", "Bank Transfer"),
                    upiRefId = o.optString("upiRefId", ""),
                    notes = o.optString("notes", "")
                )
            )
        }

        val friends = mutableListOf<FriendEntity>()
        val frArr = root.optJSONArray("friends") ?: JSONArray()
        for (i in 0 until frArr.length()) {
            val o = frArr.getJSONObject(i)
            friends.add(
                FriendEntity(
                    id = o.optLong("id", 0),
                    name = o.getString("name"),
                    phone = o.optString("phone", ""),
                    description = o.optString("description", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val ledgerEntries = mutableListOf<FriendLedgerEntryEntity>()
        val leArr = root.optJSONArray("ledgerEntries") ?: JSONArray()
        for (i in 0 until leArr.length()) {
            val o = leArr.getJSONObject(i)
            ledgerEntries.add(
                FriendLedgerEntryEntity(
                    id = o.optLong("id", 0),
                    friendId = o.getLong("friendId"),
                    amountPaise = o.getLong("amountPaise"),
                    entryType = o.getString("entryType"),
                    dateMillis = o.getLong("dateMillis"),
                    dueDateMillis = if (o.isNull("dueDateMillis")) null else o.optLong("dueDateMillis"),
                    description = o.optString("description", ""),
                    category = o.optString("category", "Personal"),
                    paymentMethod = o.optString("paymentMethod", "UPI"),
                    upiRefId = o.optString("upiRefId", ""),
                    notes = o.optString("notes", ""),
                    status = o.optString("status", LedgerStatus.PENDING)
                )
            )
        }

        val settlements = mutableListOf<SettlementEntity>()
        val stArr = root.optJSONArray("settlements") ?: JSONArray()
        for (i in 0 until stArr.length()) {
            val o = stArr.getJSONObject(i)
            settlements.add(
                SettlementEntity(
                    id = o.optLong("id", 0),
                    friendId = o.getLong("friendId"),
                    amountPaise = o.getLong("amountPaise"),
                    direction = o.getString("direction"),
                    dateMillis = o.getLong("dateMillis"),
                    paymentMethod = o.optString("paymentMethod", "UPI"),
                    upiRefId = o.optString("upiRefId", ""),
                    notes = o.optString("notes", "")
                )
            )
        }

        val groups = mutableListOf<GroupEntity>()
        val grArr = root.optJSONArray("groups") ?: JSONArray()
        for (i in 0 until grArr.length()) {
            val o = grArr.getJSONObject(i)
            groups.add(
                GroupEntity(
                    id = o.optLong("id", 0),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    iconKey = o.optString("iconKey", "groups"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val groupMembers = mutableListOf<GroupMemberEntity>()
        val gmArr = root.optJSONArray("groupMembers") ?: JSONArray()
        for (i in 0 until gmArr.length()) {
            val o = gmArr.getJSONObject(i)
            groupMembers.add(
                GroupMemberEntity(
                    id = o.optLong("id", 0),
                    groupId = o.getLong("groupId"),
                    friendId = if (o.isNull("friendId")) null else o.optLong("friendId"),
                    memberName = o.getString("memberName"),
                    isCurrentUser = o.optBoolean("isCurrentUser", false)
                )
            )
        }

        val groupExpenses = mutableListOf<GroupExpenseEntity>()
        val geArr = root.optJSONArray("groupExpenses") ?: JSONArray()
        for (i in 0 until geArr.length()) {
            val o = geArr.getJSONObject(i)
            groupExpenses.add(
                GroupExpenseEntity(
                    id = o.optLong("id", 0),
                    groupId = o.getLong("groupId"),
                    title = o.getString("title"),
                    totalAmountPaise = o.getLong("totalAmountPaise"),
                    paidByMemberId = o.getLong("paidByMemberId"),
                    splitType = o.optString("splitType", SplitType.EQUAL),
                    splitsJson = o.optString("splitsJson", "{}"),
                    dateMillis = o.getLong("dateMillis"),
                    notes = o.optString("notes", ""),
                    isSettled = o.optBoolean("isSettled", false)
                )
            )
        }

        val budgets = mutableListOf<BudgetEntity>()
        val bgArr = root.optJSONArray("budgets") ?: JSONArray()
        for (i in 0 until bgArr.length()) {
            val o = bgArr.getJSONObject(i)
            budgets.add(
                BudgetEntity(
                    name = o.getString("name"),
                    categoryName = if (o.isNull("categoryName")) null else o.optString("categoryName"),
                    limitPaise = o.getLong("limitPaise"),
                    periodType = o.optString("periodType", BudgetPeriod.MONTHLY),
                    alertThresholds = o.optString("alertThresholds", "50,75,90,100"),
                    isActive = o.optBoolean("isActive", true)
                )
            )
        }

        val categories = mutableListOf<CategoryEntity>()
        val catArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val o = catArr.getJSONObject(i)
            categories.add(
                CategoryEntity(
                    name = o.getString("name"),
                    iconKey = o.optString("iconKey", "category"),
                    colorHex = o.optString("colorHex", "#6658B5"),
                    type = o.optString("type", "EXPENSE"),
                    isCustom = true
                )
            )
        }

        val goals = mutableListOf<SavingsGoalEntity>()
        val gArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until gArr.length()) {
            val o = gArr.getJSONObject(i)
            goals.add(
                SavingsGoalEntity(
                    id = o.optLong("id", 0),
                    name = o.getString("name"),
                    targetAmountPaise = o.getLong("targetAmountPaise"),
                    currentSavedPaise = o.optLong("currentSavedPaise", 0),
                    targetDateMillis = if (o.isNull("targetDateMillis")) null else o.optLong("targetDateMillis"),
                    notes = o.optString("notes", "")
                )
            )
        }

        val contributions = mutableListOf<GoalContributionEntity>()
        val cArr = root.optJSONArray("goalContributions") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            contributions.add(
                GoalContributionEntity(
                    goalId = o.getLong("goalId"),
                    amountPaise = o.getLong("amountPaise"),
                    type = o.optString("type", GoalContributionType.DEPOSIT),
                    dateMillis = o.getLong("dateMillis"),
                    notes = o.optString("notes", "")
                )
            )
        }

        val recurring = mutableListOf<RecurringTransactionEntity>()
        val rArr = root.optJSONArray("recurring") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val o = rArr.getJSONObject(i)
            recurring.add(
                RecurringTransactionEntity(
                    title = o.getString("title"),
                    amountPaise = o.getLong("amountPaise"),
                    categoryName = o.optString("categoryName", "Other"),
                    paymentMethod = o.optString("paymentMethod", "UPI"),
                    frequency = o.optString("frequency", RecurringFrequency.MONTHLY),
                    nextDueDateMillis = o.getLong("nextDueDateMillis"),
                    lastProcessedKey = o.optString("lastProcessedKey", ""),
                    isActive = o.optBoolean("isActive", true),
                    notes = o.optString("notes", "")
                )
            )
        }

        val reminders = mutableListOf<ReminderEntity>()
        val remArr = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until remArr.length()) {
            val o = remArr.getJSONObject(i)
            reminders.add(
                ReminderEntity(
                    title = o.getString("title"),
                    message = o.optString("message", ""),
                    type = o.optString("type", ReminderType.CUSTOM),
                    dueDateMillis = o.getLong("dueDateMillis"),
                    friendId = if (o.isNull("friendId")) null else o.optLong("friendId"),
                    amountPaise = if (o.isNull("amountPaise")) null else o.optLong("amountPaise"),
                    isCompleted = o.optBoolean("isCompleted", false),
                    isEnabled = o.optBoolean("isEnabled", true)
                )
            )
        }

        return DatabaseSnapshot(
            expenses = expenses,
            incomes = incomes,
            friends = friends,
            ledgerEntries = ledgerEntries,
            settlements = settlements,
            groups = groups,
            groupMembers = groupMembers,
            groupExpenses = groupExpenses,
            budgets = budgets,
            categories = categories,
            savingsGoals = goals,
            goalContributions = contributions,
            recurring = recurring,
            reminders = reminders
        )
    }

    fun generateExpensesCsv(expenses: List<ExpenseEntity>, currencyCode: String = "INR"): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Time,Title,Category,Amount ($currencyCode),Payment Method,UPI Ref,Paid By,Tags,Description,Notes")
        for (e in expenses) {
            val date = DateUtils.formatDate(e.dateMillis, "yyyy-MM-dd")
            val time = DateUtils.formatTime(e.dateMillis)
            val amount = MoneyUtils.paiseToEditableString(e.amountPaise)
            sb.appendLine(
                listOf(date, time, e.title, e.categoryName, amount, e.paymentMethod, e.upiRefId, e.paidBy, e.tags, e.description, e.notes)
                    .joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    fun generateExpenseReportPdf(
        context: Context,
        title: String,
        expenses: List<ExpenseEntity>,
        incomes: List<IncomeEntity>,
        currencyCode: String = "INR"
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "ClearSpend_Expense_Report_${System.currentTimeMillis()}.pdf")

        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val indigoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6658B5") }
        val navyTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29364D")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A8A95")
            textSize = 10f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29364D")
            textSize = 10.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29364D")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E7E3DC")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 8f, indigoPaint)
        var y = 46f
        canvas.drawText("ClearSpend — $title", 36f, y, navyTitlePaint)
        y += 18f
        canvas.drawText("Made by Vasant  |  Generated ${DateUtils.formatDateTime(System.currentTimeMillis())}", 36f, y, subtitlePaint)
        y += 22f

        val totalSpent = expenses.sumOf { it.amountPaise }
        val totalIncome = incomes.sumOf { it.amountPaise }
        canvas.drawText("Total Expenses: ${MoneyUtils.formatPaise(totalSpent, currencyCode)}    |    Total Income: ${MoneyUtils.formatPaise(totalIncome, currencyCode)}    |    Count: ${expenses.size}", 36f, y, boldBodyPaint)
        y += 14f
        canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
        y += 20f

        canvas.drawText("Date", 36f, y, boldBodyPaint)
        canvas.drawText("Title", 115f, y, boldBodyPaint)
        canvas.drawText("Category", 295f, y, boldBodyPaint)
        canvas.drawText("Method", 405f, y, boldBodyPaint)
        canvas.drawText("Amount", 485f, y, boldBodyPaint)
        y += 10f
        canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
        y += 16f

        for (exp in expenses) {
            if (y > pageHeight - 60) {
                canvas.drawText("ClearSpend • Made by Vasant • Page $pageNum", 36f, pageHeight - 24f, subtitlePaint)
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(DateUtils.formatShortDate(exp.dateMillis), 36f, y, bodyPaint)
            canvas.drawText(exp.title.take(28), 115f, y, bodyPaint)
            canvas.drawText(exp.categoryName.take(16), 295f, y, bodyPaint)
            canvas.drawText(exp.paymentMethod.take(12), 405f, y, bodyPaint)
            canvas.drawText(MoneyUtils.formatPaise(exp.amountPaise, currencyCode), 485f, y, boldBodyPaint)
            y += 18f
        }

        canvas.drawText("ClearSpend • Made by Vasant • Page $pageNum", 36f, pageHeight - 24f, subtitlePaint)
        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun generateFriendLedgerPdf(
        context: Context,
        friend: FriendEntity,
        entries: List<FriendLedgerEntryEntity>,
        settlements: List<SettlementEntity>,
        currencyCode: String = "INR"
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = friend.name.replace(Regex("[^A-Za-z0-9]"), "_").take(24)
        val file = File(exportDir, "ClearSpend_Ledger_${safeName}_${System.currentTimeMillis()}.pdf")

        val summary = AccountingEngine.calculateFriendBalance(friend.id, entries, settlements)
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val indigoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6658B5") }
        val navyTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29364D")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A8A95")
            textSize = 10f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29364D")
            textSize = 10.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29364D")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E7E3DC")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 8f, indigoPaint)
        var y = 46f
        canvas.drawText("ClearSpend Friend Statement — ${friend.name}", 36f, y, navyTitlePaint)
        y += 18f
        canvas.drawText("Generated ${DateUtils.formatDateTime(System.currentTimeMillis())}  |  Status: ${summary.label.displayText}", 36f, y, subtitlePaint)
        y += 24f

        canvas.drawText("Net Balance: ${MoneyUtils.formatPaise(summary.netBalancePaise, currencyCode)} (${summary.label.displayText})", 36f, y, boldPaint)
        y += 18f
        canvas.drawText("Receivable: ${MoneyUtils.formatPaise(summary.pendingReceivablePaise, currencyCode)}   |   Payable: ${MoneyUtils.formatPaise(summary.pendingPayablePaise, currencyCode)}   |   Settled: ${MoneyUtils.formatPaise(summary.settledAmountPaise, currencyCode)}", 36f, y, bodyPaint)
        y += 16f
        canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
        y += 20f

        canvas.drawText("Date", 36f, y, boldPaint)
        canvas.drawText("Type", 115f, y, boldPaint)
        canvas.drawText("Description", 245f, y, boldPaint)
        canvas.drawText("Method", 415f, y, boldPaint)
        canvas.drawText("Amount", 485f, y, boldPaint)
        y += 10f
        canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
        y += 16f

        data class Row(val date: Long, val type: String, val desc: String, val method: String, val amount: Long)
        val rows = buildList {
            entries.forEach { e ->
                val typeLabel = when (e.entryType) {
                    LedgerEntryType.GIVE_MONEY -> "I Gave"
                    LedgerEntryType.RECEIVE_MONEY -> "They Gave"
                    LedgerEntryType.EXPENSE_FOR_FRIEND -> "Spent on Them"
                    LedgerEntryType.EXPENSE_PAID_BY_FRIEND -> "They Paid"
                    else -> "Ledger"
                }
                add(Row(e.dateMillis, typeLabel, e.description, e.paymentMethod, e.amountPaise))
            }
            settlements.forEach { s ->
                val typeLabel = if (s.direction == SettlementDirection.FRIEND_PAID_ME) "Settlement (In)" else "Settlement (Out)"
                add(Row(s.dateMillis, typeLabel, s.notes.ifBlank { "Recorded Settlement" }, s.paymentMethod, s.amountPaise))
            }
        }.sortedByDescending { it.date }

        for (row in rows) {
            if (y > pageHeight - 60) {
                canvas.drawText("ClearSpend • Made by Vasant • Page $pageNum", 36f, pageHeight - 24f, subtitlePaint)
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(DateUtils.formatShortDate(row.date), 36f, y, bodyPaint)
            canvas.drawText(row.type.take(18), 115f, y, bodyPaint)
            canvas.drawText(row.desc.take(26), 245f, y, bodyPaint)
            canvas.drawText(row.method.take(10), 415f, y, bodyPaint)
            canvas.drawText(MoneyUtils.formatPaise(row.amount, currencyCode), 485f, y, boldPaint)
            y += 18f
        }

        canvas.drawText("ClearSpend • Made by Vasant • Page $pageNum", 36f, pageHeight - 24f, subtitlePaint)
        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun sharePlainText(context: Context, text: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

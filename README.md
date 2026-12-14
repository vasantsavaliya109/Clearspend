<div align="center">

# 💸 ClearSpend — Personal Finance & Friends Ledger
### *Your Money. Your Friends. Your Clarity.*

[![Kotlin](https://shields.io)](https://kotlinlang.org)
[![Jetpack Compose](https://shields.io)](https://android.com)
[![Android](https://shields.io)](https://android.com)
[![Offline First](https://shields.io)](#)

**A modern, offline-first Android Expense Tracker, Budget Planner, and Friends Split/Ledger App built with Kotlin & Jetpack Compose.**

[📥 Download APK](https://github.com/vasantsavaliya109/Clearspend/releases/tag/Publish) • [🐛 Report Bug](https://github.com) • [✨ Request Feature](https://github.com)

</div>

---

## 📱 App Screenshots

> **નોંધ:** નીચે `screen1.png`, `screen2.png` ની જગ્યાએ તમારા `Screenshot` ફોલ્ડરમાં રહેલી ઈમેજના સાચા નામ લખી દેવા.

| Home Dashboard | Daily Expenses | Friends Ledger | Insights & Analytics |
| :---: | :---: | :---: | :---: |
| <img src="Screenshot/Screen1.jpg" width="200" alt="ClearSpend Home Dashboard"/> | <img src="Screenshot/Screen2.jpg" width="200" alt="Daily Expense Tracker"/> | <img src="Screenshot/Screen3.jpg" width="200" alt="Friends Borrowing Lending Ledger"/> | <img src="Screenshot/Screen4.jpg" width="200" alt="Expense Analytics & Charts" /> | <img src="Screenshot/Screen5.jpg" width="200" alt="about"/> |

---

## 📖 About ClearSpend

**ClearSpend** (`com.vasant.clearspend`) is a native, offline-first Android personal finance application designed for students, professionals, and everyday money management. Unlike cluttered finance apps, ClearSpend unifies **daily expense tracking, income management, friend-wise borrowing/lending ledger, group bill splitting, budgets, and savings goals** with **exact integer-paise arithmetic** (zero floating-point errors).

- **Developer:** Vasant Savaliya (*Made by Vasant*)
- **Package ID:** `com.vasant.clearspend`
- **Current Version:** `1.1.0`
- **Repository:** [github.com/vasantsavaliya109/Clearspend](https://github.com/vasantsavaliya109/Clearspend)

---

## ✨ Key Modules & Features

1. **📊 Smart Home Dashboard:**
   - Live **Available Balance**, Total Income, Total Spent, and Cash in Hand.
   - Today / Week / Month / Custom Range totals with a **7-day Canvas bar chart**.
   - Quick preview of Friends Receivable/Payable, Budget progress, Upcoming Reminders, and Recent Activity.
2. **💸 Daily Expense & Income Tracker:**
   - Full CRUD with 15+ default categories + custom categories & 8 income categories.
   - Zero-permission receipt photo attachments via Android Photo Picker (`PickVisualMedia`).
   - Swipe-to-delete (with Undo), swipe-to-duplicate, and idempotent recurring expense schedules.
3. **🤝 Friends Ledger (Udhar / Khata & Settlements):**
   - Dedicated friend profiles tracking separate **Receivable & Payable** balances.
   - Supports *Give Money, Receive Money, Expense for Friend, Expense Paid by Friend,* and *Partial/Full Settlements* while preserving original transaction audit trails.
   - Generate individual **PDF Ledger Statements** per friend.
4. **👥 Optional Groups & Split Expenses:**
   - Split bills equally, by custom exact amounts, or by percentage with **greedy minimum-transfer debt simplification**.
5. **📈 Visual Insights & Interactive Calendar:**
   - Custom Canvas charts (Daily, Weekly, Monthly, Yearly), Category Donut Chart, Income vs. Expense comparison, and an interactive monthly Calendar view.
6. **🎯 Budgets, Savings Goals & Global Search:**
   - Configurable `50% / 75% / 90% / 100%` budget alert thresholds and dedicated Savings Goal deposits/withdrawals.
   - Multi-facet search across Date Range, Category, Friend, Amount Range, Payment Method, Type, and Settlement Status.
7. **🔒 Bank-Grade Local Security & Backups:**
   - **PBKDF2-HMAC-SHA256** + **Android Keystore AES-GCM** PIN lock and `BiometricPrompt` (Fingerprint/Face unlock).
   - Schema-validated JSON backup/restore via Storage Access Framework, CSV export, and multi-page PDF reports.

---

## 🏗️ Core Architecture & Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3 (*Warm Ivory + Soft Indigo + Navy Ink* editorial light palette).
- **Architecture:** MVVM + Clean Repository Pattern (`StateFlow` & reactive Room `Flow`).
- **Database:** Room Database (`ClearSpendDatabase` — 15 relational tables, foreign keys, indexes, atomic `@Transaction` updates, explicit `MIGRATION_1_2`).
- **Monetary Precision:** All currency values stored and computed as exact `Long` integer paise (`1 INR = 100 paise`) to prevent floating-point drift.
- **Keyboard-Safe UX:** Centralized `ClearSpendModalSheet` + `ClearSpendTextField` (`BringIntoViewRequester`, `WindowInsets.ime` recovery, sticky bottom CTA footer).
- **Background Tasks:** Android `WorkManager` (`RecurringAndReminderWorker`) for recurring transactions and reminders.
- **Custom Animations:** Reusable `AnimatedContextMenu`, `MorphingFloatingActionMenu`, and `PremiumPopupMenu` with haptic feedback and reduced-motion support.

---

## 🛠️ Setup & Build Instructions

### Prerequisites
- Android Studio Ladybug+ / Gradle 8.x+
- JDK 11+
- Android SDK 36 (Minimum supported runtime: Android 7.0+ / Optimized for Android 8.0+)

### 1. Clone the Repository
```bash
git clone https://github.com
cd Clearspend
```

### 2. Build Debug APK
```bash
./gradlew assembleDebug
```
*Output APK path:* `app/build/outputs/apk/debug/app-debug.apk`

### 3. Run Unit Tests
```bash
# Pure JVM unit tests (offline-safe)
./gradlew :app:testDebugUnitTest --tests com.vasant.clearspend.AccountingEngineTest

# Full unit & Robolectric UI test suite
./gradlew :app:testDebugUnitTest
```

### 4. Build Release APK / AAB
```bash
./gradlew assembleRelease
./gradlew bundleRelease
```

---

## 🔍 Keywords & Tags
`android-expense-tracker` `personal-finance-app` `jetpack-compose` `kotlin-android` `room-database` `offline-first` `budget-manager` `split-expenses` `friends-ledger` `khata-book` `money-manager-android` `mvvm-clean-architecture` `material-design-3`

---

<div align="center">
  <b>ClearSpend — Made with ❤️ by Vasant Savaliya</b>
</div>

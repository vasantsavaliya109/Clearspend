# ClearSpend — Personal Finance & Friends Ledger

**Tagline:** *Your Money. Your Friends. Your Clarity.*  
**Developer:** Vasant Savaliya (*Made by Vasant*)  
**Package ID:** `com.vasant.clearspend`  
**Version:** `1.1.0`  
**Repository:** https://github.com/vasantsavaliya109/Clearspend

ClearSpend is a native, offline-first Android application built with Kotlin, Jetpack Compose, Material Design 3, and Room Database. Designed for students and everyday personal money management, ClearSpend unifies daily expense tracking, income management, a dedicated friend-wise borrowing/lending ledger, optional group bill splitting, budgeting, analytics, savings goals, and local backups with exact integer-paise arithmetic.

---

## Core Architecture & Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3 (strict light Warm Ivory + Soft Indigo + Navy Ink editorial palette)
- **Keyboard-Safe Modal Sheets:** Centralized `ClearSpendModalSheet` + `ClearSpendTextField` (`BringIntoViewRequester`, `WindowInsets.ime` recovery, single `.navigationBarsPadding().imePadding()`, sticky bottom CTA footer, and `rememberSaveable` form preservation)
- **Architecture:** MVVM + Clean Repository Pattern (`StateFlow` & reactive Room `Flow`)
- **Database:** Room Database (`ClearSpendDatabase`, 15 relational tables, foreign keys, indexes, atomic `@Transaction` updates, explicit `MIGRATION_1_2`)
- **Monetary Precision:** All amounts stored and calculated as exact `Long` integer paise (`1 INR = 100 paise`) — zero floating-point drift
- **Preferences & Security:** Jetpack DataStore Preferences, PBKDF2-HMAC-SHA256 + Android Keystore AES-GCM PIN protection, `BackHandler` lock guard, and `BiometricPrompt`
- **Background Work:** Android WorkManager (`RecurringAndReminderWorker`) for idempotent recurring expenses and local reminders
- **Exports:** Storage Access Framework JSON backup/restore (includes groups, supports legacy backup migration, schema-validated & duplicate-safe), CSV export, multi-page `PdfDocument` expense & friend ledger statements, and `FileProvider` sharing

---

## Key Modules

1. **Home Dashboard:** Live Available Balance, Total Income, Total Spent, Cash in Hand, Today/Week/Month/Range totals, Friends Receivable/Payable preview, Budget progress, 7-day Canvas bar chart, Category breakdown, Upcoming Reminders, and Recent Activity.
2. **Daily Expenses:** Full CRUD, 15 default daily categories + custom categories, receipt photo attachment via zero-permission Android Photo Picker (`PickVisualMedia`), swipe-to-delete with Undo, swipe-to-duplicate, and idempotent recurring schedules.
3. **Friends Ledger:** Dedicated friend profiles with separate Receivable & Payable balances, Give Money / Receive Money / Expense for Friend / Expense Paid by Friend / Partial & Full Settlements (preserving original transactions), transaction audit trail, and individual PDF statements.
4. **Optional Groups & Split Expenses:** Equal, custom exact amount, and percentage splits with greedy minimum-transfer debt simplification.
5. **Insights & Calendar:** Real-data Daily/Weekly/Monthly/Yearly Canvas charts, category donut chart, Income vs Expense comparison, and interactive monthly Calendar view.
6. **Budgets, Income, Savings Goals, Global Search & Reminders:** Configurable 50/75/90/100% budget thresholds, 8 income categories, savings goal deposits/withdrawals, and multi-facet search (Date Range, Category, Friend, Amount Range, Payment Method, Type, and Settlement Status).
7. **Animated Menu System:** Custom reusable `AnimatedContextMenu`, `PremiumPopupMenu`, `MorphingFloatingActionMenu`, `AnimatedDropdownMenu`, and `MorphingContextMenu` with haptic feedback and reduced-motion support.

---

## Setup & Build Instructions

### Prerequisites
- Android Studio Ladybug+ / Gradle 8.x+
- JDK 11+
- Android SDK 36 (minimum supported runtime: Android 7.0+ / optimized for Android 8.0+)

### Build Debug APK
```bash
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Run Unit Tests
```bash
# Pure JVM unit tests (offline-safe)
./gradlew :app:testDebugUnitTest --tests com.vasant.clearspend.AccountingEngineTest

# Full unit & Robolectric UI test suite (requires internet on first run to fetch Robolectric SDK jar)
./gradlew :app:testDebugUnitTest
```

### Build Release APK / AAB (with signing environment variables configured)
```bash
./gradlew assembleRelease
./gradlew bundleRelease
```

---

*ClearSpend — Made by Vasant*

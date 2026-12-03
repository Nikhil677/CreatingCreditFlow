# CreditFlow

> **Offline-first customer credit (udhaar), partial payment, due-date history, and collection ledger for Indian shopkeepers.**

CreditFlow is a native Android application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager, and Coil. It uses exact integer-paise financial calculations (`Long`), Indian Rupee formatting (`₹1,25,000`), `DD MMM YYYY` date presentation, and a strict no-white warm beige, navy, charcoal, green, red, and orange ledger theme.

## Implemented Capabilities

- **Home Dashboard:** Total Outstanding hero card, Pending & Overdue customer counts, payment-date-based Collection Summary with selectable date ranges and previous-period comparison, prioritized Pending Collections list with one-tap `ACTION_DIAL` calling, and a clean empty state with optional isolated Sample Data.
- **Pending Credits:** Search by name or phone, sort (Highest Outstanding, Oldest Due Date, Newest Credit), status filters (Overdue, Due Soon, Upcoming, Partially Paid), quick Call, Update Payment, and customer actions (View Details, Add New Credit, Edit, Archive).
- **Completed Accounts:** Settled customers with ₹0 outstanding, total credit/received summary, final settlement date, and full access to historical credits, payments, due-date revisions, and bill photos.
- **Credit History:** Append-only chronological record book distinguishing Credit Added, Payment Received, and Due Date Changed events with running post-event balances, search, multi-criteria filtering, and full transaction inspection.
- **New Credit Workflow:** Select an existing customer (with duplicate protection) or add a new customer, enter exact INR amounts with live Indian grouping, choose a due date, attach multiple bill photographs via the zero-permission Android Photo Picker (copied into app-managed storage), and view immediate confirmation.
- **Customer Details:** Financial overview, expandable per-transaction cards, due-date revision history, full-screen bill photo viewer, complete payment timeline, customer editing, and history-preserving archive/restore.
- **Record Payment Workflow:** Explicit transaction selection when multiple unpaid credits exist, live balance breakdown (`Previous Outstanding − Payment Received = Remaining Balance`), partial and full payment handling, optional due-date revision preserving the original due date, and strict validation against zero/negative/overpayment entries.
- **Settings & Local Reminders:** Configurable shop name, INR display, customizable due-soon threshold, WorkManager daily reminders with Android 13+ notification permission handling, isolated Sample Data loader/clearer, archived customer restoration, and app version info.

## Architecture

```text
app/src/main/java/com/example/creditflow/
├── CreditFlowApplication.kt       # App-level dependency wiring
├── MainActivity.kt                # Edge-to-edge host activity
├── data/
│   ├── local/
│   │   ├── entity/                # Room entities (RESTRICT foreign keys)
│   │   ├── dao/                   # Reactive Flow DAOs
│   │   ├── CreditFlowDatabase.kt
│   │   ├── AttachmentStorageManager.kt
│   │   └── UserPreferencesRepository.kt
│   ├── mapper/                    # Entity <-> Domain mappers
│   └── repository/                # Single source of truth repository
├── domain/
│   ├── model/                     # Immutable financial domain models
│   └── FinancialCalculator.kt     # Pure exact-paise calculation & rule engine
├── notifications/                 # WorkManager reminder worker & scheduler
├── ui/
│   ├── theme/                     # Strict no-white M3 ColorScheme, Typography, Shapes
│   ├── components/                # Shared cards, badges, dialogs, date range sheet
│   ├── navigation/                # Type-safe Navigation Compose graph
│   └── screens/                   # dashboard, pending, completed, history, credit, customer, payment, settings
├── util/                          # IndianCurrencyFormatter, DateFormatter, DialerHelper
└── viewmodel/                     # LedgerViewModel, NewCreditViewModel, RecordPaymentViewModel
```

## Build & Test Instructions

- **Prerequisites:** Android Studio (or JDK 21 + Android SDK 36) and Gradle 9.3+.
- **Build Debug APK:**
  ```bash
  gradle :app:assembleDebug
  ```
- **Run Unit & Room/Robolectric Tests:**
  ```bash
  gradle :app:testDebugUnitTest
  ```

## Privacy & Data Safety

- All customer, credit, payment, due-date, and bill photograph records remain stored locally on the device using Room and internal app storage.
- Uses Android Photo Picker (`PickMultipleVisualMedia`) with zero storage permissions and `ACTION_DIAL` with zero call permissions.
- Requests `POST_NOTIFICATIONS` only on Android 13+ when reminders are enabled.
- No customer PII or financial amounts are written to logs or sent to external services.

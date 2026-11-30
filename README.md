# CreditFlow

> **A simple, reliable way for Indian shop owners to manage customer udhaar.**

CreditFlow is an Android application concept for small businesses, shopkeepers, and local retailers who sell products on credit. It replaces notebook-based tracking with a clear digital record of customer balances, credit transactions, partial payments, due dates, and collection history.

The goal is straightforward: help a shop owner know **who owes money, how much is outstanding, when it is due, and what has already been collected**—without complicated accounting workflows.

> **Project status:** In development. This README describes the intended product and proposed technical direction. A feature should be considered complete only when it is implemented and tested in the project.

---

## Contents

- [Why CreditFlow?](#why-creditflow)
- [Product goals](#product-goals)
- [Core features](#core-features)
- [How CreditFlow handles credit](#how-creditflow-handles-credit)
- [Main app screens](#main-app-screens)
- [Key user workflows](#key-user-workflows)
- [Data model and financial rules](#data-model-and-financial-rules)
- [Proposed Android architecture](#proposed-android-architecture)
- [Suggested technology stack](#suggested-technology-stack)
- [Getting started](#getting-started)
- [Project structure](#project-structure)
- [Privacy and data safety](#privacy-and-data-safety)
- [Roadmap](#roadmap)
- [Design principles](#design-principles)
- [Contributing](#contributing)
- [License](#license)

---

## Why CreditFlow?

Many small shops allow regular customers to purchase goods and pay later. These transactions are often recorded in notebooks or informal ledgers. As the number of customers and transactions grows, it becomes harder to:

- Keep track of each customer's total outstanding balance.
- Remember different due dates for different purchases.
- Record multiple partial payments accurately.
- Reconcile what was borrowed with what has been repaid.
- Find a customer's previous credit and payment records.
- Identify overdue collections quickly.

CreditFlow is designed around these everyday shop-floor tasks. It prioritizes fast data entry, legible financial information, and dependable transaction history over unnecessary complexity.

## Product goals

1. **Make balances understandable:** Show each customer's outstanding amount clearly.
2. **Make recording fast:** Add a credit or record a payment with as few steps as practical.
3. **Preserve financial history:** Never overwrite previous credit or payment events.
4. **Handle real-world credit patterns:** Support multiple credit transactions and repeated partial payments for one customer.
5. **Make collections visible:** Highlight upcoming and overdue payments.
6. **Stay approachable:** Use familiar language, Indian currency formatting, and straightforward navigation.

## Core features

### Dashboard

The home screen gives the shop owner a quick view of the shop's credit position:

- Total outstanding amount.
- Number of customers with pending balances.
- Number of customers with overdue balances.
- Amount collected during a selected date range.
- A short list of customers requiring attention.
- A prominent **New Credit** action.

The collection summary is based on the **date payments were received**, not the date credit was created.

### Customer management

- Create a customer with a name and optional phone number.
- Search for and select an existing customer when recording additional credit.
- Keep one customer record for the same person rather than creating duplicates for each purchase.
- View the customer's total credit, total received, outstanding amount, due dates, transactions, and payment history.
- Call a customer by opening the Android phone dialer, where a phone number is available.

### Credit transactions

Each time a customer takes goods on credit, CreditFlow creates a separate credit transaction. Each transaction retains its own:

- Original amount.
- Credit creation date.
- Original due date.
- Payment records.
- Remaining balance.
- Bill photographs, when attached.

A customer's total outstanding balance is the sum of the remaining balances of all their unpaid credit transactions.

### Full and partial payments

- Record a payment against a selected credit transaction.
- Support multiple partial payments against the same transaction.
- Record the payment amount and payment date, with optional notes.
- Calculate the remaining balance automatically.
- Allow a revised due date for an unpaid remainder.
- Preserve the original due date and the history of due-date changes.
- Mark a transaction as fully paid when its remaining balance reaches zero.
- Move a customer to **Completed** only when all of that customer's credit transactions have zero outstanding balance.

### Pending, completed, and history views

- **Pending:** Customers with at least one outstanding credit transaction.
- **Completed:** Customers whose total outstanding balance is zero.
- **History:** A chronological record of credits, payments, and relevant changes.

### Bill photographs

Allow more than one bill photograph to be attached to a credit transaction. The app should display thumbnails and provide a full-screen preview. The intended design is to keep these files in app-controlled storage and associate them with the relevant transaction.

### Search, filters, and date ranges

Search and filter records by customer, date range, transaction type, and payment status. Useful collection periods include Today, Last 7 Days, Last 30 Days, This Month, Previous Month, and a custom range.

### Collection reminders

The product is intended to support reminders for upcoming or overdue collections. Reminder scheduling, notification permissions, and reminder behaviour should be implemented and tested on-device before this capability is described as available in a release.

---

## How CreditFlow handles credit

CreditFlow separates a **customer** from that customer's **credit transactions**. This is essential: a customer may take credit many times, on different dates, with different due dates, and make several partial payments over time.

### Example

Ramesh takes two separate credits:

| Credit | Original amount | Amount received | Remaining balance |
|---|---:|---:|---:|
| Credit #001 | ₹40,000 | ₹20,000 | ₹20,000 |
| Credit #002 | ₹15,000 | ₹0 | ₹15,000 |
| **Customer total** | **₹55,000** | **₹20,000** | **₹35,000** |

The customer appears once in the Pending list with **₹35,000 outstanding**, while both credit transactions remain separately available in Customer Details and History.

When a payment is recorded, the shop owner selects the credit transaction it belongs to. This avoids silently applying a payment to the wrong purchase.

---

## Main app screens

| Screen | Purpose |
|---|---|
| **Home** | Financial overview, collection summary, customers requiring attention, and quick access to New Credit. |
| **Pending** | Customers with outstanding balances, due dates, status, call action, and Update Payment action. |
| **Completed** | Customers whose total outstanding balance is zero, with settlement details and access to past records. |
| **History** | Searchable chronological record of credit and payment activity. |
| **New Credit** | Select or create a customer, enter an amount and due date, and optionally attach bill photographs. |
| **Customer Details** | Customer-level financial summary, separate credit transactions, payments, due dates, and bill photographs. |
| **Update Payment** | Select an outstanding credit, record a full or partial payment, and optionally revise the remaining due date. |
| **Filters and date range** | Find records by customer, date, transaction type, and status. |

The primary navigation is organized around four destinations: **Home, Pending, Completed, and History**. New Credit is a prominent action rather than another primary navigation destination.

---

## Key user workflows

### 1. Add credit for a new customer

1. Open **New Credit**.
2. Choose **Add New Customer**.
3. Enter the customer's name and, optionally, phone number.
4. Enter the credit amount and due date.
5. Attach one or more bill photographs, if needed.
6. Save the credit.
7. Review the success confirmation and updated customer balance.

### 2. Add credit for an existing customer

1. Open **New Credit**.
2. Search for and select the existing customer.
3. Enter the new credit amount and due date.
4. Optionally attach bill photographs.
5. Save.

The app adds a new, separate credit transaction to the selected customer. It does not replace or merge previous transactions.

### 3. Record a partial payment

1. Open the customer from **Pending** or search for them.
2. Select the credit transaction receiving the payment.
3. Tap **Update Payment**.
4. Enter the amount received and payment date.
5. Review the automatically calculated remaining balance.
6. Optionally set a revised due date for the remaining amount.
7. Confirm the payment.

The payment is added as a new record. Earlier payments and the original credit details remain intact.

### 4. Settle a credit completely

Record a payment equal to the selected transaction's remaining balance. That transaction becomes fully paid. The customer appears in **Completed** only if no other credit transaction remains unpaid.

### 5. Review collections for a period

Open the dashboard's Collection Summary, choose a date range, and apply it. The total reflects payment records whose payment dates fall within the selected range.

---

## Data model and financial rules

The following is the proposed logical data model. The final database schema may differ while preserving these behaviours.

### Customer

Represents one person or business account.

Suggested fields:

- `id`
- `name`
- `phoneNumber` (optional)
- `createdAt`
- `updatedAt`
- `archivedAt` (optional)

### CreditTransaction

Represents one occasion on which a customer receives goods or services on credit.

Suggested fields:

- `id`
- `customerId`
- `originalAmount`
- `createdAt`
- `originalDueDate`
- `status` (derived where practical)

### Payment

Represents one amount received against a specific credit transaction.

Suggested fields:

- `id`
- `creditTransactionId`
- `customerId`
- `amount`
- `paymentDate`
- `notes` (optional)
- `createdAt`

### DueDateChange

Preserves revisions to a transaction's due date instead of silently replacing its original due date.

Suggested fields:

- `id`
- `creditTransactionId`
- `previousDueDate`
- `newDueDate`
- `changedAt`

### BillAttachment

Associates one or more image files with a credit transaction.

Suggested fields:

- `id`
- `creditTransactionId`
- `localUri` or app-managed file reference
- `createdAt`

### Financial calculations

For each credit transaction:

```text
Remaining Balance = Original Credit Amount - Sum of Payments
```

For each customer:

```text
Total Credit Taken = Sum of Original Credit Amounts
Total Received    = Sum of Payments
Total Outstanding = Sum of Remaining Balances
```

These values should be derived from transaction and payment records wherever practical, rather than maintained as independently editable totals.

### Status rules

- **Upcoming:** A transaction has a positive remaining balance and its due date is not yet in the due-soon window.
- **Due Soon:** A transaction has a positive remaining balance and its due date is approaching.
- **Overdue:** A transaction has a positive remaining balance and its due date has passed.
- **Partially Paid:** At least one payment has been received, but a positive balance remains.
- **Fully Paid:** The remaining balance is zero.

The due-soon window should be defined consistently in the app. A customer with multiple active transactions should have a customer-level summary that does not hide an overdue transaction. Individual transaction statuses must remain visible.

### Data integrity rules

1. Never overwrite or delete a payment when another payment is recorded.
2. Preserve original credit amounts, creation dates, and original due dates.
3. Record due-date revisions as history.
4. Do not silently allocate a payment across multiple credit transactions.
5. Do not allow a payment greater than the selected transaction's remaining balance in the initial workflow.
6. Calculate customer totals from the customer's credit transactions.
7. Keep settled transactions available in History.
8. Prefer archiving a customer with financial history over permanently deleting records.
9. Store monetary values using integer minor units (paise) or another exact decimal representation; avoid floating-point arithmetic for money.

---

## Proposed Android architecture

The following is a recommended implementation direction, not a claim about the current codebase.

- **UI:** Jetpack Compose with Material 3 components.
- **Architecture:** MVVM with a repository layer and unidirectional UI state where appropriate.
- **Persistence:** Room for structured customer, credit, payment, and due-date history records.
- **Preferences:** DataStore for lightweight app settings.
- **Background work:** WorkManager for deferrable background tasks; use an appropriate alarm/notification approach for reminders that need more precise scheduling.
- **Images:** App-controlled file storage with database references to attachments.
- **Navigation:** Navigation Compose.
- **Asynchronous work:** Kotlin coroutines and Flow.

A suggested separation of responsibilities:

```text
Compose UI
   │
   ▼
ViewModel / UI State
   │
   ▼
Repository
   │
   ├── Room Database
   ├── Attachment Storage
   └── Reminder Scheduler
```

Keep financial calculations and validation outside composable UI functions so they can be tested independently.

---

## Suggested technology stack

| Area | Suggested technology | Responsibility |
|---|---|---|
| Language | Kotlin | Main Android application language |
| UI toolkit | Jetpack Compose | Native declarative Android UI |
| Design system | Material 3 | Components, theming, and interaction patterns |
| Architecture | MVVM + Repository | Separation of UI, business logic, and data access |
| Local database | Room | Customers, credit transactions, payments, and history |
| Preferences | DataStore | App settings and user preferences |
| Background tasks | WorkManager | Deferrable background work and reminder support |
| Navigation | Navigation Compose | Navigation between app destinations |
| Async operations | Coroutines + Flow | Asynchronous work and observable data |

Technology versions should be taken from the project's Gradle configuration and kept compatible with the installed Android Studio and Android Gradle Plugin versions.

---

## Getting started

### Prerequisites

- Android Studio with a compatible Android SDK.
- A compatible JDK (use the version required by the project's Gradle and Android Gradle Plugin configuration).
- Git.
- An Android device or emulator for running the app.

### Clone the repository

Replace the placeholder below with the actual repository URL:

```bash
git clone <REPOSITORY_URL>
cd <REPOSITORY_DIRECTORY>
```

### Open in Android Studio

1. Open Android Studio.
2. Select **Open** and choose the cloned project directory.
3. Allow Gradle to sync.
4. Resolve any SDK or JDK prompts using versions compatible with the project configuration.
5. Select an emulator or connect an Android device with USB debugging enabled.
6. Run the app using the Run button.

### Build from the terminal

On Linux or macOS:

```bash
./gradlew assembleDebug
```

On Windows:

```bat
gradlew.bat assembleDebug
```

The debug APK is normally generated under the app module's `build/outputs/apk/debug/` directory. The exact output path depends on the project's module and build configuration.

> These commands assume the repository contains a Gradle Android project and a module configured for a debug build. Add any project-specific setup, signing, or environment requirements here as the implementation develops.

---

## Project structure

A possible structure for the Android application is:

```text
CreditFlow/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/<package-name>/
│       │   │   ├── data/
│       │   │   │   ├── local/          # Room entities, DAOs, database
│       │   │   │   ├── repository/     # Repository implementations
│       │   │   │   └── storage/        # Bill image storage
│       │   │   ├── domain/             # Models and business rules
│       │   │   ├── ui/
│       │   │   │   ├── components/    # Reusable UI components
│       │   │   │   ├── dashboard/
│       │   │   │   ├── pending/
│       │   │   │   ├── completed/
│       │   │   │   ├── history/
│       │   │   │   ├── customer/
│       │   │   │   └── payment/
│       │   │   ├── navigation/        # Navigation graph
│       │   │   └── notifications/     # Reminder scheduling/handling
│       │   └── AndroidManifest.xml
│       └── test/                      # Unit tests
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

This is an organizational suggestion. Keep the actual structure aligned with the repository as it evolves; do not create empty packages solely to match this example.

---

## Privacy and data safety

CreditFlow handles customer names, phone numbers, purchase records, payment information, and bill photographs. Treat this information as private business data.

Recommended safeguards:

- Request only the Android permissions the app actually needs.
- Use the system document/photo picker where practical instead of broad media-library access.
- Keep bill images in app-controlled storage and avoid exposing private file paths.
- Do not log customer names, phone numbers, payment details, or bill contents in production logs.
- Do not include customer or transaction data in analytics or crash reports unless appropriately minimized and disclosed.
- Protect any future export or backup flow and explain what data is included.
- Make archive and delete consequences clear to the user.
- If cloud synchronization is introduced later, use authenticated transport and appropriate access controls; do not assume local-only safeguards protect cloud data.

The application should not claim encryption, secure backup, or cloud protection until those controls are implemented and verified.

---

## Roadmap

The following checklist can be updated as work is completed.

### Product foundation

- [ ] Establish the Android project and app navigation.
- [ ] Implement the Material 3 theme and reusable components.
- [ ] Create customer management.
- [ ] Create separate credit transaction records.
- [ ] Implement the dashboard summaries.

### Credit and payment management

- [ ] Add credit for a new customer.
- [ ] Add credit for an existing customer without creating duplicates.
- [ ] Support multiple credits per customer.
- [ ] Record full and partial payments.
- [ ] Allocate each payment to a selected credit transaction.
- [ ] Preserve payment and due-date history.
- [ ] Calculate balances accurately.
- [ ] Move fully settled customers to Completed.

### Discovery and records

- [ ] Implement Pending, Completed, and History screens.
- [ ] Add customer and transaction search.
- [ ] Add status and date filters.
- [ ] Add date-range collection summaries.
- [ ] Attach and preview multiple bill photographs.

### Reminders and reliability

- [ ] Implement collection reminders.
- [ ] Handle notification permission states.
- [ ] Add empty, loading, validation, and error states.
- [ ] Add unit tests for financial calculations and status rules.
- [ ] Add database migration and data-retention tests.
- [ ] Test on a range of Android screen sizes and OS versions.

### Potential future enhancements

- [ ] Export records for offline bookkeeping.
- [ ] Backup and restore.
- [ ] Optional secure multi-device synchronization.
- [ ] Optional payment receipt sharing.

Future enhancements should be evaluated against the goal of keeping everyday shop operations simple.

---

## Design principles

CreditFlow's interface should follow these principles:

- **Clarity before decoration:** Outstanding balances and due dates must be immediately understandable.
- **Few steps for frequent tasks:** New Credit and Update Payment should be easy to reach.
- **One customer, many transactions:** Customer identity and individual credit records must remain separate.
- **History is append-oriented:** New payments and due-date changes add records instead of rewriting history.
- **Accessible status communication:** Use text labels as well as color for Overdue, Due Soon, and Fully Paid states.
- **Indian business context:** Format amounts in ₹ and use familiar date presentation.
- **Touch-friendly Android UI:** Use readable text, clear controls, and appropriately sized touch targets.

---

## Contributing

Contributions, bug reports, and usability suggestions are welcome as the project becomes ready for collaboration.

Before submitting a change:

1. Explain the problem or improvement.
2. Keep financial calculations in testable business logic.
3. Add or update tests for changes to balances, payments, and due-date rules.
4. Avoid breaking historical records or existing database data.
5. Include screenshots for meaningful UI changes when possible.

A contribution guide and issue templates can be added when the repository's collaboration workflow is established.

---

## License

No license has been specified yet. Until a license is added to the repository, all rights remain with the copyright holder. Add a `LICENSE` file before inviting reuse or redistribution.


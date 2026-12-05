# DebtCreditTrackerEU (Le mie rate)

An Android application built with Jetpack Compose and Material 3 for tracking debts, credits, loans, and installments with French amortization schedules.

## 📱 Features

- **Debt & Credit Management**: Track mortgages, personal loans, installment purchases, family loans, and custom credits.
- **French Amortization Calculation**: Automatic calculation of monthly payments, principal vs. interest breakdown, remaining balance, and APR (TAEG).
- **Payment Tracking**:
  - Automatic recording of past due installments.
  - Manual payment logging with custom dates and amounts.
  - Support for partial payments (down payments) and payment cancellations.
- **Advanced Financial Tools**:
  - Variable interest rate tracking starting from specific installments.
  - Lump-sum extra repayments (reducing duration or payment amount) and early payoff.
  - Full amortization schedule table viewer.
- **Overview & Statistics**: Net balance, debt vs. credit comparison, end-of-month dues, and upcoming reminders.
- **Reminders & Notifications**: Scheduled background checks via WorkManager with customizable notice periods (1, 3, or 7 days).
- **Security**: Biometric (Fingerprint/Face) or PIN app lock with screen content protection in recent apps.
- **Data Management**:
  - Full JSON backup & restore.
  - Export amortization schedules to CSV.
  - Position archiving for closed loans.
- **UI & Personalization**:
  - Built with 100% Jetpack Compose and Material 3.
  - Dynamic Material You color scheme (Android 12+) and custom color palettes.
  - Light, Dark, and System theme support.
  - English base language with Italian localization (`values-it`).

## 🛠️ Tech Stack & Architecture

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose, Material 3
- **Database**: Room with KSP
- **Asynchronous**: Kotlin Coroutines & Flow
- **Background Work**: WorkManager
- **Security**: AndroidX Biometric API
- **Design Pattern**: MVVM (Model-View-ViewModel) + Repository Pattern
- **Min SDK**: 24 (Android 7.0)
- **Target / Compile SDK**: 37

## 🚀 Building the Project

1. Clone the repository:
   ```bash
   git clone https://github.com/anto294/DebtCreditTrackerEU.git
   ```
2. Open the project in **Android Studio (Ladybug or newer)**.
3. Build and run the project:
   ```bash
   ./gradlew assembleDebug
   ```

## 🧪 Testing

Run unit tests:
```bash
./gradlew testDebugUnitTest
```

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

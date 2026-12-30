# DebtCreditTracker EU

[![CI](https://github.com/anto294/DebtCreditTrackerEU/actions/workflows/ci.yml/badge.svg)](https://github.com/anto294/DebtCreditTrackerEU/actions/workflows/ci.yml)
[![CodeQL](https://github.com/anto294/DebtCreditTrackerEU/actions/workflows/codeql.yml/badge.svg)](https://github.com/anto294/DebtCreditTrackerEU/actions/workflows/codeql.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)

**Website:** [drsprojects.app/my-payments](https://drsprojects.app/my-payments/) · **Docs:** [docs.drsprojects.app/my-payments](https://docs.drsprojects.app/my-payments/)

Offline Android app to track **debts and credits** — mortgages, car loans, instalment purchases, loans to
friends and family — with French amortization, due-date reminders and a home-screen widget.
Everything stays on the device: no account, no server, no tracking.

<p align="center">
  <img src="docs/screenshots/list.png" width="190" alt="List of positions" />
  <img src="docs/screenshots/detail.png" width="190" alt="Position detail with balance chart" />
  <img src="docs/screenshots/summary.png" width="190" alt="Summary with income load" />
  <img src="docs/screenshots/charts.png" width="190" alt="Next 12 months chart" />
  <img src="docs/screenshots/subscriptions.png" width="190" alt="Subscriptions" />
</p>

## Features

- **Debts and credits** with categories, counterparties, notes and attached documents.
- **French amortization**: instalment, interest/principal split, remaining balance and APR (TAEG),
  variable rates, lump-sum prepayments and early payoff; full schedule exportable as **PDF or CSV**.
- **Payments**: automatic recording of past instalments, manual and partial payments, cancellations.
- **Overview**: net balance, income-to-instalments ratio with a warning threshold, balance and
  12-month charts, search, filters (overdue, category) and sorting.
- **Subscriptions**: recurring payments (streaming, gym, insurance) repeating every week, month,
  N months or year, with the next renewal date, the monthly and yearly cost, and a reminder
  before each renewal.
- **Reminders** via WorkManager (1, 3 or 7 days before, every morning at 9:00) with a "mark as paid" action
  (not offered while the app lock is on).
- **Home-screen widget** with the next instalments (hidden while the app lock is on).
- **Privacy and security**: biometric / device-credential app lock, screen protection in recents,
  JSON backup optionally **encrypted with a password** (PBKDF2-HMAC-SHA256, 600 000 iterations + AES-256-GCM).
  The copy to your Google account is off by default and needs your confirmation.
  See the [privacy policy](docs/PRIVACY.md).
- **Personalisation**: light/dark/system theme, colour palettes and Material You, per-app language
  (American English, British English, Brazilian Portuguese, French, German, Italian, Spanish), choice of the currency (the European ones, US dollar and Brazilian real; no conversion),
  accessibility roles and labels for TalkBack.

## Tech stack

Kotlin · Jetpack Compose + Material 3 · Navigation Compose · Room (KSP) · Coroutines/Flow ·
WorkManager · AndroidX Biometric · classic `AppWidgetProvider` · R8 · core library desugaring.
MVVM with a repository layer; min SDK 24, target/compile SDK 37.
See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build and test

Requires JDK 17+ (Android Studio's bundled JBR works).

```bash
./gradlew assembleDebug            # debug APK
./gradlew testDebugUnitTest        # unit tests
./gradlew lintDebug                # Android lint
./gradlew connectedDebugAndroidTest  # UI tests, needs an emulator or device
./gradlew assembleRelease          # R8-optimised, unsigned
```

CI runs wrapper validation, lint, unit tests, release build, instrumented tests on API 24, 30, 34 and 37,
CodeQL and dependency review. Pushing a `vX.Y.Z` tag builds a GitHub release with APK, AAB and checksums
(the R8 mapping stays private: it is inside the AAB and in the artifacts of the run). Publishing to
Google Play is described in [docs/PUBLISHING.md](docs/PUBLISHING.md).

## Install

Download `app-release.apk` from the [latest release](https://github.com/anto294/DebtCreditTrackerEU/releases/latest),
allow installing from your browser or file manager when Android asks, and open the file.

- **Integrity** (corrupted download): `sha256sum -c --ignore-missing SHA256SUMS.txt`.
- **Authenticity**: `apksigner verify --print-certs app-release.apk` must show the certificate
  SHA-256 digest `d26d81cb7fa7bf2e09c0a9e163a47ad70b6ea767f640876dff26b95ff6806055`.
- From v1.0.1 on, releases are signed with this key and update each other in place. An install
  signed differently (v1.0.0, a debug build, a store build) must be uninstalled first.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md).

## Disclaimer

Calculations, instalments, due dates and APR are indicative only; contracts and official documents prevail.

## License

[MIT](LICENSE)

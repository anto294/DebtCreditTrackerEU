# Architecture

Single-module app (`:app`), package `com.drsprojects.monitoraggiocreditidebiti`.

| Package | Role |
|---|---|
| `domain` | Pure Kotlin, no Android: amortization (`Amortization`), simulations, term limits, analytics (monthly flow, income load), reminders, CSV and digest builders. Unit-tested on the JVM. |
| `data` | Room database (`Database`), entities (`Models`), `Repository`, JSON backup (`Backup`) and password encryption (`BackupCrypto`), attachment storage. |
| `ui` | Compose screens (list, detail, form, summary, archive, settings), dialogs, hand-drawn Canvas charts (`Charts`), PDF export (`SchedulePdf`), theme and preferences. `LedgerViewModel` exposes the repository as state. |
| `notifications` | `ReminderWorker` (WorkManager), `Notifier`, "mark as paid" receiver. |
| `security` | App lock built on AndroidX Biometric. |
| `widget` | `NextDueWidget`, a RemoteViews widget that shows nothing while the app lock is on. |

## Decisions

- **Amortization is derived, not stored.** The schedule is recomputed from the position
  (principal, rate, term, rate changes, prepayments); only payments are persisted.
- **Subscriptions** store only the period and one renewal date; `Subscriptions.nextRenewal` counts every
  occurrence from that date (31 Jan → 28 Feb → 31 Mar), so nothing is rewritten when a renewal passes.
- **Database migrations**: the schema was released at version 1, so every change needs a `Migration`
  (see `MIGRATION_1_2`) and a test in `MigrationTest`; exported schemas live in `app/schemas`.
- **Money** is `Double` rounded to cents at schedule boundaries; the app is indicative, not accounting.
- **Backup format**: JSON (`version` 1). With a password it is wrapped in an envelope
  `{"format":"encrypted-backup", iterations, salt, iv, data}`: PBKDF2-HMAC-SHA256 (200 000 iterations)
  derives an AES-256-GCM key; a wrong password fails the GCM tag check.
- **No network permission.** There is no server; see [PRIVACY.md](PRIVACY.md).
- **Language**: `AppCompatDelegate.setApplicationLocales`, so the choice also works below Android 13.
- **Strings**: English base in `values/`, Italian in `values-it/`; code and keys are English.

## Tests

- `app/src/test`: JVM unit tests for the domain layer, backup and crypto.
- `app/src/androidTest`: Compose UI tests (accessibility, language, dialogs, PDF) run on an emulator.

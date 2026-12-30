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
  There is one currency for the whole ledger (setting `Format.currencyCode`, saved in the backup): amounts
  are never converted, the choice only decides symbol and format. Numbers follow the language of the app.
- **Writes** that touch several rows (saving a position with its payments, the automatic recording, the
  restore) run in one `Transactor` transaction; automatic payments are inserted with `IGNORE`, so a record
  written by the user meanwhile is never overwritten. Results of writes reach the UI as `LedgerEvent`s.
- **Backup format**: JSON (`version` 1, optional `currency`). With a password it is wrapped in an envelope
  `{"format":"encrypted-backup", version, iterations, salt, iv, data}`: PBKDF2-HMAC-SHA256 (600 000
  iterations) derives an AES-256-GCM key; from envelope version 2 the header is GCM associated data.
  A wrong password fails the GCM tag check; version 1 files (200 000 iterations) can still be read.
  The importer refuses files over 20 MB and numbers that would break the schedule.
  Restoring keeps the attached documents, which are not in the file, of the positions it brings back.
- **Android backup** (Google account, new phone): `LedgerBackupAgent` applies the choice of the user. It
  needs `android:fullBackupOnly`, or Android asks for key/value backups and copies nothing. Over the quota
  of Google the documents are left out, because the whole copy would be refused. Once the setting is turned
  off again the agent hands over an empty file: with nothing at all Google keeps the old data and its backup
  service fails, so Android drops the rest of the backup, other apps included. Where the setting was never
  touched it hands over nothing, even if an earlier installation left a copy on Google: it cannot know.
- **Daily check**: a periodic work whose next run is set to nine in the morning after every run; left to
  itself WorkManager counts 24 hours from the last one, and every delay stays.
- **App lock**: it hides the data from whoever picks up the unlocked phone, and is not tied to a key. It also
  accepts the screen lock and the weaker biometrics, which cannot unlock one, so nobody loses the data by
  removing a fingerprint; on a phone that is off the database is protected by the encryption of Android.
- **No network permission.** There is no server; see [PRIVACY.md](PRIVACY.md).
- **Dependencies**: `AppContainer` (created by `LedgerApplication`) holds the database, the DAO and the repository. The ViewModel gets the repository from a factory, and the reminder worker, the notification receiver and the widget read it from the same container, so there is one instance per process. It is hand-written on purpose; a DI framework would replace only this class.
- **Language**: `AppCompatDelegate.setApplicationLocales`, so the choice also works below Android 13. There
  only the activities follow it: notifications and widget take their texts from `Context.inAppLanguage()`.
- **Strings**: American English base in `values/`, British English in `values-en-rGB/` (only the strings
  that are spelled differently, such as "instalment" and "colour"), then `values-de/`, `values-es/`,
  `values-fr/`, `values-it/` and `values-pt-rBR/`; code and keys are English. A new language also goes in
  `res/xml/locales_config.xml` and in `AppLanguage`.

## Tests

- `app/src/test`: JVM unit tests for the domain layer, backup and crypto.
- `app/src/androidTest`: Compose UI tests (accessibility, language, dialogs, PDF) run on an emulator.

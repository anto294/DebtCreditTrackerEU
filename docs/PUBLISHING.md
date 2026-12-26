# Google Play checklist

Notes based on the current code. Play policies change: verify in Play Console.

## To do
- [ ] Review `docs/PRIVACY.md` and the in-app policy (contact and "no data collected" statement are filled in;
      update the date on every change), publish it at a web address and link it in Play Console.
      Free option: GitHub repository Settings > Pages > deploy from branch `main`, folder `/docs`; the
      policy is then served at `https://anto294.github.io/DebtCreditTrackerEU/PRIVACY`.
- [ ] Create the upload key and enable Play App Signing. `-PdebugSigning` is for local testing only.
- [ ] Build the bundle: `./gradlew bundleRelease`.
- [ ] Choose the final `applicationId` (it cannot change after publishing).
- [ ] Copy the store listing from `fastlane/metadata/android/<language>/`: title, descriptions, release
      notes (`changelogs/<versionCode>.txt`), feature graphic and screenshots. The 512x512 icon is apart.
- [ ] Fill in the financial features declaration: the app does not offer or broker loans, it only
      records data entered by the user.
- [ ] Content rating and target audience.

## Data safety (draft)
- No `INTERNET` permission, no analytics or ads SDKs: the developer collects and shares no data.
- `android:allowBackup="true"`: system backup may include the database. The user decides: the setting
  "Back up to my Google account" (off by default) is applied by `LedgerBackupAgent`, which uploads nothing
  until it is turned on, and an empty file once it is turned off again; the phone-to-phone transfer is
  never blocked (from Android 9). The app lock setting is always excluded
  (`res/xml/data_extraction_rules.xml`, `backup_rules.xml`).
- Exported files are created only on user request. Backups are encrypted when the user sets a password;
  schedules (PDF, CSV) never are.

## Before every release
- [ ] `testDebugUnitTest` and `connectedDebugAndroidTest` (the latter uninstalls the app from the test device).
- [ ] Try the release build: startup, saving, settings, notifications, backup and restore, lock.
- [ ] Try an update over the previous version to verify database migrations.
- [ ] When the backup rules or the agent change, try a real copy and restore: `adb shell bmgr transport
      com.android.localtransport/.LocalTransport`, `bmgr backupnow <applicationId>`, clear the app data,
      `bmgr restore 1 <applicationId>`. The tests cannot see whether Android asks the agent for the files.
      Then repeat it with the service of Google, whose errors the local one does not show: on an emulator
      signed in to a Google account, `bmgr transport com.google.android.gms/.backup.BackupTransportService`,
      `bmgr backupnow <applicationId>`, uninstall the app and install it again. Try also turning the setting
      off after a copy.

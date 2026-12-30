# Google Play guide

The app is on Google Play as `com.drsprojects.myinstalments`, an `applicationId` that can no longer change.
Notes based on the current code. Play policies change: verify in Play Console.

## What to keep up to date
- **Privacy policy**: `docs/PRIVACY.md` is served by GitHub Pages (branch `main`, folder `/docs`) at
  `https://anto294.github.io/DebtCreditTrackerEU/PRIVACY`. A change goes in the in-app policy too, with the date.
- **Store listing**: title, descriptions, feature graphic and screenshots are in
  `fastlane/metadata/android/<language>/`, to be copied to Play Console. The 512x512 icon is apart.
- **Declarations**: review the data safety form, the financial features (the app does not offer or broker
  loans, it only records data entered by the user), the content rating and the target audience when a new
  feature changes the answers.
- **Signing key**: every release needs it, and the secrets of GitHub cannot be read back: keep a copy of the
  key and of its password elsewhere. `-PdebugSigning` is for local testing only.

## Data safety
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
      Also on an Android 7 emulator, which the CI leaves out because it is not reliable there: check in the
      report that the tests ran, and repeat the run if there are none or if it hangs.
- [ ] Try the release build: startup, saving, settings, notifications, backup and restore, lock.
- [ ] Try an update over the previous version to verify database migrations.
- [ ] When the backup rules or the agent change, try a real copy and restore: `adb shell bmgr transport
      com.android.localtransport/.LocalTransport`, `bmgr backupnow <applicationId>`, clear the app data,
      `bmgr restore 1 <applicationId>`. The tests cannot see whether Android asks the agent for the files.
      Then repeat it with the service of Google, whose errors the local one does not show: on an emulator
      signed in to a Google account, `bmgr transport com.google.android.gms/.backup.BackupTransportService`,
      `bmgr backupnow <applicationId>`, uninstall the app and install it again. Try also turning the setting
      off after a copy.
- [ ] Raise `versionCode` and `versionName`, and give the version its section in `CHANGELOG.md`.
- [ ] Write the release notes of every language in `fastlane/metadata/android/<language>/changelogs/<versionCode>.txt`.
- [ ] Push, wait for a green CI and push the tag `vX.Y.Z`: the workflow signs the files and publishes them on
      GitHub. Upload the `.aab` of that release to Play Console, with the notes.

## Play Console warnings that stay
Checked in December 2026 on version 1.7.0; none of them blocks a release.
- **Deprecated APIs for edge-to-edge**: the calls come from `androidx.activity` (`enableEdgeToEdge`),
  `androidx.core` and Compose, none from this app; they go away when those libraries drop them. The two bar
  colors in `themes.xml` are deprecated too, but before Android 15 the app would start with a purple and a
  black bar without them.
- **Missing native debug symbols**: the only native library is `libandroidx.graphics.path.so`, which Compose
  brings in (`ui-graphics`). Google publishes it already stripped, so `ndk.debugSymbolLevel` adds nothing to
  the bundle: it was tried, with the NDK installed.
- **Edge-to-edge may not display for all users**: a request to check the insets, which other developers get
  even after calling `enableEdgeToEdge`. The screens were checked on Android 7, 11 and 17: light and dark, both
  orientations, with a cutout, the keyboard and the dialogs.

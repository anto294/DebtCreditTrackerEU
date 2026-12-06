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
- [ ] Prepare the store listing (en, it), screenshots and the 512x512 icon.
- [ ] Fill in the financial features declaration: the app does not offer or broker loans, it only
      records data entered by the user.
- [ ] Content rating and target audience.

## Data safety (draft)
- No `INTERNET` permission, no analytics or ads SDKs: the developer collects and shares no data.
- `android:allowBackup="true"`: system backup may include the database. The user decides: the setting
  "Back up to my Google account" (on by default) is applied by `LedgerBackupAgent`, which skips the
  upload to the cloud when it is off; the phone-to-phone transfer is never blocked. The app lock
  setting is always excluded (`res/xml/data_extraction_rules.xml`, `backup_rules.xml`).
- Exported files are not encrypted and are created only on user request.

## Before every release
- [ ] `testDebugUnitTest` and `connectedDebugAndroidTest` (the latter uninstalls the app from the test device).
- [ ] Try the release build: startup, saving, settings, notifications, backup and restore, lock.
- [ ] Try an update over the previous version to verify database migrations.

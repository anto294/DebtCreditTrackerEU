# Security policy

## Reporting a vulnerability

Please do **not** open a public issue for security problems.
Use GitHub's private reporting ("Security" tab → "Report a vulnerability") or write to
info@drsprojects.app. You will get an answer within a few days.

## Scope

The app stores everything on the device and has no server. Relevant areas are the app lock,
the encrypted backup (PBKDF2-HMAC-SHA256 + AES-256-GCM, see `BackupCrypto.kt`), the exported
files and the home-screen widget.

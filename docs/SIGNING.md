# Release signing

The APK in GitHub Releases is signed with a local release keystore, **not** with the generic
Android debug certificate.

## Where the key lives (never commit these)

- `app/release.keystore` — private release keystore (ignored by `.gitignore` via `*.keystore`)
- `signing.properties` — keystore path and passwords (ignored via `signing.properties`)

Both files are mode `600` locally. If they are lost, you cannot publish an update that installs over
the current release (Android requires the same signing key); users would have to uninstall first.
Back up both files somewhere safe and private.

## Build a signed release APK

```bash
./gradlew :app:clean :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

`app/build.gradle.kts` reads `signing.properties` from the repo root. If the file is missing, release
builds are unsigned and local `assembleDebug` still uses the debug certificate.

## Verify the signature

```bash
$ANDROID_HOME/build-tools/37.0.0/apksigner verify --print-certs \
  app/build/outputs/apk/release/app-release.apk
```

Expected DN: `CN=DirtyVivo Release, OU=Android, O=DirtyVivo, C=SK`.

## Migrating from the old debug-signed APK

The debug-signed and release-signed APKs have different signatures, so an in-place update is not
possible. Uninstall the debug build once, install the signed release APK, and grant Shizuku
permission again. After that, future signed releases install as normal updates.

## GitHub Actions

Do not commit the keystore or passwords. If you later want signed CI releases, add repository
secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) in
GitHub → Settings → Secrets and variables → Actions, and decode them in the workflow at build time.

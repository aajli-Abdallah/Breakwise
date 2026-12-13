# Signing Breakwise

An Android app can only be updated by a build signed with the SAME key. Decide this once, early.

## Important: first signed install
Debug builds (Android Studio Run) are signed with the debug key. A release build signed with your own key is a different signature, so Android refuses to install it over a debug install. You must uninstall first, and uninstalling erases the app data.
Before switching: open Backup > Share backup file, and keep the file outside the phone. After installing the signed build, import it (Replace).

## 1. Create the key (once)
```
keytool -genkeypair -v -keystore breakwise-release.jks -alias breakwise -keyalg RSA -keysize 2048 -validity 10000
```
Keep `breakwise-release.jks` and both passwords in at least two places outside the phone (password manager plus an offline copy). If you lose the key, you can never update the installed app.

## 2. Tell Gradle (file stays out of git and out of zips)
Create `keystore.properties` next to `settings.gradle.kts`:
```
storeFile=breakwise-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=breakwise
keyPassword=YOUR_KEY_PASSWORD
```
(`storeFile` is relative to the project root.)

## 3. Build
Android Studio: Build > Generate Signed App Bundle or APK > APK, or run `./gradlew assembleRelease`.
Output: `app/build/outputs/apk/release/app-release.apk`.
Without `keystore.properties`, `assembleRelease` falls back to the debug key.

## Notes
- Minification is off on purpose (less risk with Room and reflection); enabling it needs a full test pass.
- Raise `versionCode` on every build you install over an older one.

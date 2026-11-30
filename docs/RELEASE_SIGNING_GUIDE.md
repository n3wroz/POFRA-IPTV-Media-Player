# POFRA IPTV Media Player — upload-key and Release signing guide

The project intentionally contains **no keystore, private key, or signing password**. Create and retain these on the publisher's own computer. Never send them in chat, commit them to GitHub, or include them in a project ZIP.

## 1. Create the upload keystore

Use a JDK `keytool` from a trusted JDK installation. Choose a secure location **outside** the project and repository. Example PowerShell command (the path is an example; choose a protected folder you control):

```powershell
keytool -genkeypair -v `
  -keystore "$HOME\pofra-upload.jks" `
  -keyalg RSA -keysize 4096 -validity 10000 `
  -alias pofra-upload `
  -dname "CN=Harun Evik, OU=POFRA IPTV Media Player, O=N3WROZ Interactive, C=TR"
```

The certificate subject includes `Harun Evik`. This is certificate metadata, not text displayed in the app UI and not the same thing as the public developer identity shown in Google Play. Use the identity only if it is the publisher's intended certificate identity.

Keytool prompts for the keystore and key passwords. Use strong, unique passwords and store them in a password manager. Do not put passwords in shell history, source files, screenshots, or chat.

## 2. Create the local key.properties file

Create `key.properties` in the project root (the same folder as `settings.gradle.kts`). This file is ignored by the repository `.gitignore`.

Example structure — replace every placeholder locally and do not commit this file:

```properties
storeFile=C:/Users/YourUser/pofra-upload.jks
storePassword=REPLACE_WITH_YOUR_KEYSTORE_PASSWORD
keyAlias=pofra-upload
keyPassword=REPLACE_WITH_YOUR_KEY_PASSWORD
```

Use forward slashes in Windows paths. Keep the keystore outside the project folder. The Gradle Release signing configuration reads these four properties only when `key.properties` exists. If the file is absent, the Release variant remains unsigned. If it exists but required values are missing, Gradle reports a configuration error rather than silently producing a misconfigured signed build.

## 3. Build the signed App Bundle

1. Open the POFRA project root in Android Studio.
2. Allow Gradle Sync to finish.
3. Confirm `key.properties` points to the correct keystore and alias.
4. Select **Build → Generate Signed Bundle / APK**.
5. Choose **Android App Bundle** and select the Release variant.
6. Use the same upload key configured above, then generate the `.aab`.
7. Verify the resulting bundle and upload it through the intended Google Play Console app.

The Gradle Release signing configuration also allows command-line Release builds when the local properties file is configured. Android Studio's signing wizard remains a supported alternative.

## 4. Protect and back up the key

- Keep at least two secure backups of the keystore, stored separately.
- Keep passwords in a password manager, not beside the keystore in plain text.
- Never commit `.jks`, `.keystore`, `key.properties`, passwords, `secrets.properties`, or signing material.
- Do not lose or casually replace the upload key after Play App Signing is configured. If lost, use Google's official upload-key reset process.
- Enable Google Play App Signing and follow the current Play Console setup flow.

## 5. Release identity and versioning

- Keep `applicationId` as `com.pofra.media` for updates to the same Play app.
- Current source version is `versionName = 1.0.0` and `versionCode = 1`.
- Increase `versionCode` for every new Play upload.
- Keep test ad units in development and QA. Switch to production ad units only in a deliberately prepared production release after AdMob and consent checks are complete.
- Inspect the merged Release manifest and verify the artifact is not debuggable.

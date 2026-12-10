# Studenfy — Google Play Store Release & Production Deployment Guide

This guide provides step-by-step instructions for signing, testing, and releasing **Studenfy — Smart Student Planner** on the Google Play Store, along with details for multi-device support, Chromebook compatibility, and the companion PC/Web client.

---

## 1. Release Package Details
- **Application Name:** Studenfy — Smart Student Planner
- **Package Name / Application ID:** `com.dileepkumar.smartstudentplanner`
- **Target SDK:** 35 (Android 15)
- **Minimum SDK:** 26 (Android 8.0 Oreo)
- **Version Code:** 1
- **Version Name:** 1.0.0
- **Supported Form Factors:** Phones, Foldables, 7"-12" Tablets, Chromebooks, Desktop Web

---

## 2. Generating the Production Upload Key
To sign the Android App Bundle for Google Play, generate an upload keystore via your terminal:

```bash
keytool -genkey -v -keystore studenfy-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias studenfy
```
> [!IMPORTANT]
> Save `studenfy-release.jks` and your keystore passwords in a safe password manager. Never commit keystores or passwords to public version control.

---

## 3. Configuring Release Signing in Gradle
Create a file named `keystore.properties` in your project root (which is automatically ignored by git):

```properties
storeFile=../studenfy-release.jks
storePassword=YOUR_KEYSTORE_PASSWORD
keyAlias=studenfy
keyPassword=YOUR_KEY_PASSWORD
```

Then in `app/build.gradle.kts`:
```kotlin
signingConfigs {
    create("release") {
        val props = java.util.Properties().apply {
            val propFile = rootProject.file("keystore.properties")
            if (propFile.exists()) load(propFile.inputStream())
        }
        storeFile = file(props.getProperty("storeFile") ?: "studenfy-release.jks")
        storePassword = props.getProperty("storePassword")
        keyAlias = props.getProperty("keyAlias")
        keyPassword = props.getProperty("keyPassword")
    }
}
buildTypes {
    release {
        isMinifyEnabled = true
        signingConfig = signingConfigs.getByName("release")
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
}
```

---

## 4. Building the Production Android App Bundle (.aab)
Execute the Gradle release bundle task:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-24"
.\gradlew bundleRelease
```

The output bundle will be located at:
`app/build/outputs/bundle/release/app-release.aab`

---

## 5. Google Play Console Release Stages

### Stage 1: Internal Testing (Immediate Verification)
1. Go to **Google Play Console** > **Testing** > **Internal testing**.
2. Click **Create new release** and upload `app-release.aab`.
3. Add internal tester email addresses.
4. Internal testers can install the app immediately via the provided private link without waiting for Google review.

### Stage 2: Closed Testing (20 Testers Requirement for Personal Accounts)
1. In Google Play Console, open **Closed testing**.
2. Upload the `.aab` release bundle.
3. Invite at least 20 opted-in testers for personal developer accounts created after November 2023.
4. Testers must remain opted-in for a minimum of 14 continuous days.

### Stage 3: Production Release
1. Submit your store listing (title, short description, full description, 512x512 icon, 1024x500 feature graphic, and phone/tablet screenshots).
2. Complete the **Data Safety** questionnaire and provide the **Privacy Policy URL** (using `PRIVACY_POLICY.md`).
3. Promote the release to **Production** and submit for Google review.

---

## 6. Google Play Data Safety Form Answers
When filling out the Data Safety questionnaire in Google Play Console:
* **Does your app collect or share user data?** Yes, user accounts and planner records.
* **Is data shared with third parties?** **No**.
* **Is data collected?**
  * *Personal info (Name, Email):* Collected for offline account identification and local personalization.
  * *App activity (Academic timetable, attendance, tasks):* Collected for local planner functionality.
* **Is data encrypted in transit?** Yes, if cloud sync is enabled (HTTPS/TLS).
* **Can users request data deletion?** **Yes**, students can wipe data or delete accounts directly within Settings.

---

## 7. QA and Device Compatibility Verification Checklist

- [x] **Home Button Navigation**: Verified that clicking "Home" reliably navigates from any tab back to Dashboard without backstack locking.
- [x] **Status Bar & Camera Cutout**: Validated dynamic WindowInsets padding across Android 15 edge-to-edge screens.
- [x] **Tablets & Foldables (`sw600dp` & `sw720dp`)**: Responsive 2-column dashboard and centered dialog sizing tested.
- [x] **Chromebook Support**: `android:resizeableActivity="true"` enabled and touchscreen hardware flagged as non-mandatory.
- [x] **Offline Database**: Local Room SQLite database preserves timetable, subjects, attendance, and tasks offline.
- [x] **Unit Testing**: All test suites passed (`ComprehensivePlannerUnitTest`, `PlannerLogicUnitTest`).
- [x] **PC / Web Client**: Full companion web application deployed in `web/` directory with interoperable JSON backup/restore.

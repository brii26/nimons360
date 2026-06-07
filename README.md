<div align="center">

<br/>

<img src="docs/banner.svg" width="720" />

</div>

<div align="center">

<br/>

<img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
<img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
<img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
<img src="https://img.shields.io/badge/Firebase%20FCM-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" />
<img src="https://img.shields.io/badge/WebSocket-4CAF50?style=for-the-badge&logo=socketdotio&logoColor=white" />
<img src="https://img.shields.io/badge/MapLibre-1E88E5?style=for-the-badge&logoColor=white" />
<img src="https://img.shields.io/badge/Material%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white" />

</div>

---

## About

nimons360 is a real-time family location tracking Android app. Users create or join family groups via invite codes or QR code and track every member's live GPS position on a MapLibre map. Battery level, network type, and compass bearing are broadcast over WebSocket. Members can send push notifications, customize their map pin, view location analytics, and search for members directly on the map.

<div align="center">
  <img src="https://upload.wikimedia.org/wikipedia/commons/d/d7/Android_robot.svg" width="48" alt="Android" />
  <br/>
  <sub>Minimum SDK: Android 11 (API Level 30) &nbsp;|&nbsp; Target SDK: Android 15 (API Level 35) &nbsp;|&nbsp; Compile SDK: Android 15 (API Level 35)</sub>
</div>

---

## Features

- **Real-Time Location Sharing** - Live GPS position broadcast over WebSocket via `LocationForegroundService`. Map markers update in real time and are removed when a member goes offline.

- **Push Notifications (FCM)** - Receive notifications via Firebase Cloud Messaging. Toggle notifications on/off from Profile; FCM token is stored in `EncryptedSharedPreferences`.

- **Send Greeting and Broadcast** - Send a direct message to a member from their map card, or broadcast to the whole family from the family detail page. Both capped at 500 characters.

- **Member Map Search** - Type a name in the map search bar to filter members. Selecting a result flies the camera to their location.

- **Family Group Management** - Create a family with an auto-generated invite code. Search, filter by All / My Families, and pin frequently visited families locally via SQLite.

- **Share Family via QR Code** - Generate a QR code from the family detail page that encodes a deep link. Scanning it opens the app and joins the family directly. The QR image can be shared to other apps.

- **Location Analytics** - View total distance traveled, this month's distance, daily average, and active days derived from location history stored in SQLite. Export the full history as a CSV file.

- **Custom Map Pin** - Pick and download a custom pin style from a grid picker. The selected pin is applied to your map marker with color tinting.

- **Custom Family Icon** - Choose a family icon from a 4-column grid when creating a family. Preview updates live above the name input.

- **Device Status Broadcasting** - Battery level, charging state, and network type (WiFi / Mobile) are included in every presence update and shown on each member's map card.

- **Profile Management** - Update display name and avatar via gallery or camera. Photo is EXIF-corrected and compressed before upload.

- **Instagram Story Share** - Share a screenshot of the current map view directly to Instagram Stories.

---

## Tech Stack

| Layer              | Technology                                                |
| :----------------- | :-------------------------------------------------------- |
| Language           | Kotlin                                                    |
| UI                 | Jetpack Compose (BOM 2024.06.00) + XML Views (Material 3) |
| Navigation         | Jetpack Navigation Component                              |
| State management   | ViewModel + StateFlow                                     |
| Real-time comms    | OkHttp 5.3.0 WebSocket                                    |
| Maps               | MapLibre GL Native 13.0.2 + MarkerView plugin 3.0.2       |
| Image loading      | Coil 2.6.0                                                |
| Local storage      | SQLite (SQLiteOpenHelper) + EncryptedSharedPreferences    |
| Location           | FusedLocationProviderClient (Play Services)               |
| Networking         | Retrofit 2.11.0 + OkHttp 5.3.0                            |
| Push notifications | Firebase BOM 33.7.0 (Firebase Cloud Messaging)            |
| QR code            | ZXing Core 3.5.3                                          |
| Coroutines         | kotlinx.coroutines 1.8.1                                  |

---

## Screenshots

<div align="center">

|                Login                 |                Home                |               Map                |                 Profile                  |
| :----------------------------------: | :--------------------------------: | :------------------------------: | :--------------------------------------: |
| ![Login](docs/screenshots/login.png) | ![Home](docs/screenshots/home.png) | ![Map](docs/screenshots/map.png) | ![Profile](docs/screenshots/profile.png) |

|                       Families                        |                    Family Detail                     |                 QR Code                  |                  Analytics                   |
| :---------------------------------------------------: | :--------------------------------------------------: | :--------------------------------------: | :------------------------------------------: |
| ![Families](docs/screenshots/families_screenshot.png) | ![Family Detail](docs/screenshots/family_detail.png) | ![QR Code](docs/screenshots/qr_code.png) | ![Analytics](docs/screenshots/analytics.png) |

|                    Create Family                     |                    Customize Pin                     |                    Member Search                     |                      Send Notification                       |
| :--------------------------------------------------: | :--------------------------------------------------: | :--------------------------------------------------: | :----------------------------------------------------------: |
| ![Create Family](docs/screenshots/create_family.png) | ![Customize Pin](docs/screenshots/customize_pin.png) | ![Member Search](docs/screenshots/member_search.png) | ![Send Notification](docs/screenshots/send_notification.png) |

</div>

---

## Accessibility Analysis

Analysis using the [Accessibility Scanner](https://play.google.com/store/apps/details?id=com.google.android.apps.accessibility.auditor)

The table below shows:

- the live app screen,
- the scanner's annotated overlay highlighting problematic elements,
- the list of suggestions before any fixes were applied.

<table align="center">
  <thead>
    <tr>
      <th>Page</th>
      <th>App Screen</th>
      <th>Accessibility Highlights</th>
      <th>Suggestions (Before Fix)</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center"><b>Login</b></td>
      <td align="center"><img src="screenshot/LogIn.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Login1.jpeg" width="180"/></td>
      <td align="center"><img src="screenshot2/Login2.jpeg" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Home</b></td>
      <td align="center"><img src="screenshot/Home.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Home1.jpeg" width="180"/></td>
      <td align="center"><img src="screenshot2/Home2.jpeg" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Create Family</b></td>
      <td align="center"><img src="screenshot/CreateFamily.png" width="180"/></td>
      <td align="center"><img src="screenshot2/CreateFamily1.jpeg" width="180"/></td>
      <td align="center"><img src="screenshot2/CreateFamily2.jpeg" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Family Detail</b></td>
      <td align="center"><img src="screenshot/FamilyDetail.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetail1.jpeg" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetail2.jpeg" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Family Detail (Joined)</b></td>
      <td align="center"><img src="screenshot/FamilyDetailJoined.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailJoined1.jpeg" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailJoined2.jpeg" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Profile</b></td>
      <td align="center"><img src="screenshot/Profile.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Profile1.jpeg" width="180"/></td>
      <td align="center"><img src="screenshot2/Profile2.jpeg" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Profile Sign Out</b></td>
      <td align="center"><img src="screenshot/ProfileSignOut.png" width="180"/></td>
      <td align="center"><img src="screenshot2/ProfileSignOut1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/ProfileSignOut2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Families</b></td>
      <td align="center"><img src="screenshot/Families.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Families1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Families2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Family Detail (Broadcast)</b></td>
      <td align="center"><img src="screenshot/FamilyDetailBroadcast.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailBroadcast1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailBroadcast2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Family Detail (QR)</b></td>
      <td align="center"><img src="screenshot/FamilyDetailQR.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailQR1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailQR2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Family Detail (Share)</b></td>
      <td align="center"><img src="screenshot/FamilyDetailShare.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailShare1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyDetailShare2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Family Leave</b></td>
      <td align="center"><img src="screenshot/FamilyLeave.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyLeave1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/FamilyLeave2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Analytics</b></td>
      <td align="center"><img src="screenshot/Analytics.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Analytics1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Analytics2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Analytics (Scrolled)</b></td>
      <td align="center"><img src="screenshot/AnalyticsScrolled.png" width="180"/></td>
      <td align="center"><img src="screenshot2/AnalyticsScrolled1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/AnalyticsScrolled2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Customize Pin</b></td>
      <td align="center"><img src="screenshot/CustomizePin.png" width="180"/></td>
      <td align="center"><img src="screenshot2/CustomizePin1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/CustomizePin2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Pin Create</b></td>
      <td align="center"><img src="screenshot/PinCreate.png" width="180"/></td>
      <td align="center"><img src="screenshot2/PinCreate1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/PinCreate2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Map</b> <br/><sub>(remaining suggestions are false positives — MapLibre native layer)</sub></td>
      <td align="center"><img src="screenshot/Map1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Map1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/Map2.png" width="180"/></td>
    </tr>
    <tr>
      <td align="center"><b>Pin Detail</b> <br/><sub>(remaining suggestions are false positives — MapLibre native layer)</sub></td>
      <td align="center"><img src="screenshot/PinDetail1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/PinDetail1.png" width="180"/></td>
      <td align="center"><img src="screenshot2/PinDetail2.png" width="180"/></td>
    </tr>
  </tbody>
</table>

---

## Setup and Run

> **Prerequisites:** Android Studio Hedgehog or later &nbsp;|&nbsp; JDK 11+ &nbsp;|&nbsp; Android SDK 30+

### Clone the repository

```bash
git clone https://github.com/Labpro-22/ms1-k03-tit
cd ms1-k03-tit
```

### Open in Android Studio

1. Open **Android Studio**
2. Select **Open**, navigate to the cloned folder
3. Wait for Gradle sync to complete
4. Connect an Android device (API 30+) or start an emulator
5. Click **Run** or press `Shift + F10`

### CLI (Linux / macOS)

```bash
# Start emulator
QT_QPA_PLATFORM=xcb emulator -avd Medium_Phone -gpu off -no-snapshot

# Build and install
./gradlew installDebug

# Launch app
adb shell monkey -p com.labpro.mad -c android.intent.category.LAUNCHER 1
```

### Multiple emulators (for testing real-time features)

```bash
QT_QPA_PLATFORM=xcb emulator -avd Medium_Phone  -gpu off -no-snapshot
QT_QPA_PLATFORM=xcb emulator -avd Medium_Phone2 -gpu off -no-snapshot

./gradlew assembleDebug

adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5556 install -r app/build/outputs/apk/debug/app-debug.apk
```

### Code formatting

```bash
./gradlew spotlessApply   # format
./gradlew spotlessCheck   # verify
```

---

## OWASP Mobile Security Analysis

Security analysis and fixes for OWASP Mobile Top 10 categories M4, M8, and M9. All validation is done on the client side, assuming the server is untrusted and no attacker has direct API server access.

---

### M4 - Insufficient Input/Output Validation

Without input validation, users can send blank values, oversized strings, or malformed data that could corrupt queries or UI state.

---

#### 1. Login - Email Regex, Blank Check, and Rate Limiting

`LoginViewModel.kt` lines 21, 25-27, 44-85

The email is trimmed and matched against a regex before being sent. Login attempts are rate-limited to 10 per 60 seconds. After the limit is hit, further attempts are blocked and a countdown timer is shown.

```kotlin
private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

private val RATE_LIMIT_WINDOW_MS = 60_000L
private val MAX_ATTEMPTS_PER_WINDOW = 10

if (attemptCount >= MAX_ATTEMPTS_PER_WINDOW && now - lastAttemptTime < RATE_LIMIT_WINDOW_MS) {
    updateState {
        withMeta(meta.copy(errorMessage = "Too many login attempts. Please try again later."))
    }
    startCountdown(RATE_LIMIT_WINDOW_MS - (now - lastAttemptTime))
    return
}

val email = uiState.value.email.trim()
if (email.isBlank()) { return }
if (!emailRegex.matches(email)) { return }
if (password.isBlank()) { return }
```

---

#### 2. Login - Safe Error Messages

`LoginViewModel.kt` lines 107-121

HTTP errors are mapped to safe user-facing messages. The raw status code and server response body are never shown to the user.

```kotlin
val errorMessage = when (throwable) {
    is retrofit2.HttpException -> {
        when (throwable.code()) {
            401 -> "Email atau password salah"
            409 -> "Sesi telah berakhir, silakan login ulang"
            403 -> "Akses ditolak"
            404 -> "Account not found"
            500 -> "Server error. Please try again."
            else -> throwable.message ?: "Login failed"
        }
    }
    is java.net.UnknownHostException, is java.net.ConnectException -> "No internet connection"
    is java.net.SocketTimeoutException -> "Connection timeout. Please try again."
    else -> throwable.message ?: "Login failed"
}
```

---

#### 3. Create Family - Icon URL Whitelist

`CreateFamilyViewModel.kt` lines 19-28, 70-75

The icon URL is validated against a hardcoded whitelist of 8 allowed URLs before the API call. Any URL not on the list is rejected. This prevents arbitrary URLs from being submitted as a family icon.

```kotlin
private val ALLOWED_ICON_URLS = listOf(
    "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_2.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_3.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_4.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_5.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_6.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_7.png",
    "https://mad.labpro.hmif.dev/assets/family_icon_8.png",
)

if (iconUrl !in ALLOWED_ICON_URLS) { return }
```

---

### M8 - Security Misconfiguration

Misconfigured network settings or exposed debug output can leak sensitive data to unintended parties.

---

#### 1. Cleartext Traffic Blocked

`network_security_config.xml` lines 1-8, referenced in `AndroidManifest.xml` line 31

All network traffic is forced through HTTPS at the OS level. Only system CA certificates are trusted, which prevents MITM attacks using user-installed or custom certificates.

```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="false">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </base-config>
</network-security-config>
```

---

#### 2. HTTP Logging Disabled in Release Build

`Api.kt` lines 157-160

`HttpLoggingInterceptor.Level.BODY` was always active, printing every request and response body including the Authorization header and auth token to logcat. The fix gates logging behind `BuildConfig.DEBUG` so nothing is logged in release builds.

```kotlin
private val loggingInterceptor =
    HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
    }
```

---

#### 3. Token Cleared on 401

`Api.kt` lines 117-140

When any non-login endpoint returns 401, `AuthInterceptor` immediately clears the stored token and restarts the app at the login screen. The user cannot stay authenticated with an invalid or expired token.

```kotlin
if (response.code == 401 && !isLoginEndpoint) {
    val sessionRepository = SessionRepository(context)
    runBlocking { sessionRepository.clearToken() }
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    context.startActivity(intent)
}
```

---

### M9 - Insecure Data Storage

Storing auth tokens or user data in plaintext makes them readable by any app on a rooted device.

---

#### 1. Auth Token Stored with EncryptedSharedPreferences

`SessionRepository.kt` lines 27-41

The auth token, FCM token, user email, display name, and profile image URL are all stored using `EncryptedSharedPreferences`. The master key uses AES256-GCM and is stored in the Android Keystore. Keys are encrypted with AES256-SIV and values with AES256-GCM. No sensitive value is ever written to plaintext storage.

```kotlin
private val masterKey: MasterKey by lazy {
    MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
}

private val encryptedSharedPreferences: SharedPreferences by lazy {
    EncryptedSharedPreferences.create(
        context,
        SHARED_PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
}
```

---

#### 2. All Data Excluded from Backup and Device Transfer

`backup_rules.xml` lines 1-6, `data_extraction_rules.xml` lines 1-13, `AndroidManifest.xml` line 28

SharedPreferences, SQLite databases, and all files are excluded from both cloud backup and device-to-device transfer. `android:allowBackup="false"` is also set in the manifest.

```xml
<data-extraction-rules>
    <cloud-backup>
        <exclude domain="sharedpref" path="." />
        <exclude domain="database" path="." />
        <exclude domain="file" path="." />
    </cloud-backup>
    <device-transfer>
        <exclude domain="sharedpref" path="." />
        <exclude domain="database" path="." />
        <exclude domain="file" path="." />
    </device-transfer>
</data-extraction-rules>
```

---

## Project Structure

```
nimons360/
├── app/src/main/
│   ├── java/com/tit/nimonsapp/
│   │   ├── MainActivity.kt
│   │   ├── data/
│   │   │   ├── network/
│   │   │   │   ├── Api.kt
│   │   │   │   └── Dto.kt
│   │   │   └── repository/
│   │   │       ├── AuthRepository.kt
│   │   │       ├── LocationRepository.kt
│   │   │       ├── MarkedLocationRepository.kt
│   │   │       └── SessionRepository.kt
│   │   ├── model/
│   │   │   ├── DatabaseHelper.kt
│   │   │   ├── LocationPhoto.kt
│   │   │   └── MarkedLocation.kt
│   │   ├── service/
│   │   │   ├── LocationForegroundService.kt
│   │   │   ├── MyFirebaseMessagingService.kt
│   │   │   └── PinDownloadService.kt
│   │   └── ui/
│   │       ├── auth/
│   │       ├── home/
│   │       │   └── components/
│   │       ├── families/
│   │       ├── familydetail/
│   │       ├── createfamily/
│   │       │   ├── CreateFamilyFragment.kt
│   │       │   ├── CreateFamilyViewModel.kt
│   │       │   └── IconPickerAdapter.kt
│   │       ├── customizepin/
│   │       │   ├── CustomizePinFragment.kt
│   │       │   ├── PinPickerAdapter.kt
│   │       │   └── PinDownloadTracker.kt
│   │       ├── map/
│   │       │   ├── MapFragment.kt
│   │       │   └── components/
│   │       │       └── MapMarkerView.kt
│   │       ├── notification/
│   │       │   ├── SendNotificationBottomSheetFragment.kt
│   │       │   ├── BroadcastMessageBottomSheetFragment.kt
│   │       │   └── SendNotificationViewModel.kt
│   │       ├── profile/
│   │       ├── splash/
│   │       ├── common/
│   │       └── theme/
│   └── res/
│       ├── layout/
│       ├── values/
│       ├── drawable/
│       └── color/
└── docs/
    └── screenshots/
```

---

## Team Members

<div align="center">

|   NIM    | Name                | Contributions                                                                 |
| :------: | :------------------ | :---------------------------------------------------------------------------- |
| 13523126 | Brian Ricardo Tamin | - Map extended <br/> - Customizable pin icon <br/> - OWASP security analysis  |
| 13523142 | Nathanael Rachmat   | - Push notifications <br/> - Accessibility testing <br/> - Error handling     |
| 13523148 | Andrew Tedjapratama | - Share family via QR code <br/> - Analytics <br/> - OpenAPI                  |
| 13523154 | Theo Kurniady       | - Upload profile photo <br/> - Responsive UI <br/> - Share story to Instagram |

</div>

<div align="center">
  <img width="100%" src="https://capsule-render.vercel.app/api?type=waving&height=120&color=0:1B5E20,100:3DDC84&section=footer" />
</div>

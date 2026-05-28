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

nimons360 is a real-time family location tracking Android app. Users create or join family groups via invite codes and track every member's live GPS position on a MapLibre map. Battery level, network type, and compass bearing are broadcast over WebSocket. Members can send push notifications, customize their map pin, and search for members directly on the map.

<div align="center">
  <img src="https://upload.wikimedia.org/wikipedia/commons/d/d7/Android_robot.svg" width="48" alt="Android" />
  <br/>
  <sub>Minimum SDK: API 26 (Android 8.0) &nbsp;|&nbsp; Target SDK: API 35</sub>
</div>

---

## Features

- **Real-Time Location Sharing** - Live GPS position broadcast over WebSocket via `LocationForegroundService`. Map markers update in real time and are removed when a member goes offline.

- **Push Notifications (FCM)** - Receive notifications via Firebase Cloud Messaging. Toggle notifications on/off from Profile; FCM token is stored in `EncryptedSharedPreferences`.

- **Send Greeting and Broadcast** - Send a direct message to a member from their map card, or broadcast to the whole family from the family detail page. Both capped at 500 characters.

- **Member Map Search** - Type a name in the map search bar to filter members. Selecting a result flies the camera to their location.

- **Family Group Management** - Create a family with an auto-generated invite code. Search, filter by All / My Families, and pin frequently visited families locally via SQLite.

- **Custom Map Pin** - Pick and download a custom pin style from a grid picker. The selected pin is applied to your map marker with color tinting.

- **Custom Family Icon** - Choose a family icon from a 4-column grid when creating a family. Preview updates live above the name input.

- **Device Status Broadcasting** - Battery level, charging state, and network type (WiFi / Mobile) are included in every presence update and shown on each member's map card.

- **Profile Management** - Update display name and avatar via gallery or camera. Photo is EXIF-corrected and compressed before upload.

- **Instagram Story Share** - Share a screenshot of the current map view directly to Instagram Stories.

---

## Tech Stack

| Layer | Technology |
|:---|:---|
| Language | Kotlin |
| UI | Jetpack Compose (BOM 2024.06.00) + XML Views (Material 3) |
| Navigation | Jetpack Navigation Component |
| State management | ViewModel + StateFlow |
| Real-time comms | OkHttp 5.3.0 WebSocket |
| Maps | MapLibre GL Native 13.0.2 + MarkerView plugin 3.0.2 |
| Image loading | Coil 2.6.0 |
| Local storage | SQLite (SQLiteOpenHelper) + EncryptedSharedPreferences |
| Location | FusedLocationProviderClient (Play Services) |
| Networking | Retrofit 2.11.0 + OkHttp 5.3.0 |
| Push notifications | Firebase BOM 33.7.0 (Firebase Cloud Messaging) |
| Coroutines | kotlinx.coroutines 1.8.1 |

---

## Screenshots

<div align="center">

| Login | Home | Families | Family Detail |
|:---:|:---:|:---:|:---:|
| `[TODO: screenshot]` | `[TODO: screenshot]` | `[TODO: screenshot]` | `[TODO: screenshot]` |

| Map | Map Member Card | Member Search | Customize Pin |
|:---:|:---:|:---:|:---:|
| `[TODO: screenshot]` | `[TODO: screenshot]` | `[TODO: screenshot]` | `[TODO: screenshot]` |

| Create Family | Family Icon Picker | Send Notification | Profile |
|:---:|:---:|:---:|:---:|
| `[TODO: screenshot]` | `[TODO: screenshot]` | `[TODO: screenshot]` | `[TODO: screenshot]` |

</div>

---

## Setup and Run

> **Prerequisites:** Android Studio Hedgehog or later &nbsp;|&nbsp; JDK 11+ &nbsp;|&nbsp; Android SDK 26+

### Clone the repository

```bash
git clone https://github.com/Labpro-22/ms1-k03-tit
cd ms1-k03-tit
```

### Open in Android Studio

1. Open **Android Studio**
2. Select **Open**, navigate to the cloned folder
3. Wait for Gradle sync to complete
4. Connect an Android device (API 26+) or start an emulator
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

This section documents the security analysis and mitigations applied for OWASP Mobile Top 10 categories M4, M8, and M9.

### M4 - Insufficient Input/Output Validation

**Vulnerability analysis:**
User-supplied text fields are potential injection vectors if not validated before being sent to the backend or rendered in the UI.

**Locations identified:**
- `SendNotificationBottomSheetFragment` and `BroadcastMessageBottomSheetFragment`: message input fields accept free-text input.
- `CreateFamilyFragment`: family name input (max 40 characters enforced by `counterMaxLength`).

**Mitigations applied:**
- Message input is validated client-side for blank content and a 500-character upper limit before the network call is made. An inline error is shown via `InputFieldView.setError()` without proceeding to the API.
- Family name uses `android:maxLength="40"` on `TextInputEditText` and `app:counterMaxLength="40"` to enforce the limit at the view layer.
- [TODO: document any server-side validation behavior observed, and any additional sanitization applied]

**Evidence:**

> [TODO: insert screenshot or code snippet showing validation in action]

---

### M8 - Security Misconfiguration

**Vulnerability analysis:**
Misconfigured network security, exposed debug flags, or improperly scoped permissions can expose sensitive data or functionality.

**Locations identified:**
- Firebase configuration file (`google-services.json`) is present in the repository. Production deployments should ensure API keys are scoped to the correct Android package and SHA certificate fingerprint in the Firebase console.
- `android:debuggable` is not explicitly set in `AndroidManifest.xml`; the build system sets it `false` for release builds automatically.
- `FileProvider` authority is constructed dynamically as `"${requireContext().packageName}.fileprovider"` in `ProfileFragment`, ensuring the authority always matches the actual application ID and cannot be hijacked by a differently-signed app.

**Mitigations applied:**
- FileProvider authority fixed from a hardcoded string to the runtime package name, eliminating a mismatch that previously caused a `FileUriExposedException` on camera intent.
- [TODO: document network security config (`res/xml/network_security_config.xml`) if present, or note that default cleartext is disabled on API 28+]
- [TODO: confirm SHA certificate restriction is set in Firebase console for the production key]

**Evidence:**

> [TODO: insert screenshot or relevant config snippet]

---

### M9 - Insecure Data Storage

**Vulnerability analysis:**
Storing sensitive data such as auth tokens or device identifiers in plaintext `SharedPreferences` or unencrypted SQLite tables makes them accessible to other apps on rooted devices.

**Locations identified:**
- Auth bearer token, FCM device token, and notification preference flag are stored in `SessionRepository`.
- Pinned family records are stored in SQLite via `DatabaseHelper`.

**Mitigations applied:**
- `SessionRepository` uses `EncryptedSharedPreferences` (from `androidx.security:security-crypto`) with `AES256_SIV` key encryption and `AES256_GCM` value encryption backed by an `AES256_GCM` master key stored in the Android Keystore. Tokens are never written to plaintext storage.
- SQLite pinned-family records contain only family IDs (non-sensitive identifiers) and do not store auth tokens or personally identifiable information.
- [TODO: document any additional data-at-rest protections or note if SQLite encryption (SQLCipher) was considered]

**Evidence:**

```kotlin
// SessionRepository.kt - encrypted preferences setup
EncryptedSharedPreferences.create(
    context,
    SHARED_PREFS_NAME,
    masterKey,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
)
```

> [TODO: insert screenshot of Keystore or encrypted file evidence if available]

---

## Project Structure

```
nimons360/
├── app/src/main/
│   ├── java/com/tit/nimonsapp/
│   │   ├── MainActivity.kt                        # Root activity, WebSocket lifecycle, nav host
│   │   ├── data/
│   │   │   ├── network/
│   │   │   │   ├── Api.kt                         # Retrofit + WebSocket service singletons
│   │   │   │   └── Dto.kt                         # All request / response data classes
│   │   │   └── repository/
│   │   │       ├── AuthRepository.kt              # Login, register, token management
│   │   │       ├── LocationRepository.kt          # GPS + presence WebSocket send
│   │   │       ├── MarkedLocationRepository.kt    # SQLite pinned-family CRUD
│   │   │       └── SessionRepository.kt           # EncryptedSharedPreferences: token, FCM, prefs
│   │   ├── model/
│   │   │   ├── DatabaseHelper.kt                  # SQLiteOpenHelper, schema migrations
│   │   │   ├── LocationPhoto.kt
│   │   │   └── MarkedLocation.kt
│   │   ├── service/
│   │   │   ├── LocationForegroundService.kt       # Foreground service, FusedLocationProvider
│   │   │   ├── MyFirebaseMessagingService.kt      # FCM token refresh + notification display
│   │   │   └── PinDownloadService.kt              # Downloads + caches custom pin assets
│   │   └── ui/
│   │       ├── auth/                              # Login and register screens
│   │       ├── home/                              # Compose home with lazy family cards
│   │       │   └── components/                    # HomeHeader, MyFamilyCard, DiscoverFamiliesCard
│   │       ├── families/                          # XML families list, search, chip filter
│   │       ├── familydetail/                      # Compose family detail + broadcast notification
│   │       ├── createfamily/
│   │       │   ├── CreateFamilyFragment.kt
│   │       │   ├── CreateFamilyViewModel.kt
│   │       │   └── IconPickerAdapter.kt           # 4-col icon grid with MaterialCardView selection
│   │       ├── customizepin/
│   │       │   ├── CustomizePinFragment.kt
│   │       │   ├── PinPickerAdapter.kt            # 3-col pin grid, download-state aware
│   │       │   └── PinDownloadTracker.kt          # SharedFlow tracking downloaded pin IDs
│   │       ├── map/
│   │       │   ├── MapFragment.kt                 # MapLibre map, presence, member search, FABs
│   │       │   └── components/
│   │       │       └── MapMarkerView.kt           # Custom oval + triangle pin marker
│   │       ├── notification/
│   │       │   ├── SendNotificationBottomSheetFragment.kt   # Direct greeting to one member
│   │       │   ├── BroadcastMessageBottomSheetFragment.kt  # Broadcast to full family
│   │       │   └── SendNotificationViewModel.kt
│   │       ├── profile/                           # Profile fragment, camera + gallery upload
│   │       ├── splash/                            # Splash screen
│   │       ├── common/                            # AvatarView, InputFieldView, ButtonView, BottomSheet
│   │       └── theme/                             # NimonsTheme (Compose Material 3 green scheme)
│   └── res/
│       ├── layout/                                # XML layouts for all screens and components
│       ├── values/                                # colors.xml, themes.xml, strings.xml, styles.xml
│       ├── drawable/                              # Icons, shape drawables, pin backgrounds
│       └── color/                                 # State list selectors (chip, text)
└── docs/
    └── screenshots/                               # App screenshots for README
```

---

## Team Members

<div align="center">

| NIM | Name | Contributions |
|:---:|:---|:---|
| 13523126 | Brian Ricardo Tamin | [TODO] |
| 13523142 | Nathanael Rachmat | [TODO] |
| 13523148 | Andrew Tedjapratama | [TODO] |
| 13523154 | Theo Kurniady | [TODO] |

</div>

<div align="center">
  <img width="100%" src="https://capsule-render.vercel.app/api?type=waving&height=120&color=0:1B5E20,100:3DDC84&section=footer" />
</div>

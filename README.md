# SIBAU Lost & Found

SIBAU Lost & Found is an Android application for the Sukkur IBA University community to post, search, save, report, and resolve lost or found items on campus. The app is built with Kotlin and Jetpack Compose, with Firebase powering authentication, database storage, and image uploads.

The goal of the project is simple: help students, faculty, and staff reconnect people with their missing belongings through a focused, campus-specific mobile experience.

## Features

- Account registration, login, logout, and password reset for `@iba-suk.edu.pk` email addresses.
- Lost and found item posting with title, description, category, campus location, date, contact number, and optional image upload.
- Home feed for active, approved posts.
- Search and filtering by keyword, item type, category, location, date, and status.
- Item detail pages with poster information, contact details, save/unsave actions, report flow, and possible match suggestions.
- Personal post management through My Posts, including edit, delete, mark resolved, and reopen actions.
- Saved posts screen for quickly revisiting important items.
- Profile management with department, semester/designation, phone number, and profile image support.
- Admin dashboard with post statistics, post approval toggles, delete actions, and reported post management.
- Match suggestions between lost and found posts based on opposite type, category, location, date range, and shared keywords.

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Navigation Compose
- MVVM architecture
- Kotlin Coroutines and Flow
- Firebase Authentication
- Cloud Firestore
- Firebase Storage
- Firebase Analytics
- Coil for image loading
- Gradle Kotlin DSL
- JUnit, Espresso, and Compose UI testing dependencies

## Project Details

| Item | Value |
| --- | --- |
| App name | SIBAU Lost & Found |
| Package name | `edu.sibau.lostandfound` |
| Minimum SDK | 24 |
| Target SDK | 36 |
| Compile SDK | 36 |
| Version | `1.0` |

## Project Structure

```text
.
|-- app/
|   |-- src/main/java/edu/sibau/lostandfound/
|   |   |-- data/
|   |   |   |-- firebase/       Firebase initialization helpers
|   |   |   |-- model/          App data models
|   |   |   `-- repository/     Firebase data access layer
|   |   |-- di/                Lightweight dependency provider
|   |   |-- ui/
|   |   |   |-- components/     Reusable Compose UI components
|   |   |   |-- navigation/     App routes and navigation graph
|   |   |   |-- screens/        Feature screens
|   |   |   `-- theme/          Compose theme, colors, and type
|   |   |-- utils/             Validation, filtering, matching, and state helpers
|   |   `-- viewmodel/         Screen state and business logic
|   `-- google-services.json  Firebase Android configuration
|-- firebase/
|   |-- firestore.rules        Firestore security rules
|   `-- storage.rules          Firebase Storage security rules
|-- gradle/
|-- build.gradle.kts
|-- settings.gradle.kts
`-- README.md
```

## Prerequisites

Before running the project, install or configure:

- Android Studio with Android SDK 36 installed.
- JDK 11 or Android Studio's bundled JBR.
- A Firebase project.
- An Android emulator or physical Android device.

The Gradle wrapper is included, so you do not need to install Gradle separately.

## Firebase Setup

1. Create a Firebase project. The included Firebase config references `lostandfoundsibau`, but you can use your own project.
2. Add an Android app in Firebase with this package name:

   ```text
   edu.sibau.lostandfound
   ```

3. Download the Firebase Android configuration file and place it here:

   ```text
   app/google-services.json
   ```

4. Enable Email/Password sign-in in Firebase Authentication.
5. Create a Cloud Firestore database.
6. Enable Firebase Storage.
7. Publish the security rules from:

   ```text
   firebase/firestore.rules
   firebase/storage.rules
   ```

If you are using the Firebase CLI, you can deploy the included rules with:

```bash
firebase use <your-firebase-project-id>
firebase deploy --only firestore:rules,storage
```

## Firestore Collections

The app uses these primary collections:

| Collection | Purpose |
| --- | --- |
| `users` | Registered user profiles, roles, contact data, department, and semester/designation |
| `items` | Lost and found posts |
| `saved_items` | User-specific saved post references |
| `reports` | Reports submitted against suspicious or inappropriate posts |

Admin access is controlled by the `role` field inside a user document.

```json
{
  "role": "admin"
}
```

After registering an account normally, update that user's `users/{userId}` document in Firebase Console and set `role` to `admin` to unlock the admin dashboard.

## Build and Run

Open the project in Android Studio, let Gradle sync, select an emulator or connected device, and run the `app` configuration.

You can also build from the command line.

Windows PowerShell:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
```

macOS/Linux:

```bash
./gradlew :app:assembleDebug
```

## Run Tests

Windows PowerShell:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest
```

macOS/Linux:

```bash
./gradlew :app:testDebugUnitTest
```

## Security Rules Notes

- Users must be signed in to read app data.
- New accounts must use an email ending in `@iba-suk.edu.pk`.
- Users can create and manage their own posts.
- Admin users can approve, hide, delete, and review reported posts.
- Item images are stored under `item_images/{userId}/{itemId}/`.
- Profile images are stored under `profile_images/{userId}/`.
- Storage uploads are limited by the included rules: 25 MB for item images and 10 MB for profile images.

## Troubleshooting

### Firebase is not configured

Make sure `app/google-services.json` exists and belongs to a Firebase Android app using package name `edu.sibau.lostandfound`. Rebuild the project after replacing the file.

### Permission denied errors

If the app shows `PERMISSION_DENIED: Missing or insufficient permissions`:

1. Confirm the user is logged in.
2. Publish the Firestore rules from `firebase/firestore.rules`.
3. Publish the Storage rules from `firebase/storage.rules`.
4. Confirm Firestore contains a `users/{userId}` document for the logged-in user.
5. For admin screens, confirm the user's Firestore document has `"role": "admin"`.

### Posts are missing from Home or Search

Only active and approved public posts are shown in the main feeds. A user's own pending or hidden posts can still appear in My Posts where applicable.

## Development Notes

- The app uses simple repository classes and ViewModels instead of a full dependency injection framework.
- Firebase is initialized in `MainActivity` through `FirebaseService`.
- Navigation routes are defined in `ui/navigation/Routes.kt`.
- Common filtering logic lives in `utils/ItemFilterUtils.kt`.
- Possible lost/found matching logic lives in `utils/MatchUtils.kt`.

## License

No license file is currently included. Add a license before publishing the repository publicly if you want others to reuse, modify, or distribute this project.

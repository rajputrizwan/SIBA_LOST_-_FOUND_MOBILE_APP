# SIBAU Lost & Found

Android app for Sukkur IBA University lost and found posts. It is built with Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM, Firebase Authentication, Firestore, Firebase Storage, Coil, and coroutines.

## Current Features

- Register, log in, log out, and reset password with `@iba-suk.edu.pk` email validation.
- Create lost or found item posts with category, location, date, contact number, and optional image upload.
- Browse active posts on the home screen.
- Search and filter by keyword, type, category, location, and status.
- View item details, contact poster by phone, save posts, report suspicious posts, and mark owned posts as resolved.
- Manage personal posts from My Posts.
- View saved posts per user.
- Edit profile details.
- Admin dashboard with post statistics, approval toggles, deletes, and reported post management.
- Possible match suggestions between lost and found posts based on category, location, date, and keywords.

## Firebase Setup

1. Create a Firebase project named `LostAndFoundSIBAU`.
2. Add an Android app with package name `edu.sibau.lostandfound`.
3. Download `google-services.json`.
4. Place it at `app/google-services.json`.
5. Enable Email/Password in Firebase Authentication.
6. Create Firestore Database.
7. Enable Firebase Storage.
8. Publish the rules in `firebase/firestore.rules` and `firebase/storage.rules`.

The app compiles without `google-services.json`; Firebase calls show a setup message until the real file is added and the app is rebuilt.

## Build

On this machine, Gradle needs Android Studio's bundled JDK:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:assembleDebug
```

Run unit tests:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:testDebugUnitTest
```

## Admin User

Admin access is controlled by the Firestore user document:

```json
{
  "role": "admin"
}
```

After registering a normal account, update that user's `users/{userId}` document in Firebase Console to set `role` to `admin`.

## Permission Denied Fixes

If the app shows `PERMISSION_DENIED: Missing or insufficient permissions`:

1. Make sure the user is logged in before opening Home, My Posts, Saved Items, or Admin screens.
2. In Firebase Console, publish the rules from `firebase/firestore.rules`.
3. In Firebase Console, publish the rules from `firebase/storage.rules`.
4. Confirm Firestore has a `users/{userId}` document for the logged-in user.
5. For admin screens, set that user document's `role` field to `admin`.

Normal users only see approved public posts on Home/Search. Their own pending posts appear in My Posts.

# AuraStore ✨

A premium, ultra-smooth **frosted-glass (glassmorphism) Android App Store** built with **Kotlin + Jetpack Compose + Material 3**, powered by **Firebase Auth (Google Sign-In)**, **Cloud Firestore**, and **Google Drive REST API v3** — where **every APK upload and download happens 100% inside the app** (zero browser redirects).

---

## Key Features

- **Glassmorphic Adaptive UI:** Animated midnight aurora backdrop, translucent frosted cards with specular borders, spring-animated floating pill navigation bar, edge-to-edge layout responsive across Android phones & tablets (Android 8.0–16).
- **Play Store-Style Experience:**
  - Swipeable **Featured Hero Carousel** with badges, rating, size, and one-tap **Get / Open / Update** pill.
  - Category filter chips, instant search bar, category grid, Top Charts ranking list.
  - Full-screen **App Details Page** with screenshots carousel, stats strip, changelog, package info, and live inline progress bar.
  - **My Library Tab** tracking installed versions vs store updates and cached APK storage cleanup.
- **100% In-App Downloads (No External Browser):**
  - Streams APKs straight from Google Drive inside OkHttp with live **progress bar, MB downloaded, speed (MB/s), and Cancel button**.
  - Handles Google Drive's large-file virus-scan confirmation HTML/cookie flow internally.
  - Validates APK ZIP magic bytes before launching Android's native `FileProvider` package installer.
- **Google Sign-In via Firebase + Invisible Admin Panel:**
  - Only **`Johnny18boyfck@gmail.com`** sees the **Admin** tab and controls. For every other email, the Admin tab and badges are completely invisible.
  - Server-side protection included in [`firestore.rules`](firestore.rules) checking `request.auth.token.email.lower() == 'johnny18boyfck@gmail.com'`.
- **Admin Studio (100% In-App Google Drive Upload):**
  - Pick any `.apk` right from your phone using the Android file picker.
  - **Auto-parses APK metadata** on-device (`PackageManager.getPackageArchiveInfo()`): App Name, Package Name, Version Name/Code, Min SDK, Size, and embedded icon preview.
  - Optionally pick a custom icon image.
  - **Resumable direct upload** to your Google Drive folder (`AuraStore_APKs`) with live progress %, speed, and cancel button.
  - Automatically sets Drive reader permission (`anyone`) so all AuraStore users can download directly in-app.
  - Manage hosted apps: Feature/Unfeature, Publish/Hide, Delete (with optional Drive file deletion).
  - Also supports pasting an existing Drive share link or File ID.

---

## Automatic APK Download (GitHub Actions)

Every push to `main` automatically builds an installable debug APK via [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):
1. Open the **Actions** tab on GitHub.
2. Click the latest **Build Android APK** workflow run.
3. Download **`AuraStore-debug-apk`** artifact, unzip, and install `app-debug.apk` on your Android phone.

> **Preview Mode:** If `app/google-services.json` is not added yet, the app still builds and launches smoothly in **Preview Mode** so you can explore the full glassy UI right away. Once you connect Firebase (steps below), live Google Sign-In, Firestore sync, and Google Drive uploads activate automatically!

---

## One-Time Setup: Firebase + Google Drive API

### 1. Create a Firebase Project & Add Android App
1. Go to [Firebase Console](https://console.firebase.google.com/) → **Create a project**.
2. Add an **Android app** with package name: **`com.devxman.aurastore`**.
3. Add your **SHA-1 fingerprint** (required for Google Sign-In!):
   - For debug builds, run:
     ```bash
     ./gradlew signingReport
     ```
   - Copy the `SHA1` under `Variant: debug` and paste it in Firebase Project Settings → Your Android App → **Add fingerprint**.
4. Download **`google-services.json`** and either:
   - Place it at `app/google-services.json` (for local builds), **OR**
   - Add its full JSON content as a GitHub Repository Secret named **`GOOGLE_SERVICES_JSON`** (recommended for public repos so your Actions builds stay wired automatically!).

### 2. Enable Google Sign-In
- Firebase Console → **Authentication** → **Sign-in method** → Enable **Google** → choose your support email → Save.

### 3. Enable Cloud Firestore & Security Rules
1. Firebase Console → **Firestore Database** → **Create database** (production mode).
2. Open **Rules** tab and paste the contents of [`firestore.rules`](firestore.rules) → **Publish**.

This guarantees **only `Johnny18boyfck@gmail.com`** can create, edit, hide, or delete apps.

### 4. Enable Google Drive API (for Admin In-App APK Uploads)
1. Go to [Google Cloud Console](https://console.cloud.google.com/) and select the **same project** created by Firebase.
2. Navigate to **APIs & Services** → **Library** → search **Google Drive API** → click **Enable**.
3. Navigate to **OAuth consent screen**:
   - Ensure the scope `https://www.googleapis.com/auth/drive.file` is added (it is non-sensitive and lets AuraStore access only the APK files/folder it creates!).
   - If the app is in Testing mode, add **`Johnny18boyfck@gmail.com`** under **Test users**.

That's it! Sign in inside AuraStore with `Johnny18boyfck@gmail.com`, open the **Admin** tab, tap **Link** next to Google Drive, pick an APK, and publish!

---

## Project Structure

```
app/src/main/java/com/devxman/aurastore/
├── data/
│   ├── AdminConfig.kt               # Admin email allowlist & Drive scope
│   ├── apk/ApkMetadataParser.kt     # On-device APK manifest & icon reader
│   ├── auth/AuthRepository.kt       # Firebase Google Sign-In + Drive OAuth tokens
│   ├── download/ApkDownloadManager.kt # In-app OkHttp Drive downloader + confirm bypass
│   ├── drive/GoogleDriveRepository.kt # In-app resumable Drive uploader & folder manager
│   ├── install/ApkInstaller.kt      # FileProvider native APK installer
│   ├── model/Models.kt              # Domain models & byte/speed formatters
│   └── store/AppCatalogRepository.kt # Firestore real-time catalog + preview fallback
├── ui/
│   ├── theme/                       # Obsidian aurora colors, typography, Material 3 theme
│   ├── components/                  # Frosted glass cards, pills, buttons, animated aurora
│   ├── screens/                     # Auth, Home, Search, Library, Detail, Admin, Profile
│   └── AuraStoreRoot.kt             # Floating glass bottom nav + strict admin route guard
└── viewmodel/MainViewModel.kt       # Orchestrates Auth, Drive, Catalog & transfers
```

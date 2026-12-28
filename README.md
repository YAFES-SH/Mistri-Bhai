<div align="center">

<img src="docs/assets/logo.png" alt="Mistri Bhai Logo" width="116" height="116" />

# Mistri Bhai (মিস্ত্রি ভাই)

**Find trusted local workers across Bangladesh — privacy-first, bilingual, and free.**

[![Latest Release](https://img.shields.io/github/v/release/Yafesh-sh/mistri-bhai?include_prereleases&label=Release&color=00694A)](https://github.com/Yafesh-sh/mistri-bhai/releases/latest)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20Spark%20(Free)-FFCA28?logo=firebase&logoColor=black)](https://firebase.google.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-00694A.svg)](LICENSE)

<br />

[**Download Latest APK →**](https://github.com/Yafesh-sh/mistri-bhai/releases/latest) · [**Report a Bug**](https://github.com/Yafesh-sh/mistri-bhai/issues/new?template=bug_report.md) · [**Request a Feature**](https://github.com/Yafesh-sh/mistri-bhai/issues/new?template=feature_request.md)

</div>

---

## Overview

**Mistri Bhai (মিস্ত্রি ভাই)** is an open-source native Android app that connects homeowners and businesses across all of Bangladesh with local skilled tradespeople — including electricians, plumbers, carpenters, AC/fridge technicians, painters, cleaners, gas stove mechanics, and locksmiths.

Built with **privacy-by-design** and **zero cost infrastructure**, Mistri Bhai runs entirely on Firebase's free Spark tier (Firestore + Google Sign-In) with **no GPS tracking, no NID collection, no SMS OTP costs, and no intrusive device permissions**.

---

## Download (Android APK)

Android users can install Mistri Bhai directly from the [**GitHub Releases**](https://github.com/Yafesh-sh/mistri-bhai/releases/latest) page (requires **Android 7.0+ / API 24+**):

1. Open [**Releases → Latest**](https://github.com/Yafesh-sh/mistri-bhai/releases/latest).
2. Under **Assets**, download **`MistriBhai-<version>.apk`** (or the debug preview APK if release signing is not yet configured).
3. Open the downloaded `.apk` file on your phone and allow *Install unknown apps* if prompted.

Each release also includes integrity verification files matching industry-standard open-source releases:
- `MistriBhai-<version>.apk.sha256`
- `SHA256SUMS-<version>.txt`
- `Source code (zip)` & `Source code (tar.gz)`

```bash
# Optional: verify the downloaded APK checksum
sha256sum -c MistriBhai-<version>.apk.sha256
```

---

## Key Features

- **Privacy-First by Design**
  - **Zero GPS / Location Permissions** — Users manually pick their area from all 8 divisions, 64 districts, and 500+ upazilas/thanas across Bangladesh.
  - **Zero NID / Sensitive PII** — No government ID uploads or contacts access required.
  - **Zero Broad Storage Permissions** — Uses Android's zero-permission Photo Picker (`PickVisualMedia`) with automatic client-side JPEG compression (max 400px, <150 KB).
  - **Zero Call Permissions** — Opens the native dialer (`ACTION_DIAL`) and WhatsApp (`https://wa.me/`) directly.
- **Bilingual (Bangla & English) + Banglish Search**
  - Instant in-app toggle between **বাংলা** and **English** with bundled local fonts (*Baloo Da 2*, *Hind Siliguri*, and *Poppins*).
  - Search workers and locations seamlessly in **Bangla**, **English**, or **Banglish** (e.g., `"mirpur"`, `"মিরপুর"`, `"elaktrisian"`, `"plumber"`).
- **Smooth Material 3 Expressive Light UI**
  - Clean high-contrast light canvas optimized for readability and older Android devices (Android 7.0+ / API 24+).
  - Persistent GPU-accelerated tab layers locked to a floating rounded bottom navigation bar for silky, flicker-free switching.
- **Complete Marketplace Workflows**
  - **Google Sign-In via Credential Manager** (no anonymous auth, no passwords, no SMS fees).
  - **Demo Preview Mode** for exploring the app before signing in.
  - **Worker Profile Studio** — Create/edit listings, toggle *"Available Today"*, upload/replace/remove photos, and track approval status.
  - **Verified Reviews & Abuse Reports** — One review per user per approved worker (no self-reviews) plus structured profile reporting.
  - **In-App & Real-Time Device Notifications** — Live bell icon with unread badge, inbox sheet, Android 13+ runtime permission support, and alerts for approvals, reviews, feedback updates, and new workers in your area (100% free — no paid Cloud Functions required).
  - **Report Bug & Feature Suggestions** — Built-in feedback form in the Profile tab with an admin triage queue.
  - **Admin Moderation Panel** — Role-restricted approval/suspension queue and feedback inbox enforced at the Firestore security rules layer.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin |
| UI Framework | Jetpack Compose, Material 3, Custom Local Typography |
| Architecture | MVVM + Repository Pattern (`StateFlow`, Coroutines, Flow) |
| Auth | Firebase Authentication + Jetpack Credential Manager (Google Sign-In) |
| Database | Cloud Firestore (named database, strict zero-trust security rules) |
| Local Preferences | Jetpack DataStore (language, selected area, onboarding, alerts toggle) |
| Image Loading | Coil Compose + client-side JPEG Base64 compression |
| Testing | `@firebase/rules-unit-testing` + `node:test` (Firestore Rules Emulator) |

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt               # Edge-to-edge host, auth/onboarding flow, GPU tab pager
├── data/
│   ├── auth/                     # Credential Manager Google Sign-In helpers
│   ├── firebase/                 # MistriRepository & structured Firestore error handler
│   ├── local/                    # DataStore preferences store
│   └── model/                    # Models, Bangladesh 3-level location catalog, demo catalog
├── localization/                 # Zero-allocation BN/EN string tables & Bangla digit helpers
├── ui/
│   ├── MistriViewModel.kt        # Reactive StateFlow state, filtering, mutations
│   ├── components/               # FloatingBottomBar, MistriWordmark, WorkerCard, dialogs & sheets
│   ├── screens/                  # AuthWelcome, Home, WorkersList, WorkerDetail, WorkerForm, Account
│   └── theme/                    # Material 3 light color scheme, typography, shapes
└── util/                         # BanglishSearch, ImageCompressor, ContactIntents, AppNotificationHelper
firestore.rules                   # Zero-trust Firestore security rules
firestore.test.js                 # Automated emulator tests for all collections & auth boundaries
firebase-blueprint.json           # Data schema blueprint
```

---

## Security & Privacy Model

Firestore access is locked down with a global default-deny policy in [`firestore.rules`](firestore.rules):

- **Authentication Required:** Unauthenticated users cannot read or write any Firestore collection.
- **Role-Based Moderation:** New worker profiles always start as `pending`. Only verified admins can approve, suspend, or resolve feedback.
- **Ownership Isolation:** Users can edit only their own profile, worker listing, reviews, and notifications.
- **No Self-Reviews or Spam:** Deterministic review IDs (`{workerId}_{reviewerUid}`) enforce one review per user per approved worker, and cross-user notifications validate real document ownership/review existence before creation.
- **Server Timestamps & Schema Validation:** Every write enforces exact allowed keys, strict field types/lengths, Bangladesh mobile regex validation (`01[3-9]XXXXXXXX`), and `FieldValue.serverTimestamp()`.

---

## Getting Started

### Prerequisites

- Android Studio (latest stable) with JDK 11+
- Android SDK 37 (minSdk 24)
- A free [Firebase](https://console.firebase.google.com) project (Spark plan) with:
  - **Authentication → Sign-in method → Google** enabled
  - **Cloud Firestore** database created
  - Your debug/release **SHA-1 & SHA-256** fingerprints registered
- Node.js 20+ *(optional, for running Firestore security rules tests)*

### Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/Yafesh-sh/mistri-bhai.git
   cd mistri-bhai
   ```
2. **Connect your Firebase project**
   - Place your `google-services.json` inside `app/`.
   - Ensure `app/src/main/res/values/firebase_applet_config.xml` (or `firestore_database_id` string resource) points to your Firestore database ID.
   - Update `MistriCatalog.ADMIN_EMAIL` and the admin email check in `firestore.rules` to your own verified admin Gmail address.
3. **Deploy Firestore rules**
   ```bash
   firebase deploy --only firestore:rules
   ```
4. **Run automated Firestore security rules tests**
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
5. **Build & run the app**
   ```bash
   ./gradlew assembleDebug
   ```

### Publishing a Release (GitHub Actions — Free)

This repository includes an automated release workflow at [`.github/workflows/release.yml`](.github/workflows/release.yml) that builds the APK, generates `.sha256` and `SHA256SUMS-<version>.txt`, and publishes them straight to **GitHub Releases**:

1. Push your changes to GitHub.
2. Go to the **Actions** tab → **Build & Publish APK Release** → **Run workflow** (e.g. tag `v1.0.0`) — or push a git tag starting with `v*` (`git tag v1.0.0 && git push origin v1.0.0`).
3. *(Recommended for production Google Sign-In)* Add these GitHub **Repository Secrets** so the workflow signs a real release APK with alias `upload`:
   - `RELEASE_KEYSTORE_BASE64` (base64-encoded `.jks` keystore)
   - `KEYSTORE_PASSWORD`
   - `KEY_PASSWORD`
   And register that keystore's **SHA-1** fingerprint in your Firebase project.

---

## Roadmap

- [ ] Saved / favorite workers list
- [ ] Optional verified work portfolio photos
- [ ] Play Store release checklist & accessibility audit
- [ ] Expanded rural union/bazaar search aliases

---

## Contributing

Contributions, translations, location fixes, and UI improvements are warmly welcome! Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) before opening a pull request.

## Security

If you discover a security vulnerability, please review [`SECURITY.md`](SECURITY.md) instead of opening a public issue.

## License

This project is licensed under the **MIT License** — see [`LICENSE`](LICENSE) for details.

---

<div align="center">
Made with care for communities across Bangladesh 🇧🇩
</div>

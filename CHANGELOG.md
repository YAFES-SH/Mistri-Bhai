# Changelog

All notable changes to **Mistri Bhai (মিস্ত্রি ভাই)** are documented in this file.

## [1.0.2] - 2026-12-29

### Added
- **In-app APK updater** with live download progress bar (percentage, MB progress, cancel & retry) and direct Android installer launch without opening the browser.
- **Share button** at the top of the Profile tab to share the latest release download link.
- **Automatic release versioning** in GitHub Actions so every release tag stamps the matching `versionName` and strictly increasing `versionCode` into the APK.

### Fixed & Improved
- Fixed installed APK version staying at `v1.0.1` instead of updating to match the release tag.
- Boosted contrast on the **Settings** card in the Profile tab with bilingual subtitle (`ভাষা, অ্যাপ সম্পর্কে ও বাগ রিপোর্ট` / `Language, about & bug report`).
- Stripped raw Markdown `#` and `*` symbols from in-app update release notes and placed real release changes at the top of the release page.
- Removed language toggle pills from all tabs so app language is managed cleanly in **Settings**.
- Removed duplicate Report Bug card from the Profile tab (available inside Settings), removed `(build N)` suffix, and replaced the Settings header icon with the Mistri Bhai app icon.

## [1.0.1] - 2026-12-28

### Added
- **Settings** panel in the Profile tab with live **GitHub Releases update checker**, dynamic version display (`v1.0.1`), language & notification toggles, **About Mistri Bhai** dialog, source code & release history links, and quick **Report Bug** shortcut.
- **Example / Demo Guide** sheet and helpful input placeholders inside the worker posting form.
- Always-visible **`+880`** country code prefix on Phone and WhatsApp inputs (automatically normalizes pasted numbers and saves standard 11-digit BD format).
- Faceless vector craftsman placeholder avatar (`img_mistri_avatar_placeholder`) when a worker has no uploaded photo.

### Fixed & Improved
- Fixed Google Sign-In profile picture syncing from Credential Manager (`profilePictureUri`) onto Firebase Auth with `providerData` fallback, `reload()` refresh, and high-res HTTPS loading.
- Switched typography to multi-weight system SansSerif (**Noto Sans Bengali + Roboto**) so worker names and headings display true bold contrast.
- Wrapped Visit charge, Experience, and Rating into three equal centered rounded cards and added rounded pill backgrounds for worker trade/location lines.
- Replaced public **"Approved / অনুমোদিত"** badge and checkmark tick marks with clean star **Rating** badges.

## [1.0.0] - 2026-12-28

### Added
- Bilingual (**বাংলা** & **English**) Material 3 Expressive light-mode Android app with bundled local fonts (*Baloo Da 2*, *Hind Siliguri*, *Poppins*).
- Privacy-first Bangladesh location catalog covering all 8 divisions, 64 districts, and 500+ upazilas/thanas — **zero GPS** permissions required.
- Banglish-friendly search across worker names, trades, and areas.
- Google Sign-In via Jetpack Credential Manager + Demo Preview mode.
- Worker Profile Studio with availability toggle, Android Photo Picker uploads (client-side JPEG compression), and moderation status tracking.
- Verified reviews (one per user per approved worker, no self-reviews) and structured profile reporting.
- Free real-time notification system (Firestore inbox, unread bell badge, `NotificationsSheet`, Android 13+ runtime permission support, area alerts, and mute toggle).
- **Report Bug / Suggest Feature** dialog in Profile tab with admin triage queue.
- Strict zero-trust `firestore.rules` with automated emulator tests (`firestore.test.js`).
- Automated GitHub Actions APK release workflow with SHA-256 verification assets.

# Changelog

All notable changes to **Mistri Bhai (মিস্ত্রি ভাই)** are documented in this file.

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

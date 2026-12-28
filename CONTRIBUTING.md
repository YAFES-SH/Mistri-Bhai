# Contributing to Mistri Bhai (মিস্ত্রি ভাই)

Thank you for helping improve **Mistri Bhai** for communities across Bangladesh!

## Ways to Contribute

- **Report bugs** or **suggest features** using the GitHub Issue templates (or the built-in **Report Bug** button inside the app).
- **Improve locations & Banglish search aliases** in `app/src/main/java/com/example/data/model/`.
- **Enhance UI, accessibility, and Bangla/English copy** in `app/src/main/java/com/example/localization/AppStrings.kt`.
- **Strengthen security & tests** in `firestore.rules` and `firestore.test.js`.

## Pull Request Workflow

1. Fork this repository and create a new branch from `main`:
   ```bash
   git checkout -b feat/your-improvement
   ```
2. Follow the project conventions:
   - Keep **zero GPS/location permissions**, **zero NID collection**, and **zero broad storage permissions**.
   - Keep all user-facing strings bilingual (**Bangla & English**) in `AppStrings.kt`.
   - Maintain **48.dp minimum touch targets** and high-contrast light-mode colors from `MaterialTheme.colorScheme`.
   - Use **Kotlin + Jetpack Compose** with `ViewModel` + `StateFlow`.
   - Never commit API keys, `local.properties`, `.env`, or `debug.keystore`.
3. Verify your changes before opening a PR:
   - Compile check: `./gradlew :app:compileDebugKotlin`
   - If you modified `firestore.rules`: run `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
4. Open a Pull Request describing **what changed**, **why**, and **screenshots/video** for any UI updates.

## Code of Conduct

Be kind, respectful, and constructive. Help keep Mistri Bhai welcoming for developers and users of all experience levels.

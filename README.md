# Omar AI Keyboard

A native Android Input Method Editor (IME) starter implementation built with Kotlin. It includes a real `InputMethodService`, an in-keyboard AI result preview, explicit Apply behavior, Gemini text operations, DeepL translation, basic script/language detection, Android Keystore-backed API-key encryption, and a Compose settings screen.

## Project identity

- Application ID: `com.omarcharaf.aikeyboard`
- Namespace: `com.omarcharaf.aikeyboard`
- Version: `1.0.0` (versionCode 1)
- Minimum Android: API 26
- Compile/target SDK: 36

## Build

Open this folder in a current Android Studio installation with Android SDK 36 and JDK 17 installed. Allow Android Studio to sync the Gradle project, then run:

```bash
./gradlew clean
./gradlew assembleRelease
```

The release output will be:

```text
app/build/outputs/apk/release/app-release.apk
```

For command-line builds, install Gradle 8.13 or a compatible version and generate the wrapper from the project root with `gradle wrapper --gradle-version 8.13`. Then use the commands above.

The release build has no release signing configuration yet, so Gradle will produce an unsigned release APK until you add a signing keystore. Do not distribute it as a production release until you configure and protect your own signing keystore. Never commit that keystore or its passwords.

## First launch

1. Install the APK.
2. Open Android Settings, System, Keyboard, On-screen keyboard, Manage keyboards. The exact menu labels vary by device.
3. Enable Omar AI Keyboard and select it as the active keyboard.
4. Open the app and add your own Gemini and DeepL API keys.
5. Set a Gemini model ID supported by your API key. The initial value is `gemini-2.5-flash` and is editable.

## Implemented in this source snapshot

- Native IME registration and keyboard surface.
- Basic QWERTY, Arabic, French, Spanish, German, numbers, and symbols layouts.
- Shift, backspace, space, enter, language cycling, and a small emoji row.
- Gemini grammar correction and selected writing operations.
- DeepL Free API translation with target-language selection and source-language heuristic.
- AI result preview and explicit Apply action in the keyboard.
- AI actions blocked for common password input variations.
- API keys encrypted using an AES/GCM key held in Android Keystore.
- System light/dark palette selection.
- Clipboard paste on explicit user action.

## Current limitations

This is an initial implementation, not a fully validated Gboard replacement. It has not been built or tested on a device in the current environment. The environment used to create this project has Java 21 but no Android SDK, no Gradle installation, and no network/DNS access to install the Android build tools. Therefore no APK has been generated or verified here.

The following requested features remain incomplete: next-word prediction and a personal dictionary, full autocorrection, mixed-language token-level detection, clipboard history/pinning, theme editor and live preview, keyboard resizing controls, long-press alternate characters, complete accessibility/landscape QA, API-key validation, translation history, request cancellation UI, and robust cursor/selection handling across all third-party editors. The haptic/sound preferences are not exposed as working controls. Do not treat this snapshot as production-ready until these items are implemented and the test matrix is completed.

## Privacy

Normal key presses are committed locally through Android's input connection. AI requests occur only after a user taps an AI action. Password fields suppress AI actions. Clipboard content is read only after the user taps Paste. Gemini and DeepL receive the text submitted for the requested operation. Review each provider's terms and privacy policy before use.

## Build from a phone with GitHub Actions

This repository includes `.github/workflows/android-release.yml`. After uploading the project to a GitHub repository, open the repository's Actions tab and run `Build Android Release APK` (or let it run after a push). When the run finishes successfully, open the run, scroll to Artifacts, and download `Omar-AI-Keyboard-release`. Extract the ZIP to get `app-release.apk`.

Important signing note: this first-install workflow uses Android's debug signing key so the generated release-variant APK is installable without asking a beginner to manage secrets. It is suitable for testing only. GitHub-hosted runners generate their own debug key, so later builds might not install as updates over an earlier build. A permanent public release needs a private release keystore stored securely in GitHub Actions secrets and a stable signing configuration. Never publish API keys or signing passwords in the repository.

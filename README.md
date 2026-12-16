# <img src="app/src/main/ic_launcher-playstore.png" alt="Tasbiha Logo" height="40" align="center"> Tasbiha: Offline Dhikr Counter

Offline digital tasbih Android app for counting daily dhikr, built with Kotlin and Jetpack Compose. Designed for one-handed use with Arabic dhikr presets, custom dhikr targets, daily history, adaptive tablet/landscape support, in-app language switching, and zero permissions.

Website: [tasbiha.asiradnan.com](https://tasbiha.asiradnan.com) · [Google Play](https://play.google.com/store/apps/details?id=com.asiradnan.tasbihcounter)

## Screenshots

<p align="center">
  <img src="screenshots%20and%20media/phone/light_light_right.png" alt="Right-Hand Mode (Light)" width="210" />
  <img src="screenshots%20and%20media/phone/light_light_left.png" alt="Left-Hand Mode (Light)" width="210" />
  <img src="screenshots%20and%20media/phone/dark_dark_right.png" alt="Dark Mode" width="210" />
</p>

## Key Features

- **One-tap counting & undoable reset:** Large primary increment button, decrement control, and Reset Counter with an instant Undo Snackbar.
- **Built-in & custom dhikr presets:** General, SubhanAllah, Alhamdulillah, and AllahuAkbar (with Arabic script, per-dhikr saved counts, and round tracking), plus unlimited custom dhikr presets with configurable targets (`33 / 34 / 99 / 100 / custom / no limit`).
- **Daily & lifetime history:** Track today's total, lifetime count, and recent daily activity completely offline.
- **Left-hand & right-hand modes (portrait & landscape):** Mirrors both button order and landscape two-pane layout for comfortable single-handed use on phones, foldables, and tablets.
- **Tactile & mosque-safe audio feedback:** Toggleable haptic feedback, milestone notification chime that respects Silent/Vibrate mode, volume-key counting, keep-screen-on toggle, and System / Light / Dark themes.
- **Multilingual & RTL ready:** Localized in English, Arabic, Bengali, Indonesian, Urdu, Turkish, and Malay with both in-app language switching and Android per-app language support.
- **100% offline & zero permissions:** No internet, analytics, ads, or dangerous permissions.

## Engineering Highlights

- **Persistence & UDF architecture:** `TasbihViewModel` + Jetpack `DataStore Preferences` with serialized persistence queue, per-dhikr count isolation, and automatic cloud/device backup rules.
- **2027 Android compliance:** `compileSdk 37` / `targetSdk 37`, verified 16 KB ELF-aligned native libraries, adaptive two-pane large-screen/landscape layout, edge-to-edge system bar contrast synchronization, SplashScreen API, and vector + Material You `<monochrome>` adaptive icons derived from `logo.svg`.
- **Build & verification:** R8 minification, resource shrinking, full native debug symbols, zero `material-icons-extended` bloat, unit & Compose UI tests, and GitHub Actions CI.

## Tech Stack

- **Language:** Kotlin (`2.5.0`)
- **UI:** Jetpack Compose (`BOM 2026.12.00`), Material 3
- **Persistence:** Jetpack DataStore Preferences (`1.3.0`)
- **SDK:** `minSdk 29` · `targetSdk 37`
- **Build:** Gradle (Kotlin DSL, AGP `9.5.3`), R8

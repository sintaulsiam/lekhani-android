# Lekhani for Android (লেখনী অ্যান্ড্রয়েড)

A fast, offline, privacy-first Bengali keyboard for Android built with Kotlin and Rust.

<p align="center">
  <img src="docs/screenshots/keyboard_probaho.png" alt="Lekhani Probaho Layout" width="600" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android_10+-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Languages-Rust_%7C_Kotlin-orange?style=flat-square&logo=rust&logoColor=white" alt="Rust & Kotlin" />
  <img src="https://img.shields.io/badge/Privacy-100%25_Offline-00E5FF?style=flat-square&logo=shield&logoColor=white" alt="100% Offline" />
  <img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square" alt="GPL 3.0" />
</p>

---

## Overview

Lekhani Android provides a responsive, privacy-respecting Bengali typing experience on mobile devices. Text processing, phonetic transliteration, candidate generation, and layout mapping are powered by upstream Rust engines (`lekhani-core`, `lekhani-parser`, `lekhani-ai`) compiled to native libraries via Mozilla UniFFI.

### Key Highlights

- **Zero Network Permissions**: The app does not request `android.permission.INTERNET`. Keystrokes, clipboard snippets, and user dictionary data never leave the device.
- **Native Rust Engine**: Transliteration runs through `lekhani-parser` and `lekhani-core` directly in compiled native code with low latency and zero garbage collection overhead on the typing path.
- **Hardware Canvas Rendering**: `KeyboardCanvasView` draws keys directly on a hardware-accelerated canvas, keeping touch response instantaneous.
- **Bilingual & Multi-Layout**: Switch between phonetic transliteration, ergonomic layouts, fixed BBS standards, and English QWERTY on the fly.
- **Offline Intelligence**: Local N-gram prediction and contextual homophone disambiguation running completely on-device.

### 📖 Master Technical Specification
For the authoritative engineering contract, including the **IME Finite-State Machine**, the **Keystroke & Gesture Arbitration Truth Table**, the **Candidate Strip Multi-Track Architecture**, and the **Autonomous Learner Privacy Rules**, consult **[SPECIFICATION.md](SPECIFICATION.md)**.

---

## Keyboard Layouts

<p align="center">
  <img src="docs/screenshots/keyboard_probaho.png" width="48%" alt="Lekhani Probaho Layout" />
  &nbsp;
  <img src="docs/screenshots/keyboard_avro.png" width="48%" alt="Avro Phonetic Layout" />
</p>
<p align="center">
  <img src="docs/screenshots/keyboard_probhat.png" width="48%" alt="Probhat Layout" />
  &nbsp;
  <img src="docs/screenshots/keyboard_english.png" width="48%" alt="English QWERTY Layout" />
</p>

- **Lekhani প্রবাহ (Flow)**: Custom two-thumb mobile layout designed for Bengali letter frequencies, separating vowels on the left thumb and consonants on the right thumb. See [LAYOUT_PROBAHO.md](LAYOUT_PROBAHO.md).
- **Lekhani Phonetic (LPS v2)**: Zero-case smart phonetic layout with letter disambiguation chips (`ত/ট/ৎ`, `দ/ড`, `ন/ণ`, `চ/ছ`), compressed shortcuts (`c`/`ch`→`চ/ছ`, `x`→`ক্ষ/ক্স`, `q`→`ক/জ্ঞ`), consonant-skeleton shorthand (`kmn`→`কেমন`, `tmi`→`তুমি`, `bgl`→`বাংলা`), automatic nasal assimilation, bilingual clitics, and dedicated `LpsPhoneticSettingsDialog`.
- **Avro Phonetic**: Standard English-to-Bengali phonetic transliteration matching classic Avro muscle memory.
- **জাতীয় (National)**: Official Bangladesh standard fixed layout with full Shift/AltGr layer support.
- **প্রভাত (Probhat)**: Classic fixed Bengali layout standard with dedicated dead-key combinations.
- **English (QWERTY)**: Alphanumeric layer for seamless bilingual typing and password entry.

---

## Themes & Customization

<p align="center">
  <img src="docs/screenshots/keyboard_oled.png" width="31%" alt="OLED Pure Black Theme" />
  &nbsp;
  <img src="docs/screenshots/keyboard_chroma.png" width="31%" alt="RGB Chroma Dynamic Theme" />
  &nbsp;
  <img src="docs/screenshots/keyboard_teal.png" width="31%" alt="Cyber Teal Theme" />
</p>

<p align="center">
  <img src="docs/screenshots/settings_themes.png" width="31%" alt="Theme Studio" />
  &nbsp;
  <img src="docs/screenshots/feature_tool_vault.png" width="31%" alt="Tool Vault" />
  &nbsp;
  <img src="docs/screenshots/settings_clipboard.png" width="31%" alt="Clipboard Vault" />
</p>

- **Theme Studio & Dynamic Chroma**: 33 curated presets across 5 aesthetic categories, 11 real-time 120 FPS chromatic wave themes, custom wallpaper backgrounds, and full user theme creation.
- **Tool Vault**: Quick-access popup sheet for keyboard height resizing, one-handed mode, floating window, split keyboard, and toolbar icon customization.
- **Clipboard Vault**: Local, ephemeral clipboard manager with pin support and configurable auto-clear retention.
- **Text Editor / D-Pad**: Dedicated cursor control panel with character/word navigation, text selection toggle, and clipboard actions.

---

## Settings & Privacy

<p align="center">
  <img src="docs/screenshots/settings_layouts.png" width="48%" alt="Layout Settings" />
  &nbsp;
  <img src="docs/screenshots/settings_about.png" width="48%" alt="About & Privacy" />
</p>

---

## Technical Architecture

```
┌────────────────────────────────────────────────────────┐
│     Android Native Layer (Kotlin 2.0)                  │
│  - LekhaniInputMethodService (IME Lifecycle)           │
│  - KeyboardCanvasView (Hardware Canvas Drawing)        │
│  - CandidateStripView (Jetpack Compose)                │
│  - Settings & Theme Studio                             │
└──────────────────────────▲─────────────────────────────┘
                           │ UniFFI Auto-Generated Bindings
┌──────────────────────────▼─────────────────────────────┐
│     Native FFI Bridge (Rust / cargo-ndk)               │
│  - crates/lekhani-android (C-ABI / JNI Bridge)         │
│  - AndroidLekhaniSession                               │
└──────────────────────────▲─────────────────────────────┘
                           │ Rust Dependencies
┌──────────────────────────▼─────────────────────────────┐
│     Upstream Engine Crates (Pure Rust)                 │
│  - lekhani-core: Headless IME state machine            │
│  - lekhani-parser: Avro Trie grammar engine            │
│  - lekhani-ai: Local N-gram scorer & ranker            │
└────────────────────────────────────────────────────────┘
```

For detailed component documentation, memory budgets, and threading architecture, see [ARCHITECTURE.md](ARCHITECTURE.md).

---

## Building from Source

### Prerequisites
- **JDK**: OpenJDK 17 or 21
- **Android SDK & NDK**: API 34+ and NDK r25+ (`$ANDROID_NDK_HOME`)
- **Rust**: 1.78+ with `cargo-ndk` (`cargo install cargo-ndk`)

### 1. Build Rust Native Libraries
```bash
# Cross-compiles crates/lekhani-android for arm64-v8a, armeabi-v7a, and x86_64
./scripts/build_rust.sh
```

### 2. Build Android Debug APK
```bash
./gradlew assembleDebug
```

The APK will be generated at:
`android/app/build/outputs/apk/debug/app-debug.apk`

---

## Contributing

Contributions, bug reports, and suggestions are welcome. Please check [CONTRIBUTING.md](CONTRIBUTING.md) for code style, branch workflows, and PR guidelines.

---

## Author

- **Sintaul Mahdi Siam** ([@sintaulsiam](https://github.com/sintaulsiam))
- Email: [sintaulsiam@gmail.com](mailto:sintaulsiam@gmail.com)

---

## License

Licensed under GPL-3.0-or-later. © 2026 Sintaul Mahdi Siam.

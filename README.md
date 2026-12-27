# Lekhani for Android

Fast, offline Bengali keyboard for Android built with Kotlin, Jetpack Compose, and a Rust transliteration engine.

<p align="center">
  <img src="docs/screenshots/showcase_hero.png" alt="Lekhani Android" width="100%" />
</p>

## Why Lekhani

- **Rust engine on-device**: Phonetic parsing, dictionary lookup, ranking, and morphology run locally in native code via UniFFI (`lekhani-core`, `lekhani-parser`, `lekhani-ai`, `lekhani-neural`).
- **120 FPS hardware canvas**: `KeyboardCanvasView` renders directly onto a pre-allocated canvas with zero GC allocations in draw and touch hot paths.
- **Privacy-first by design**: Keystrokes, clipboard items, and learned words stay on your device. `android.permission.INTERNET` is used only for explicit, opt-in community suggestions (no device IDs, IPs, timestamps, or raw sentences) and optional static offline assets. Zero analytics or crash-reporting SDKs.
- **Compact-RAM aware**: Devices with ≤ 4.8 GB RAM automatically trim native caches and skip heavy pre-warming to avoid launch freezes.

## Themes

<p align="center">
  <img src="docs/screenshots/showcase_themes.png" alt="Lekhani Themes" width="100%" />
</p>

Includes **130+ curated presets** — from heritage textures like **Jamdani Muslin** and editorial **Sumi & Vermilion**, to industrial **Braun Studio**, **Blueprint Draft**, **Amber Phosphor**, **OLED Pure Black**, and live 120 FPS **Aurora Borealis** and **RGB Chroma Flow** themes. Customize colors, ripples, glass/artwork opacity, and global motion modes (`Auto` / `On` / `Off`) inside Theme Studio.

## Layouts

<p align="center">
  <img src="docs/screenshots/showcase_layouts.png" alt="Lekhani Layouts" width="100%" />
</p>

- **Lekhani Phonetic (LPS v2)**: Zero-case smart phonetic layout with tappable letter disambiguation chips (`ত/ট/ৎ`, `দ/ড`, `ন/ণ`, `চ/ছ`), consonant-skeleton shortcuts (`kmn` → `কেমন`, `tmi` → `তুমি`), automatic nasal assimilation, and smart prefix completions.
- **Lekhani প্রবাহ (Flow)**: Two-thumb ergonomic layout pairing vowels on the left thumb and consonants on the right. See [docs/LAYOUT_PROBAHO.md](docs/LAYOUT_PROBAHO.md).
- **Avro Phonetic**: Classic Avro transliteration rules.
- **জাতীয় (National)**: Official BBS fixed layout with Shift/AltGr layers.
- **প্রভাত (Probhat)**: Classic fixed Bengali layout with dead-key support.
- **Gboard Style**: Familiar fixed Bengali key mapping.
- **English (QWERTY)**: Bilingual alphanumeric typing with automatic password-field switching.

## App & Privacy Controls

- **Personal Dictionary & Typing Memory**: Separate views for `Observing`, `Learned`, `Overrides`, `Fixes`, and local-only `Pairs`, with category filters, inline search, promotion progress bars, and tap-to-explain rows.
- **Opt-In Improvements**: Review sanitized suggestions by category, inspect the exact syntax-highlighted JSON payload, and optionally send them to help improve the dictionary. Word pairs are excluded from `All` by default and never sent unless individually selected.
- **Clipboard Vault & Tool Vault**: Local pinned clipboard history with retention limits, plus quick toggles for resize, one-handed mode, floating keyboard, split layout, and D-pad cursor control.

## Building from source

### Prerequisites
- JDK 17 or 21
- Android SDK (API 34+) and NDK r25+
- Rust 1.78+ with `cargo-ndk` (`cargo install cargo-ndk`)

### Build
Gradle runs `cargoBuild` automatically for native Rust libraries (with up-to-date caching so Kotlin-only edits skip Cargo).

```bash
cd android
./gradlew :app:assembleDebug
```

Debug APK output: `android/app/build/outputs/apk/debug/app-universal-debug.apk`

Run tests:

```bash
# Rust
cargo test -p lekhani-android --lib

# Android unit tests
cd android && ./gradlew :app:testDebugUnitTest
```

## Repository structure

- `android/` — Kotlin IME service, Compose Settings, Theme Studio, Dictionary UI
- `crates/lekhani-android/` — Rust UniFFI/JNI bridge
- `cloudflare/` — Zero-telemetry opt-in suggestion Worker & D1 schema
- `data/` — Bundled app icons & UI SVGs
- `docs/` — [Architecture](docs/ARCHITECTURE.md), [Specification](docs/SPECIFICATION.md), [Features](docs/FEATURES.md), [Roadmap](docs/ROADMAP.md), [Probaho Layout](docs/LAYOUT_PROBAHO.md), [Model Format](docs/MODEL_FORMAT.md)
- `scripts/` — Perf audits, dataset validation, signing & testbench utilities

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for engineering standards, memory/latency budgets, and commit conventions.

## Related

- Website: [sintaulsiam.github.io/lekhani-web](https://sintaulsiam.github.io/lekhani-web/)
- Desktop (Linux & Windows): [sintaulsiam/lekhani](https://github.com/sintaulsiam/lekhani)
- Shared Rust engine: [sintaulsiam/lekhani-engine](https://github.com/sintaulsiam/lekhani-engine)

## License

GPL-3.0-or-later. © 2026 Syntenium / Sintaul Mahdi Siam ([@sintaulsiam](https://github.com/sintaulsiam)).

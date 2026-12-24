# Contributing

Engineering guidelines and workflow for **Lekhani Android** (`lekhani-android`).

## Core principles

1. **Zero telemetry**: Never send keystrokes, clipboard entries, audio streams, or typing habits automatically. On-device N-gram scoring, morphology, and ASR run locally. `android.permission.INTERNET` is used strictly for user-initiated opt-in suggestions (via Cloudflare Workers) or on-demand static offline assets. No analytics or crash-reporting SDKs.
2. **Performance & memory budgets**:
   - Touch-to-screen latency: **< 3 ms**.
   - Keyboard canvas: sustained **120 FPS** (< 8.3 ms/frame).
   - Zero allocations inside `onDraw()`, `onTouchEvent()`, and the `lekhani-parser` trie hot path.
   - Cold boot to first interactive frame: **< 40 ms**.
   - RAM targets: < 30 MB idle, < 55 MB private dirty active typing (< 95 MB ephemeral peak during voice ASR).
3. **Unicode integrity**: Always commit canonical NFC Bengali Unicode without corrupting grapheme clusters, conjuncts, or modifiers.
4. **Vector iconography**: Use Material 3 `ImageVector` / vector drawables in UI chrome. Reserve Unicode emojis strictly for the emoji picker and user-typed text.

## Architecture

- **Android shell (`android/`)**: Kotlin 2.0, `LekhaniInputMethodService`, hardware-accelerated `KeyboardCanvasView`, Jetpack Compose settings & Theme Studio.
- **Native bridge (`crates/lekhani-android/`)**: Rust UniFFI/JNI wrapper (`AndroidLekhaniSession`).
- **Upstream engine (`lekhani-engine`)**: `lekhani-core`, `lekhani-parser`, `lekhani-ai`, `lekhani-neural`.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/SPECIFICATION.md](docs/SPECIFICATION.md) for details.

## Android IME constraints

- Declare `android:directBootAware="true"` and store preferences in Device Protected Storage (`LekhaniPrefsProvider`).
- Password / incognito fields automatically switch to English QWERTY and freeze learning and clipboard capture.
- Return `false` from `onEvaluateFullscreenMode()` in landscape.
- Guard composing state with an internal shadow buffer for WebView/Chromium inputs.
- Pre-allocate `Paint`, `RectF`, `Path`, and `Matrix` objects outside draw/touch loops.

## Code quality & testing

**Rust**
- Rust 2021 edition, `cargo fmt --check`, and `cargo clippy --all-targets -- -D warnings`.
- Never use `.unwrap()` or `.expect()` across the FFI boundary — return `Result<T, LekhaniError>`.
- Add unit tests for state transitions and parser outputs (`cargo test -p lekhani-android --lib`).

**Kotlin**
- Kotlin 2.0, Jetpack Compose Material 3.
- Keep `onKey()` and UI callbacks non-blocking; run disk/network/indexing on `Dispatchers.IO` or `Dispatchers.Default`.
- Run `./gradlew :app:testDebugUnitTest` before submitting changes.

## Commits & docs

- Keep commits atomic and use Conventional Commits (`feat`, `fix`, `perf`, `refactor`, `docs`, `test`, `chore`).
- Keep docs synchronized:
  - [docs/ROADMAP.md](docs/ROADMAP.md)
  - [docs/SPECIFICATION.md](docs/SPECIFICATION.md)
  - [docs/FEATURES.md](docs/FEATURES.md)
  - [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
  - [docs/LAYOUT_PROBAHO.md](docs/LAYOUT_PROBAHO.md)

# Lekhani Android: Development Roadmap

## Phase 0: Foundations & Upstream Engines (COMPLETED)
- [x] Zero-allocation `lekhani-parser` crate (11 ns/char Avro transliteration).
- [x] Local N-gram predictor & language model crate (`lekhani-ai`).
- [x] Headless IME state machine crate (`lekhani-core`).
- [x] Crates published to crates.io (`v1.0.0`).

---

## Phase 1: Native Android UniFFI Bridge
- [x] Create `crates/lekhani-android` Rust crate.
- [x] UniFFI interface definition (`lekhani.udl` / proc-macros) — `uniffi::setup_scaffolding!()` + `uniffi.toml`.
- [x] Thread-safe mobile session lifecycle wrappers (`AndroidLekhaniSession`).
- [x] Surrounding text context extraction (`getTextBeforeCursor`) for in-place sentence re-scoring.
- [x] Cross-compilation pipeline via `cargo-ndk` (`arm64-v8a`, `armeabi-v7a`, `x86_64`) with 16 KB page-size ELF alignment.
- [x] Auto-generate idiomatic Kotlin bindings — `uniffi.toml` configured for `com.lekhani.android.ffi`.
- [x] **CI/CD Pipeline (set once, runs forever)**:
  - GitHub Actions workflow: `cargo clippy --all-targets -- -D warnings`, `cargo test`, and `cargo build --release` on every push.
  - Android emulator smoke-test job (API 29 + API 34) triggered on every PR.
  - Fail-fast: no PR merges unless all linting and tests pass.
- [x] **Native Library Size Budget**: Define and enforce a `< 4 MB` per-ABI size cap for `lekhani-android.so` (all three ABIs combined `< 10 MB` stripped). Add a CI size-check step that fails the build if exceeded.
- [x] **N-gram / AI Model Format Decision**: Binary trie + `mmap` chosen. Documented in `docs/MODEL_FORMAT.md`. Validate cold-load time and RSS impact before Phase 4 begins.

---

## Phase 2: Android IME Scaffolding & System Compatibility
- [x] Modern Android build setup (AGP 9.2, Gradle 9.4.1, Kotlin 2.0, NDK r28) with automated `cargoBuild` integration and Android Studio Run button readiness.
- [x] `LekhaniInputMethodService` implementation with resilient `InputConnection` lifecycle.
- [x] **Direct Boot Support (`directBootAware="true"`)**: Device Protected Storage prefs via `createDeviceProtectedStorageContext()`.
- [x] **Secure & Incognito Mode**:
  - Auto-switch to English QWERTY on password/PIN fields (`TYPE_TEXT_VARIATION_PASSWORD`).
  - Strict freeze on dictionary learning and clipboard logging via `session.setPrivateField(true)`.
- [x] **WebView & Chromium Compatibility**: Composing shadow buffer + `finishComposingText()` flush guard in `setComposingTextSafe()`.
- [x] **Fullscreen Mode Policy**: `onEvaluateFullscreenMode() -> false` — keyboard always overlays as a panel.
- [x] **Zero-Permission Audit**: `scripts/audit_permissions.sh` scans all manifests for `INTERNET`; added to CI pipeline.


---

## Phase 3: Hardware Canvas Touch Grid & Bengali Script Engine
- [x] Custom `KeyboardCanvasView` rendering at 120 FPS latency-free hardware draw loops (`LAYER_TYPE_HARDWARE`).
- [x] Multi-touch thumb tracking with Gaussian spatial key bounding boxes (weighted distance nearest-key lookup with row-Y bias).
- [x] Key touch-down ripple states (alpha-decay teal ripple overlay, 180 ms).
- [x] **Bengali Script Precision**:
  - Dedicated ZWJ (`\u200D`) and ZWNJ (`\u200C`) key access on Shift+ঁ and Shift+ঃ.
  - Conjunct-aware grapheme cluster backspace delegated to Rust engine (Phase 1).
  - Automatic Unicode NFC canonicalization on every commit (Phase 1).
- [x] **Core Layout Implementations**:
  - **Lekhani প্রবাহ (Flow) 2.0**: `ProbahLayout.kt` — full 3-row + spacebar row per LAYOUT_PROBAHO.md spec with high-frequency `য` (rank 6) and `গ` (rank 8) promoted to unshifted Row 1, `ম` on unshifted Row 3, high-frequency `হ` on Row 3, direct punctuation (`?` on `,` and `!` on `।`), smart context-aware mid-word and word-start Kar auto-promotion with micro-haptic ticks, complete independent vowel pairing on Shift (`ই`, `উ`, `এ`, `ও`, `আ`), zero-allocation swipe-up flick gestures for instant shifted character entry, real-time in-flight conjunct substitution on Hasanta (`্`), and bilateral thumb aura visual guidance.
  - **Avro Phonetic**: `AvroPhoneticLayout` — QWERTY grid, transliteration in Rust engine, verbatim raw English candidate preview for instant bilingual word insertion and phonetic spelling verification.
  - **Fixed National (জাতীয়)**: `NationalLayout.kt` — BBS standard with Shift layers and Khanda Ta (`ৎ`).
  - **Fixed Probhat (प्रभात)**: `ProbhatLayout.kt` — 10-key standard with dedicated Hasanta (`্`), Chandra Bindu (`ঁ`), and `ঞ` mapped on `ঐ` with shifted corner hint and long-press action.
  - **Gboard Style Bengali**: `GboardBengaliLayout.kt` — normalized 10-9-10 grid with `প` and `ফ`.
  - **English (QWERTY)**: `EnglishQwertyLayout.kt` — bilingual alphanumeric typing layer.
  - **LayoutRegistry**: maps `LekhaniLayoutType` → `KeyboardLayout`; `cycleLayout()` in IME.
  - 20 JVM unit tests in `ProbahLayoutTest.kt` covering spec compliance.
- [x] **Visual & Tactile Polish**:
  - Combining vowel signs mapped to canonical independent vowels to eradicate `◌` (`\u25CC`) dotted circles on keycaps.
  - Zero-allocation vector paths for Hasanta (`্`) and Chandra Bindu (`ঁ`) keycap rendering.
  - Material 3 Expressive candidate strip with pill chips and accent highlighting (no pipe dividers).
  - Hardware-accelerated floating keypress preview bubbles (`KeyPopup`) with elevation drop shadows.
  - 3D tactile keycap depth with elevated shadows and physical keycap depression on touch.
  - Custom crisp vector globe icon for layout switching.


---

## Phase 4: Candidate Strip & Contextual AI Intelligence
- [x] Jetpack Compose horizontal candidate strip with fluid slide-in transitions (`CandidateStripView.kt`).
- [x] Center-pinned primary candidate selection committed instantly with Spacebar tap.
- [x] Contextual homophone disambiguation badges with preview (*পড়া* vs *পরা*, *খাব* vs *যাব*) via `HomophoneAnnotator`.
- [x] Real-time next-word continuations upon committing tokens.
- [x] Colloquial Bengali suffix peeling & grammar morphology.
- [x] **Agglutinative Inflectional Suffix Strip & Postfix Reph (র্) Workflow**:
  - Automatic generation and candidate strip prioritization of high-frequency grammatical case markers and enclitics (`-এর`, `-কে`, `-গুলো`, `-টি`, `-টা`, `-দের`) when typing complete base words (e.g. `মানুষ` $\rightarrow$ `[মানুষের, মানুষকে, মানুষগুলো, মানুষটি]`).
  - Ergonomic postfix Reph transposition in typing engine (`ধ` + `ম` + `র্` $\rightarrow$ `ধর্ম`, `ক` + `ম` + `র্` $\rightarrow$ `কর্ম`).
  - Reph conjunct quick-pick on Hasanta (`ম` + `্` $\rightarrow$ `র্ম`, `ক` + `্` $\rightarrow$ `র্ক`).
  - Probaho key `র` configured with `hint = "র্"` for instant flick-down / hold access, and `BengaliAlternates` updated.
- [x] Candidate Blacklisting: Long-press any candidate in the strip to remove accidental typos from memory (`CandidateBlacklist.kt`).
- [x] **100% Offline English Suggestions & Autocorrect (Phase 4 Extension)**:
  - Compact ~60,000-word binary PrefixTrie (`data/dictionaries/english_dict.bin`, 0.97 MB) compiled into APK assets.
  - QWERTY proximity fat-finger correction and character transposition recovery in Rust.
  - Casing preservation (lowercase, Titlecase, UPPERCASE).
  - **Option B Conservative Spacebar**: Spacebar commits typed text verbatim without force-correcting; suggestions remain active in candidate strip.
  - Conversational next-word bigram predictive pairs.
  - Unit tests in `english.rs` and `session.rs` passing cleanly.
- [x] Unit test suite (`HomophoneAnnotatorTest.kt`) covering pair detection, reverse mappings, and primary selection.
- [x] **Next-Gen Contextual Intelligence & Smart Mechanics**:
  - **Inline Contextual Emojis (Gboard-Style)**: Sub-microsecond $O(1)$ inverted index (`EmojiData.findContextualEmojis`) suggesting top 1–2 emojis inline in the candidate strip matching typed romanized or Bengali tokens (`cha` $\rightarrow$ `☕`, `hasi` $\rightarrow$ `😄`, `khela` $\rightarrow$ `⚽`, `bhalobasha` $\rightarrow$ `❤️`).
  - **Smart Double-Space Dari & Period**: Double-tapping Space within 450 ms replaces space with `। ` in Bengali mode, and `. ` with automatic uppercase Shift in English mode.
  - **Auto-Punctuation Spacing**: Committing punctuation (`।`, `,`, `?`, `!`, `;`) automatically appends trailing space (preserving numbers e.g. `1,000`).
  - **Code & Token Shield**: Heuristic detector (`SmartAssistant.isCodeToken`) protecting `@mentions`, `#hashtags`, URLs, CLI flags, `camelCase`, and code keywords from Avro transliteration corruption.
  - **Smart Quick-Fill & Inline Math**: Real-time arithmetic solver (`500+250=` $\rightarrow$ `750`, `১২০*৫=` $\rightarrow$ `৬০০`), dynamic date/time suggestions (`তারিখ` $\rightarrow$ `৩০ সেপ্টেম্বর, ২০২৬`, `সময়` $\rightarrow$ `০২:৪৫ AM`), and numeral conversion (`123` $\leftrightarrow$ `১২৩`).
  - **Smart Clipboard Quick-Paste Chips**: Auto-detection of 4–8 digit OTP codes, URLs, emails, phone numbers, and recent snippets surfaced as instant 1-tap `[ 📋 Paste 482910 ]` chips in `CandidateStripView`.
  - **Physical Touch Geometry Sync**: Dynamic export of `KeyGeometryConfig`s from `KeyboardCanvasView` to native Rust session for active bivariate Gaussian fat-finger error correction.


---

## Phase 5: 100% Local / On-Device Voice Typing (Offline ASR)
> ⚠️ Moved before Emoji/Clipboard — ASR is a core differentiator with significant FFI, binary size, and latency risk that must be validated early rather than deferred to Phase 7.
- [x] Embedded offline Bengali & English Speech-to-Text engine (`OfflineAsrEngine` contract and `AsrAudioProcessor` native FFI).
- [x] **Model Delivery — Zero-Telemetry Compliant**: ASR models (Sherpa-ONNX) will be downloaded on-demand to protect the APK size budget. Once downloaded, all speech transcription executes 100% locally. Analytics and data-collection remain strictly prohibited.
- [x] Android `AudioRecord` streaming pipeline with zero network telemetry (`AudioStreamingManager.kt`).
- [x] Voice Activity Detection (VAD) with 1.5s automatic silence auto-stop implemented in Rust FFI.
- [x] Bengali punctuation auto-restoration (automatic `।`, `,`, `?`) via native `restore_bengali_punctuation`.
- [x] Spacebar long-press voice trigger with haptic feedback on `KeyboardCanvasView`.
- [x] Visual audio waveform feedback overlay (`VoiceWaveformOverlay.kt`) with animated RMS bars during voice transcription.
- [x] Unit test suite in `audio.rs` (14 Rust tests passing) and `AudioStreamingTest.kt`.

---

## Phase 6: Emoji, Kaomoji, Symbols & Clipboard Suite
- [x] Full Unicode 15.1+ emoji palette with category tabs (Smileys, People, Nature, Food, Travel, Activities, Objects, Symbols, Flags) in `EmojiData.kt`.
- [x] **4-Row High-Density Emoji Redesign**:
  - Maximize vertical emoji viewport to 184 dp by reducing header chrome to slim 32 dp.
  - Expand visible grid to 4 full rows of 40 dp emoji cells (+137% density) without clipping.
  - On-demand search: search input field and bilingual tag chips toggle via `[ 🔍 ]` icon button.
  - Ergonomic 44 dp bottom navigation bar: `[ ⌨ ABC ]`, on-canvas search toggle, wide `[ ── Space ── ]`, and repeating hold `[ ⌫ ]`.
- [x] Instant bilingual live search (Bengali e.g. "হাসি", "আগুন" + English keywords) with clear button and quick recommendation chips (`🔥 আগুন`, `❤️ প্রেম`, `😂 হাসি`, etc.).
- [x] Recents & favorites shelf with local DPS persistence (`EmojiRecentsManager.kt`).
- [x] Long-press skin-tone and gender modifiers popup with globally persisted default skin tone applied across all grids and search results.
- [x] Kaomoji & emoticons picker (`(◕‿◕)`, `¯\_(ツ)_/¯`, `(ノಠ益ಠ)ノ彡┻━┻`) in `KaomojiData.kt`.
- [x] Specialized math, currency (`৳`, `$`, `€`, `¥`, `₹`), and Bengali typographical symbols in `SymbolData.kt`.
- [x] **High-Priority Clipboard Suite & Vault**:
  - Dedicated primary navigation tab in settings and quick-access Hero Card on Home tab.
  - Keyboard clipboard sheet with inline clip editor dialog, "+ New Clip" modal, and direct "Editor" jump button.
  - Zero-crash thread-safe storage with atomic monotonic ID generation, duplicate key protection in Compose `LazyColumn`, and auto-purging of sensitive passwords.
- [x] Unit test suites in `EmojiSearchTest.kt` and `ClipboardStoreTest.kt`.

---

## Phase 7: Multi-Layout Switcher & Hardware Keyboard
- [x] **Tier 1 Pure Rust Crates Integration**:
  - `lekhani-parser` (11 ns/char Avro Trie grammar engine) workspace integration.
  - `lekhani-ai` (on-device N-gram contextual scorer & homophone ranker) integration.
  - `lekhani-core` typing engine & layout databases integrated.
- [x] **Layout Management & Dedicated Layout Flow Screen**:
  - Curated default 4-layout pack: `[Probaho, English, Probhat, Avro]` with English startup default.
  - Spacebar layout switch mode with clean standard chevron cues (`‹   English   ›`).
  - Dedicated **Layout Flow** screen (`LayoutFlowScreen.kt`):
    - Forward-curved cylindrical 3D carousel (`HorizontalPager` + `graphicsLayer` projection with `rotationY`, scale, and alpha interpolation).
    - Top speech-bubble `Current layout` pill on the active card, flanking `<` and `>` chevrons, and pagination dots.
    - De-cluttered layout order list with relative directional offset badges (`Home`, `1 ▸`, `◂ 1`, `2 ▸`) matching the spatial horizontal loop mental model.
    - Reorder items with fluid spring animations, tactile haptic feedback, and one-tap `Reset to default`.
  - Individual toggle switches to enable/disable each layout (Probaho, Avro, National, Probhat, Gboard-style, English).
  - Minimum layout protection (at least one layout remains active).
  - Device Protected Storage persistence (`pref_enabled_layouts_order`).
- [x] **Ergonomic Switching Controls**:
  - Dedicated Globe key (🌐) for cycling enabled layouts.
  - Horizontal swipe on Spacebar with visual layout indicator pill and haptic feedback.
  - Dynamic Spacebar layout label (`স্পেস • প্রবাহ`, `Space • অভ্র`, `স্পেস • জাতীয়`, `স্পেস • প্রভাত`, `স্পেস • জিবোর্ড`, `Space • English`).
  - Long-press Spacebar for quick layout selection dialog.
- [x] **Number & Symbol Panels**:
  - `?123` primary layer: 1..0 row with Bengali numeral hints (`১..০`), currency symbols (`৳`, `$`), and common punctuation.
  - `=\<` more symbols layer: mathematical operators, brackets, currency (`৳`, `€`, `¥`, `£`, `₹`), and typographical glyphs.
  - Quick digit toggle (`১২৩` / `123`) for 1-tap switching between Bengali and English digits.
- [x] **Selection-Aware Backspace**:
  - Immediate atomic deletion of highlighted selections on Backspace without corrupting text or leaving ghost characters.
- [x] **Physical / Bluetooth Keyboard Integration**:
  - Intercept physical USB/Bluetooth keyboard input on tablets & Android desktop (DeX).
  - Map physical typing directly to Avro Phonetic (using `lekhani-parser`), National Bengali, or English layout.
  - Shift + Space keyboard shortcut to toggle layouts.

---

## Phase 8: Glide / Gesture Typing (Swipe-to-Type)
- [x] Touch path vector capture (`ACTION_MOVE` continuous trajectory) on `KeyboardCanvasView`.
- [x] Spatial trajectory decoder over key centroids for both Bengali and English layouts (`AndroidLekhaniSession.decode_glide`).
- [x] Dynamic path trace visual effect with theme accent glow and zero-allocation 120 FPS Bezier smoothing.

---

## Phase 9: Dictionary Management & User Data Freedom
- [x] **One-Click Migration**: Import user dictionaries from Ridmik Keyboard and desktop Avro.
- [x] **Offline Backup & Export**: Export personal learned words to human-readable JSON.
- [x] **Personal Word Editor**: View, search, add, or delete custom words in Settings.
- [x] **Garbage Word Elimination & Quality Gate**: Frequency threshold raised to 3 occurrences; stem morpheme peeling eliminated to prevent broken roots; distinct separation between explicit custom words and dynamic typing cache.
- [x] **User Auto-Correct Rules & Shortcuts**: Explicit trigger-to-replacement shortcuts (e.g. `omw` ➔ `On my way!`, `কিবর্ড` ➔ `কীবোর্ড`) executed on Space across English/fixed layouts and prioritized in Avro.
- [x] **Multi-Tab Dictionary Management Studio**: Material 3 secondary tabs for Custom Words, Shortcut Rules, and Typing Memory history reset.
- [x] **Optional Spacebar Autocomplete & Prefix Completion**: Spacebar autocomplete toggle for instant candidate committing; full Avro prefix trie search for seamless long-word expansion.
- [x] 100% offline local encryption: Personal vocabulary never leaves device storage.

---

## Phase 10: Deep Customization & Theme Studio v2
- [x] **Ergonomics & Sizing**:
  - Independent sliders for keyboard height, key margins, row spacing, and bottom chin padding.
  - Long-press delay slider (100 ms – 700 ms).
  - Key border and elevation drop-shadow toggles.
  - Bengali font selection (Kalpurush, SolaimanLipi, System default) and font size multiplier.
- [x] **Haptics & Sound Profiles**:
  - Granular vibration duration and amplitude curve via Android `VibratorManager`.
  - Sound packs (Classic Keypress, Modern Bubble, Mechanical Click, Typewriter, Soft Woodblock, Mute).
- [x] **Tool Vault & Interactive Customization Drawer**:
  - Unimportant/secondary tools partitioned into an expandable **Tool Vault** drawer with single-tap launcher cards.
  - Dedicated Tool Vault icon on the keyboard toolbar (`GridView`).
  - Interactive Customize Mode allowing users to promote tools from vault to toolbar (`+`), demote tools back to vault (`-`), and reorder within toolbar and vault with direction controls.
  - Live StateFlow reactivity updating the candidate strip toolbar without keyboard restart.
- [x] **Theme Studio & Brand Identity**:
  - Official brand icon and launcher glyph updated to authentic Bengali 'লে' (Le) across all adaptive densities.
  - Decoupled App Theme Mode (`System Default`, `Force Light`, `Force Dark`, `Match Keyboard Theme`).
  - 11 Curated Keyboard Presets: System Dynamic (Material You), Light Clean, Dark Sleek, OLED Pure Black, Avro Blue, Cyber Indigo, Sakura Dusk, Forest Emerald, Nordic Frost, Sunset Amber, and Mocha Latte.
  - **Custom Theme Studio & Engine**:
    - Create custom themes from scratch or duplicate any existing preset / custom theme.
    - Full color palette customization: Background, Key Background, Text, Accent, Candidate Bar, and Key Borders.
    - Live interactive mini-keyboard preview canvas rendering real theme styles.
    - Built-in real-time WCAG 2.1 AA luminance contrast validation ratio checker (`ContrastChecker`).
    - Device Protected Storage JSON persistence (`CustomThemeManager.kt`).
  - Custom background image and gradient wallpaper support with adjustable opacity and blur.


---

## Phase 11: Modern UI/UX & Form Factors
- [x] Material 3 Expressive aesthetic with fluid 120 FPS spring physics and key glow/ripple effects.
- [x] Bilingual UI toggle (English | বাংলা) across all Settings tabs and sheets.
- [x] Developer & Organization showcase: Syntenium profile and BRUR CSE developer credentials.
- [x] One-handed mode with quick-dock arrows (left/right handed).
- [x] Floating keyboard mode (freely movable, resizable anywhere on screen).
- [x] Split keyboard mode optimized for foldables and tablets.
- [x] Mutually exclusive Spacebar gesture mode (`SpacebarSwipeMode`: Cursor Slide vs Layout Switch).
- [x] **Dedicated Text & Cursor Editor Sheet**:
  - Full 4-way D-Pad (Up, Down, Left, Right) with Home/End jumps for character and line navigation.
  - Text selection mode toggle for keyboard-driven range highlighting.
  - Quick Select All, Cut, Copy, Paste, Backspace, and Enter actions.
  - Seamless navigation fallback when spacebar is assigned to layout switching.
- [x] Persistent candidate strip chevron toggle between active word predictions and quick toolbar shortcuts.
- [x] Swipe-to-delete gesture on Backspace with word highlight preview.

---

## Phase 12: Onboarding Flow, Accessibility & Store Launch
- [x] **Frictionless 3-Step Onboarding Wizard**:
  - Step 1: Enable Lekhani in Android System Settings (deep-linked directly).
  - Step 2: Set Lekhani as default keyboard (deep-linked directly).
  - Step 3: Interactive typing playground with live theme preview and layout intro.
- [x] **TalkBack & Accessibility (WCAG 2.1)**:
  - Full screen reader accessibility nodes for all keys on custom hardware canvas via `KeyboardAccessibilityHelper` (`ExploreByTouchHelper`).
  - Phonetic Bengali letter readout (e.g., "ক", "আ-কার", "হসন্ত", "দাঁড়ি", "স্পেসবার").
- [ ] Automated integration test suite on Android emulator matrix (API 24 to 34+).
- [ ] Latency profiling (< 3 ms keystroke-to-display, < 40 ms cold boot, < 35 MB RSS budget).
- [ ] F-Droid reproducible build recipe and metadata submission.
- [ ] Google Play Store listing with verified zero-data-collection privacy nutrition label.

---

## Phase 13: Next-Gen Phonetic Architecture & v2.0 Release
- [x] **Algorithmic Case-Agnostic Phoneme Expansion**:
  - Automatic phonetic lattice resolution for unshifted retroflex stops, nasals, sibilants, and flaps (`daktar` ➔ `ডাক্তার`, `thik` ➔ `ঠিক`, `porikkha` ➔ `পরীক্ষা`) eliminating mobile Shift friction.
- [x] **Strict Desktop Avro Muscle Memory Preservation**:
  - Explicit uppercase characters (`D`, `T`, `R`, `S`, `N`, `Z`) automatically prioritize exact deterministic conversion at candidate index 0 (`Daktar` ➔ `ডাক্তার`, `poRa` ➔ `পড়া`).
- [x] **Agglutinative Morphology & Suffix Chaining**:
  - Suffix and clitic Sandhi decomposition for inflected vocabulary (`bristite` ➔ `বৃষ্টিতে`, `deshgulor` ➔ `দেশগুলোর`).
- [x] **Pure Avro Guarantee & Three-Track Candidate Strip Architecture**:
  - Center-anchored direct conversion (Slot 1) with non-intrusive English escape hatch (Slot 0) and pure deterministic Avro fallback (Slot 2) ensuring users can write anything (dialects, proper nouns, Sanskrit roots, loanwords).
  - Explicit Spacebar long-press `commitForceAvro()` bypassing overrides.
- [x] **Frictionless Backspace Undo**:
  - Tapping Backspace within 2.5 seconds of a Spacebar auto-substitution seamlessly reverts the committed text and restores the active composing state without data loss.
- [x] **Phonetic & Morphological Bug Fixes**:
  - Full support for official Avro backtick conjunct breakers (`r`y` ➔ `র‍্যাব`, `k`k` ➔ `কক`).
  - Short English vocabulary unblocking (`ok`, `hi`, `fb`, `id`, `no`, `go`, `to`, `app`, `api`, `otp`) in Avro mode.
  - Sentence-initial Titlecase smart frequency promotion (`Din` ➔ `দিন` over rare `ডিন`, `Tara` ➔ `তারা` over `টারা`).
  - Dual Bengali/Latin numeral and currency conversion (`1234` ➔ `১২৩৪` & `1234`, `$100` ➔ `৳১০০` & `$100`).
  - Autonomous error-pattern memory shielded from Latin/ASCII candidate pollution.
- [ ] Offline Voice ASR On-Demand Model Downloader UI with zero network telemetry integrity.
- [x] Desktop / Samsung DeX hardware keyboard shortcut mappings (`Ctrl+A`, `Ctrl+C`, `Ctrl+V`, `Shift+Space`).
- [ ] Final reproducible F-Droid recipe and Google Play Store packaging.

---

## Phase 14: Next-Gen AI, Ranking & Suggestion Architecture (Completed)
- [x] **Pre-Trained Ranking Perceptron & Warm-Started Weights**:
  - Offline supervised perceptron training on 3,149 phonetic override preference pairs (`pretrain_rank_weights`).
  - Warm-started `rank_weights_v2.json` shipped in assets and loaded via `AutonomousLearner::load_pretrained_rank_weights` without overwriting user-adapted weights.
- [x] **Context-Adaptive Neural Semantic Blending**:
  - Dynamic blending weight `compute_neural_alpha` in `lekhani-neural` based on N-gram LM confidence and context length (alpha range 0.1 to 0.65).
  - High confidence keeps N-gram dominant while low confidence / cold context leverages neural semantic diversity.
  - Zero-contention non-blocking `try_read()` on `AutonomousLearner` in hot-path database queries to eliminate recursive rwlock deadlocks.
- [x] **Typo Recovery Surface Rate & Slot 3 Rescue**:
  - Reduced `TypoFallback` source penalty from -4200 to -1800 so typo recoveries score above the noise floor.
  - Slot 3 typo rescue candidate extraction in `avro.rs` ensuring common mistypings (`bhlao`, `ammi`, `tomi`) always surface in the candidate strip.
  - Comprehensive unit test `test_typo_recovery_always_surfaces` in `avro_deep_test.rs`.
- [x] **Bengali-First Neural BPE Vocabulary**:
  - `build_vocab.py` training script using HuggingFace Tokenizers with NFC normalizer.
  - Built 99.7% Bengali-first `bengali_vocab_v2.json` and priority loading in `AndroidLekhaniSession::get_neural_predictor()`.

---

## Phase 15: Project বোধ (Bodh) — Sociolinguistic Agreement, Morphological DAG & Retro-Correction (Completed)
- [x] **Invention 1 — Project "অন্বয়" (Anvaya): Pragmatic & Honorific Agreement Engine**:
  - Real-time finite-state lattice tracking sociolinguistic honorific tiers (Formal/Honorific, Familiar, Intimate) and discourse styles (Cholit vs Sadhu).
  - Sub-50 ns zero-allocation concordant verb re-ranking and proactive grammatical synthesis (`[আপনি, কেমন] + aso` ➔ `আছেন` over `আছো`).
- [x] **Invention 2 — Project "রূপমূল" (Rupmul): Multi-Tier Agglutinative Morphological Synthesizer**:
  - Validated multi-tier transition DAG: Root ➔ Classifier (Tier 1) ➔ Plural (Tier 2) ➔ Case (Tier 3) ➔ Particle (Tier 4).
  - High-frequency Sandhi-aware inflection synthesis producing canonical compounds like `মানুষগুলোরও` with zero dictionary bloat.
- [x] **Invention 3 — Project "ধ্বনি-সেতু" (Dhvani-Setu): Phonological Acoustic Distance Engine**:
  - Phonological acoustic clustering grouping sibilants (`s`, `sh`), palatals (`c`, `ch`), aspirates (`k`, `kh`, `b`, `bh`), and schwa/syncope vowel elisions.
  - Sub-microsecond acoustic fingerprint similarity unifying colloquial typing variations (`shundor`, `sundor`, `shndr`).
- [x] **Invention 4 — Project "পশ্চাৎ-শোধন" (Retro-Correction): Clause-Level Contextual Fixer**:
  - Non-intrusive 1-tap chip surfacing in the candidate strip when grammatical honorific clashes or homophone mismatches occur (`বই পরা` ➔ `🪄 পড়া`, `আপনি আছো` ➔ `🪄 আছেন`).
  - Grapheme-accurate backspacing and atomic clause replacement via `get_retro_correction()` and `apply_retro_correction()`.

---

## Phase 16: Project প্রবহমান (Probahoman) — Comprehensive Phonetic, Code-Switching & Dialectal Synthesis (COMPLETED)
- [x] **Dual-Surfacing Code-Switching & Tech Passthrough**:
  - Dual-surfacing for conversational English loanwords (`challenge`, `tension`, `chill`, `project`, `API`, `JSON`, `Rust`) preserving verbatim Latin text in Slot 0 while offering Bengali loanwords in Slot 1.
  - Strict passthrough shield for all-caps acronyms (`CGPA`, `UI`, `AI`, `NLP`, `CER`, `WER`, `UTF-8`).
- [x] **Context-Aware Flap & Rhotic Auto-Disambiguation (`r` ➔ `ড়` / `ঢ়`)**:
  - Automatic `ড়`-counterpart promotion for high-frequency flap verb roots (`poray` ➔ `পড়ায়`, `porashona` ➔ `পড়াশোনা`, `douraye` ➔ `দৌড়াইয়া`, `beracchi` ➔ `বেড়াচ্ছি`, `jhogra` ➔ `ঝগড়া`).
- [x] **Semivowel Ontostho-Ja Mapping (`j` ➔ `য`)**:
  - Intuitive phonetic equivalence for words like `jawar` ➔ `যাওয়ার`, `jabe` ➔ `যাবে`, `je` ➔ `যে`, `jotoi` ➔ `যতই`.
- [x] **English Loanword Bengali Phonetics Expansion**:
  - Standardized phonological transcription for common academic/office loanwords (`assignment` ➔ `অ্যাসাইনমেন্ট`, `presentation` ➔ `প্রেজেন্টেশন`, `lab` ➔ `ল্যাব`).
- [x] **Multi-Dialect Regional Verb Conjugation Integration**:
  - Native lexicon support for Noakhali (`হুনছস`, `আমাগো`, `আইব`, `থাইক্কা`), Sylheti (`কিতা`, `কররায়`, `যাইবায়`, `অইগেল`), Dhakaiya (`যাইতাছেন`, `হইলেই`, `দাঁড়ায়া`), and Rural Bengali (`কইলাম`, `কামডা`, `যাইও`).
- [x] **Complex Sanskrit Visarga & Khanda-Ta Jukto Synthesis**:
  - Accurate compound generation for `swotoshfurtota` ➔ `স্বতঃস্ফূর্ততা`, `oitsukko` ➔ `ঔৎসুক্য`, `anto:bishoyok` ➔ `আন্তঃবিষয়ক`, `punorutpadonjoggot` ➔ `পুনরুৎপাদনযোগ্যতা`.
- [x] **Orthographic Inherent-O Dual-Form Support**:
  - Conflict-free dual surfacing for stylistic verb variations (`করল / করলো`, `পড়ল / পড়লো`, `ধরল / ধরলো`, `বলল / বললো`, `কি / কী`).
- [x] **In-Flight Intermediate Preedit Stabilization & Anti-Flicker Architecture**:
  - Hard boundary isolation for hyphenated compounds (`varsity-te` freezes `ভার্সিটি-` before parsing suffixes, eliminating `ভারসিত্য-ত` regressions).
  - Monotonic syllable anchoring preventing mid-word regression (e.g. preventing `যাওয়া` at step 4 from regressing to `জাভার` at step 5 when typing `jawar`).
  - Persistent diacritic retention across morphological inflection (preventing `খুঁজত` dropping Chandrabindu to `খুজতে` at the final vowel).
  - Anti-jitter preedit smoothing for English code-switching loanwords (`challenge` suppresses flashing intermediate nonsense words).
  - Dialect verb inflection preservation against greedy Sanskrit ligatures (`hunchos` resolves `হুনছস` without eagerly binding into `হুঞ্ছস`).
  - Keystroke-by-keystroke test assertion suite ensuring zero in-flight UI glitches.
- [x] **Real-User Holistic Ergonomics & Numerical Continuity (Sections 13–22)**:
  - Decimal number & floating point in-flight preservation (`8.4` ➔ `৮.৪`, `21.7` ➔ `২১.৭`, `47.2` ➔ `৪৭.২`, `12486` ➔ `১২৪৮৬`).
  - Safe flap rhotic shielding preventing over-zealous `ড়` insertion on high-frequency verbs (`korte` ➔ `করতে`, `dhorlo` ➔ `ধরল`, `bhorte` ➔ `ভর্তি`).
  - Word-initial & medial `oi` diphthong stabilization (`oitihashik` ➔ `ঐতিহাসিক`, `boishishto` ➔ `বৈশিষ্ট্য`).
  - Multi-hyphen bilingual clitics (`Wi-Fi-er` ➔ `Wi-Fi-এর`, `RFC-XXXX-er` ➔ `RFC-XXXX-এর`, `cross-platform`, `Content-Type`).
  - Comprehensive 10-section letter-by-letter simulation test suite (`extended_sections_13_to_22_simulation.rs`).

---

## Phase 17: Hardening, Empirical Metrics & Stabilization (v2.0) (COMPLETED)
- [x] **Slot 0 WYSIWYG & Anvaya Honorific Separation Invariant**:
  - Slot 0 highlighted text is strictly what Spacebar commits.
  - Anvaya honorific shifts (`is_honorific_shift`, e.g. `apni aso` ➔ `আছেন`) never hijack Slot 0 or auto-commit; typed verbatim verb sits in Slot 0, concordant verb sits in Slot 1.
- [x] **Deterministic Avro Invariant & Pure Avro Mode**:
  - `def_pure` Avro transliteration is unconditionally guaranteed across all morphological fast-paths, fuzz-tested over 5,000 grammar combinations.
  - Added `pureAvroMode` setting toggle in UI and Rust session to bypass AI reranking, Anvaya agreement, and retro-corrections for purists.
- [x] **Bayesian Retro-Chip Dampener & Noise Mitigation**:
  - $\text{Beta}(1, 3)$ prior tracking explicit dismissals ($w=-2.0$), passive dismissals ($w=-0.2$), and accepts ($w=+1.5$).
  - Suppresses retro-chips for 50 words when acceptance probability falls below $0.18$.
  - Material 3 vector iconography (`Icons.Filled.AutoAwesome`, `Icons.Filled.Close`) with strict zero-emoji UI chrome.
- [x] **Direct-Access Verb Disambiguation Picker**:
  - Candidate long-press surfaces complete honorific paradigm (Formal, Familiar, Intimate) for 1-tap disambiguation.
- [x] **Empirical Evaluation Rig & Latency Percentiles**:
  - Tri-split corpus evaluation (Formal BBS, Colloquial, Code-Mixed Banglish) with leave-one-out ablations.
  - Theoretical upper bound KSPC reporting.
---

## Phase 18: Next-Gen Innovation & Intelligence (v3.0) (IN PROGRESS)
- [x] **Phase 1: Bilingual Sandhi & Code-Switching Clitic Decoupler**:
  - Implemented zero-allocation unhyphenated bilingual clitic decoupler (`resolve_unhyphenated_bilingual_clitic`).
  - Seamlessly decouples Latin/English stems from Bengali clitics without hyphens (`WhatsAppe` $\to$ `WhatsApp-এ`, `WhatsApper` $\to$ `WhatsApp-এর`, `Meetinger` $\to$ `Meeting-এর`, `APIgulor` $\to$ `API-গুলোর`, `Bugta` $\to$ `Bug-টা`, `failmarse` $\to$ `fail মারছে`).
  - Dual-surfacing resolution: Slot 0 code-mix passthrough, Slot 1 phonetic Bengali transcription (`হোয়াটসঅ্যাপে`, `মিটিংয়ের`), Slot 2 raw input.
  - Zero dictionary poisoning and airtight single-letter clitic validation protecting core Bengali vocabulary (`pore`, `kore`, `amar`, `tumi`, `ammi`).
  - Extended bilingual loanword inventory and technical collocation disambiguation across `lekhani-engine` and `lekhani-android`.
- [x] **Phase 2: Bidirectional In-Sentence Context Rescoring** (`getTextBeforeCursor` + `getTextAfterCursor`):
  - Extracted 64 trailing characters post-cursor via `InputConnection.getTextAfterCursor(64, 0)` in `LekhaniInputMethodService.kt`.
  - Streamed to native session via `session.set_right_context()` with zero-allocation ring-buffer trimming.
  - Bidirectional N-gram scoring in `get_bengali_next_words` combining preceding context $w_{t-1}$ with following token $w_{t+1}$ to eliminate tense/agreement ambiguities.
  - Validated via `test_bidirectional_context_next_words` integration test.
- [x] **Phase 3: Gestural Micro-Flick Verb Disambiguation Picker** (Upward micro-flick on candidate pills):
  - Added vertical upward flick gesture detector (`draggable(Orientation.Vertical)` with upward velocity threshold) to `CandidatePill` in `CandidateStripView.kt`.
  - Seamlessly queries native `session.get_verb_honorific_paradigm(verb)` producing 3-tier sociolinguistic agreement variations.
  - Surfaces Material 3 Expressive `VerbParadigmStrip` floating chips (`Formal/আপনি`, `Familiar/তুমি`, `Intimate/তুই`) for 1-tap agreement disambiguation with zero emojis in UI chrome.
  - Instant back navigation and zero-friction commit integration.
- [x] **Phase 4: Semantic Topic Vector Disambiguation** (32-D dense embeddings):
  - UniFFI exposure of `annotate_candidate_topics` and `disambiguate_homophone` with domain hints and winner confidence in native `AndroidLekhaniSession`.
  - Integration with `CandidateStripCoordinator` and `HomophoneAnnotator` augmenting candidate pills with contextual domain hints (`≠ পরা • পড়ালেখা`, `পোশাক`, `আদালত`, `সময়`).
  - Material 3 candidate pill styling highlighting context-concordant topic winners with accent tinting.
  - Full JVM unit test coverage in `HomophoneAnnotatorTest`.
- [x] **Phase 5: Continuous Adaptive Thumb Morphology Calibration** (Online EMA updating key centroids):
  - Invariant normalized relative offsets (`dx_ratio`, `dy_ratio`) preserved across dynamic keyboard layout and orientation geometry updates.
  - Native UniFFI export (`export_spatial_calibration`) and import (`import_spatial_calibration`) for lightweight JSON serialization.
  - Device Protected Storage (`DPS`) persistence via `KeyboardPreferences.spatialCalibrationJson`, automatically restoring personal touch calibration on service startup and saving on input finish / service destroy.
  - Full unit test coverage in `spatial.rs` (`test_calibration_persists_across_geometry_update`, `test_calibration_json_export_import`).
- [x] **Phase 6: On-Device Bengali Glide / Swipe Trajectory Decoder Prototype**:
  - Re-anchored fixed Bengali layout (Probaho, Probhat, National, Gboard) glide decoding to codepoint-decomposed grapheme paths matching raw touched letter keys.
  - Multi-tier trie prefix queries with 2-key compound prefix matching and 1,500-entry fallback preventing alphabetical search cutoff.
  - Added multi-layout unit test suite (`test_glide_decoding`) verifying Avro (`["a", "m", "i"]` $\to$ `আমি`), English (`["t", "h", "e"]` $\to$ `the`), and Probaho (`["আ", "ম", "া", "র"]` $\to$ `আমার`).
- [x] **Phase 7: AI-First Velocity with Frictionless Pure-Avro Fallback (Reversible Space)**:
  - Enabled Spacebar auto-commit for high-confidence AI contextual agreement, honorific shifts (`[আপনি, কেমন] + aso` $\to$ `আছেন`), and typo corrections on touchscreens.
  - Implemented 1-tap Backspace soft-commit undo via `transliterate_pure_avro`: tapping Backspace within 3.0s of Space atomically reverts the AI commit to deterministic rule-based Avro (`আছেন` $\to$ `আছো`, `ডাক্তার` $\to$ `দাক্তার`) and penalizes the AI model.
  - Implemented Out-Of-Vocabulary (OOV) / Gibberish Gate in `avro.rs`: non-dictionary tokens, slang, and unconstrained syllables (`asdfgh` $\to$ `আসদ্ফঘ`) strictly anchor Slot 0 to pure Trie transliteration without dictionary hijacking.
  - Added hardware-keystroke detection (`lastInputWasHardwareKey`) so physical USB/Bluetooth/DeX keyboards disable spacebar auto-substitution without penalizing soft-keyboard typing on emulators or tablets.

---

## Phase 19: Mobile Standards, Canvas Emoji & Numpad Polish (IN PROGRESS)
- [x] **Hardware-Accelerated Canvas Emoji Picker (`EmojiGridCanvasView`)**:
  - Binary-search row culling, zero-alloc `onDraw`/`onTouchEvent`, per-category `HorizontalPager`, auto-fading scrollbar, skin-tone popup, and TalkBack `ExploreByTouchHelper` virtual nodes.
- [x] **Android 11+ Inline Autofill / OTP & `bn-BD` Subtype**:
  - Extracted `InlineAutofillController` (`onCreateInlineSuggestionsRequest` / `onInlineSuggestionsResponse`), enabled `android:supportsInlineSuggestions="true"`, and declared `bn_BD` / `bn-BD` subtype in `ime_method.xml`.
- [x] **Edge-to-Edge Window Insets & Predictive Back**:
  - Applied live `navigationBars()` + `displayCutout()` insets (`left`/`right`/`bottom`), reset legacy saved `bottomChinPadding` (`pref_chin_initialized_v4`) to `0dp`, and removed the redundant bottom-margin preset row from `KeyboardResizeOverlayView`.
- [x] **Field-Aware Numpad Redesign & Symbol Alignment**:
  - Extracted `InputTypePolicyResolver` with unit tests; added `pinOnlyNumpadLayout` and `dateTimeNumpadLayout`; aligned all numpads to 4 columns with elevated digits, tonal operators, and accent `Enter`; replaced `৲` with `৳` (`৲` on hold) in `moreSymbolsLayout`.
- [x] **Floating Mode & Asset Hygiene**:
  - Fixed Floating toolbar icon clipping (`needsScroll` threshold `32dp`), centered `FloatingHeaderView` drag pill, synced Floating nav-bar icon contrast to host `uiMode`, and pruned ~2.0 MB of unused layout JSONs in `copyLekhaniAssets`.
- [ ] **Native RAM Optimization (Follow-up in `lekhani-engine`)**:
  - Debug emulator PSS measured at ~206 MB (`81 MB` Native Heap, `62 MB` Unknown) vs `< 55 MB` target; primary upstream hotspot is heap-allocated `skeleton_index` (`HashMap<String, Vec<String>>`) and non-`mmap` `PrefixTrie::load_binary` in `lekhani-core`.






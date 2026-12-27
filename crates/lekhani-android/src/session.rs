use crate::error::LekhaniError;
use crate::layout::LekhaniLayoutType;
pub use crate::loaders::*;
use crate::probaho::nfc_normalize;
pub use crate::session_types::*;
use lekhani_core::phonetic::PhoneticDatabase;
use std::sync::Mutex;
use unicode_segmentation::UnicodeSegmentation;

const MAX_CONTEXT_CHARS: usize = 512;

// ──────────────────────────────────────────────────────────────────────────────
// Internal session state  (never crosses the FFI boundary)
// ──────────────────────────────────────────────────────────────────────────────

/// Memento recording a committed word action for rapid backspace mistake penalization and context rollback.
#[derive(Debug, Clone)]
pub(crate) struct CommitAction {
    pub(crate) previous_word: Option<String>,
    pub(crate) committed_text: String,
    pub(crate) raw_input: Option<String>,
    pub(crate) timestamp: std::time::Instant,
}

impl CommitAction {
    pub(crate) fn new(previous_word: Option<String>, committed_text: String) -> Self {
        Self::with_raw(previous_word, committed_text, None)
    }

    pub(crate) fn with_raw(
        previous_word: Option<String>,
        committed_text: String,
        raw_input: Option<String>,
    ) -> Self {
        Self {
            previous_word,
            committed_text,
            raw_input,
            timestamp: std::time::Instant::now(),
        }
    }

    #[inline]
    pub(crate) fn is_rapid_backspace(&self, threshold_ms: u128) -> bool {
        self.timestamp.elapsed().as_millis() <= threshold_ms
    }

    pub(crate) fn undo_context(&self, context: &mut String) {
        if context.ends_with(&self.committed_text) {
            let trim_len = context.len() - self.committed_text.len();
            context.truncate(trim_len);
            if context.ends_with(' ') {
                context.pop();
            }
        }
    }
}

/// Cached LPS parse, ranked candidates, and RankFeatures for the active composing buffer.
/// Eliminates duplicate parses in `get_lps_letter_chips()` and enables online perceptron
/// updates in `select_candidate()` for LPS.
pub(crate) struct LpsParseCache {
    pub(crate) input: String,
    pub(crate) mode: PhoneticEngineMode,
    pub(crate) is_private: bool,
    pub(crate) last_candidates: Vec<String>,
    pub(crate) last_raw_cands: Vec<lekhani_parser::lps::LpsCandidate>,
    pub(crate) last_features: Vec<lekhani_core::phonetic::ranking::RankFeatures>,
}

pub(crate) struct SessionState {
    pub(crate) layout: LekhaniLayoutType,
    /// Raw composing buffer.  Always kept as valid Unicode; grapheme operations
    /// use `unicode-segmentation` to avoid splitting multi-byte clusters.
    pub(crate) composing_buffer: String,
    /// Last ~256 chars before the cursor, obtained from `getTextBeforeCursor()`.
    /// Used by the AI layer for contextual homophone ranking.
    pub(crate) surrounding_context: String,
    /// Tracked character count of surrounding_context to avoid repeated O(n) scans
    pub(crate) surrounding_context_len: usize,
    /// Pre-computed byte spans `(start, end)` of up to the last 16 whitespace-delimited words in `surrounding_context`
    pub(crate) context_word_spans: Vec<(usize, usize)>,
    /// Characters immediately following the cursor (up to 64 chars) from `getTextAfterCursor()`.
    /// Used by the AI layer for bi-directional context scoring.
    pub(crate) right_context: String,
    /// Whether the session is currently in a secure/incognito field.
    /// When true: no learning, no clipboard capture, auto English layout.
    pub(crate) is_private_field: bool,
    /// Whether autonomous learning of words from typing is enabled.
    pub(crate) auto_learn_enabled: bool,
    /// Memento of last committed word, optional preceding word, and timestamp.
    /// Used for rapid backspace mistake penalty (<1500 ms).
    pub(crate) last_commit_action: Option<CommitAction>,
    /// Bivariate Gaussian spatial touch model for fat-finger correction
    pub(crate) spatial_model: crate::spatial::SpatialTouchModel,
    /// Uncommitted per-tap touch coordinates `(key, x, y)` for the active word.
    /// Calibrated into `spatial_model` ONLY after a clean commit (never on typos or backspaced words).
    pub(crate) pending_touch_samples: Vec<(String, f32, f32)>,
    pub(crate) had_backspace_in_word: bool,
    pub(crate) spatial_aspect_bucket: &'static str,
    /// Whether initial Kar auto-promotion and post-consonant demotion is enabled
    pub(crate) smart_initial_kar_enabled: bool,
    /// Whether geminate consonant double-tap shortcut is enabled
    pub(crate) geminate_double_tap_enabled: bool,
    /// Whether Hasanta ligature quick-picks are enabled
    pub(crate) hasanta_conjuncts_enabled: bool,
    /// Timestamp and character of last consonant keystroke for rapid double-tap geminates
    pub(crate) last_consonant_tap: Option<(char, std::time::Instant)>,
    /// Whether pure classic Avro mode is enabled (bypassing AI reranking & Anvaya)
    pub(crate) pure_avro_mode: bool,
    /// Shared phonetic engine mode (Smart vs Classic) for Avro & LPS
    pub(crate) phonetic_mode: PhoneticEngineMode,
    /// Bayesian dampener for retro-corrections
    pub(crate) retro_dampener: RetroDampener,
    /// Per-keystroke LPS parse/feature cache (invalidated on context, mode, layout, commit, reset)
    pub(crate) lps_cache: Option<LpsParseCache>,
    /// Character indices explicitly resolved by tapping an LPS letter chip in the active word.
    /// Automatically skipped in subsequent chip lists and cleared on commit / reset / layout switch.
    pub(crate) pinned_lps_positions: Vec<usize>,
    /// True when `composing_buffer` contains synthetic `lps::exact()` operators inserted by
    /// a chip tap or Classic backspace rather than typed directly by the user.
    pub(crate) lps_buffer_from_chip: bool,
    /// Stashed `(old_raw, old_committed_bn, timestamp)` after a rapid backspace so committing
    /// a different Bengali spelling within 5s records `old_raw -> new_word` into `input_error_map`.
    pub(crate) pending_retype_correction: Option<(String, String, std::time::Instant)>,
    /// Bounded local-only user trigram memory: `(prev2, prev1) -> Vec<(next, count)>`.
    /// Never exported or transmitted off-device; capped at 128 contexts × 3 continuations.
    pub(crate) user_trigrams: std::collections::HashMap<(String, String), Vec<(String, u16)>>,
}

impl SessionState {
    pub(crate) fn is_classic_mode(&self) -> bool {
        self.pure_avro_mode || self.phonetic_mode == PhoneticEngineMode::Classic
    }

    /// Records a local-only `(prev2, prev1) -> next` trigram with bounded storage.
    pub(crate) fn record_user_trigram(&mut self, prev2: &str, prev1: &str, next: &str) {
        if prev2.is_empty() || prev1.is_empty() || next.is_empty() {
            return;
        }
        const MAX_TRIGRAM_CONTEXTS: usize = 128;
        const MAX_TRIGRAM_CONTINUATIONS: usize = 3;
        let key = (prev2.to_string(), prev1.to_string());
        if !self.user_trigrams.contains_key(&key)
            && self.user_trigrams.len() >= MAX_TRIGRAM_CONTEXTS
        {
            if let Some(evict_key) = self
                .user_trigrams
                .iter()
                .min_by_key(|(_, list)| list.iter().map(|(_, c)| *c).sum::<u16>())
                .map(|(k, _)| k.clone())
            {
                self.user_trigrams.remove(&evict_key);
            }
        }
        let list = self.user_trigrams.entry(key).or_default();
        if let Some(entry) = list.iter_mut().find(|(w, _)| w == next) {
            entry.1 = entry.1.saturating_add(1);
        } else {
            list.push((next.to_string(), 1));
        }
        list.sort_by_key(|a| std::cmp::Reverse(a.1));
        if list.len() > MAX_TRIGRAM_CONTINUATIONS {
            list.truncate(MAX_TRIGRAM_CONTINUATIONS);
        }
    }

    /// Returns up to `limit` local-only trigram continuations for the trailing 2 words of context.
    pub(crate) fn lookup_user_trigrams(&self, limit: usize) -> Vec<String> {
        let mut words_buf = [""; 16];
        let count = self.fill_context_words(&mut words_buf);
        if count < 2 {
            return Vec::new();
        }
        let key = (
            words_buf[count - 2].to_string(),
            words_buf[count - 1].to_string(),
        );
        self.user_trigrams
            .get(&key)
            .map(|list| list.iter().take(limit).map(|(w, _)| w.clone()).collect())
            .unwrap_or_default()
    }

    pub(crate) fn append_to_context(&mut self, text: &str) {
        if !self.surrounding_context.is_empty() {
            self.surrounding_context.push(' ');
            self.surrounding_context_len += 1;
        }
        self.surrounding_context.push_str(text);
        self.surrounding_context_len += text.chars().count();
        if self.surrounding_context_len > MAX_CONTEXT_CHARS {
            let trim_chars = self.surrounding_context_len - MAX_CONTEXT_CHARS;
            let trim_at = self
                .surrounding_context
                .char_indices()
                .nth(trim_chars)
                .map(|(i, _)| i)
                .unwrap_or(0);
            self.surrounding_context.drain(..trim_at);
            self.surrounding_context_len = MAX_CONTEXT_CHARS;
        }
        self.rebuild_context_spans();
    }

    pub(crate) fn rebuild_context_spans(&mut self) {
        self.context_word_spans.clear();
        let base = self.surrounding_context.as_ptr() as usize;
        for w in self.surrounding_context.split_whitespace().rev().take(16) {
            let start = (w.as_ptr() as usize) - base;
            self.context_word_spans.push((start, start + w.len()));
        }
        self.context_word_spans.reverse();
    }

    #[inline]
    pub(crate) fn fill_context_words<'a>(&'a self, buffer: &mut [&'a str; 16]) -> usize {
        let count = self.context_word_spans.len().min(16);
        for (i, &(s, e)) in self.context_word_spans.iter().take(count).enumerate() {
            buffer[i] = &self.surrounding_context[s..e];
        }
        count
    }
}

pub(crate) fn is_honorific_shift_internal(typed: &str, candidate: &str) -> bool {
    if lekhani_ai::AnvayaAgreementEngine::is_honorific_shift(typed, candidate) {
        return true;
    }
    let cand_tier = lekhani_ai::AnvayaAgreementEngine::classify_verb_tier(candidate);
    if cand_tier == lekhani_ai::VerbConjugationTier::Neutral {
        return false;
    }

    if typed.is_ascii() {
        let clean = typed.to_ascii_lowercase();
        let typed_tier = if clean.ends_with("chen")
            || clean.ends_with("ben")
            || clean.ends_with("len")
            || clean.ends_with("ten")
            || clean.ends_with("en")
        {
            lekhani_ai::VerbConjugationTier::Formal
        } else if clean.ends_with("chis")
            || clean.ends_with("is")
            || clean.ends_with("bi")
            || clean.ends_with("li")
            || clean.ends_with("ti")
        {
            lekhani_ai::VerbConjugationTier::Intimate
        } else if clean.ends_with("cho")
            || clean.ends_with('o')
            || clean.ends_with("be")
            || clean.ends_with("le")
            || clean.ends_with("te")
        {
            lekhani_ai::VerbConjugationTier::Familiar
        } else {
            lekhani_ai::VerbConjugationTier::Neutral
        };

        if typed_tier != lekhani_ai::VerbConjugationTier::Neutral && typed_tier != cand_tier {
            return true;
        }

        let parser = crate::avro::get_avro_parser();
        let pure = parser.convert(typed);
        if lekhani_ai::AnvayaAgreementEngine::is_honorific_shift(&pure, candidate) {
            return true;
        }
    }
    false
}

pub(crate) fn get_context_words<'a>(context: &'a str, buffer: &mut [&'a str; 16]) -> usize {
    let mut count = 0;
    for w in context.split_whitespace().rev().take(16) {
        buffer[count] = w;
        count += 1;
    }
    buffer[..count].reverse();
    count
}

/// Helper to retrieve next-word predictions combining:
/// 1. Personalized user bigrams from AutonomousLearner
/// 2. Statistical N-gram predictions
/// 3. Semantic GRU neural candidates blended with context-adaptive alpha
///    computed via `lekhani_neural::predictor::compute_neural_alpha`.
///    Low alpha (0.15) when N-gram is confident; high alpha (0.65) when N-gram has no data.
pub(crate) fn get_bengali_next_words(context: &str, right_context: Option<&str>) -> Vec<String> {
    let mut words_buf = [""; 16];
    let count = get_context_words(context, &mut words_buf);
    if count == 0 {
        return Vec::new();
    }
    let words = &words_buf[..count];
    let last_word = words.last().copied();

    let mut ngram_results: Vec<String> = Vec::with_capacity(5);

    // 1. Personalized User Bigrams from AutonomousLearner
    let db = get_core_database();
    if let (Some(last), Ok(learner)) = (last_word, db.learner.read()) {
        let user_conts = learner.get_top_user_continuations(last, 3);
        for cont in user_conts {
            if !ngram_results.contains(&cont) {
                ngram_results.push(cont);
            }
        }
    }

    // 2. Statistical N-gram predictions with actual log-prob scoring (B2)
    let predictor = get_next_word_predictor();
    let scored_predictions = predictor.predict_next_scored(words, 5);
    let ngram_top_log_prob = scored_predictions
        .first()
        .map(|(_, s)| *s)
        .unwrap_or(if ngram_results.is_empty() { -4.0 } else { -1.5 });

    for (pred, _) in scored_predictions {
        if !ngram_results.contains(&pred) {
            ngram_results.push(pred);
            if ngram_results.len() >= 5 {
                break;
            }
        }
    }

    // Bidirectional scoring if right_context is present (C5)
    if let Some(rc) = right_context {
        let right_word = rc.split_whitespace().next();
        if right_word.is_some() && !words.is_empty() && ngram_results.len() > 1 {
            let scorer = get_context_scorer();
            scorer.rank_candidates_in_place_bidirectional(words, right_word, &mut ngram_results);
        }
    }

    // 3. Neural GRU semantic blend with context-adaptive alpha using real log-prob (B3)
    // Filter neural-only tokens to valid standalone Bengali words in the dictionary and
    // protect Slot 0 so biased GRU mode tokens (e.g. "নাগর") never displace N-gram / user matches.
    let neural_opt = if is_phonetic_warming() {
        try_get_neural_predictor()
    } else {
        Some(get_neural_predictor())
    };
    let mut out = if let Some(neural) = neural_opt {
        let neural_cands: Vec<_> = neural
            .predict_candidates(context, 4)
            .into_iter()
            .filter(|nc| {
                let w = nc.word.as_str();
                if ngram_results.iter().any(|ng| ng == w) {
                    return true;
                }
                w.chars().count() >= 2
                    && w.chars().all(|c| {
                        ('\u{0980}'..='\u{09FF}').contains(&c)
                            && !('\u{09E6}'..='\u{09EF}').contains(&c)
                    })
                    && db.trie.get_frequency(w) > 0
            })
            .collect();
        if !neural_cands.is_empty() {
            let alpha = lekhani_neural::predictor::compute_neural_alpha(
                ngram_top_log_prob,
                true,  // get_bengali_next_words is always called after a word boundary
                count, // context_word_count: number of words in context
            );
            let mut blended = neural
                .blend_candidates(&ngram_results, &neural_cands, alpha)
                .into_iter()
                .take(5)
                .collect::<Vec<_>>();
            if let Some(primary) = ngram_results.first() {
                if blended.first() != Some(primary) {
                    blended.retain(|w| w != primary);
                    blended.insert(0, primary.clone());
                    blended.truncate(5);
                }
            }
            blended
        } else {
            ngram_results
        }
    } else {
        ngram_results
    };
    // Enforce canonical NFC and deduplicate (prevents NFD/NFC pairs like "যায়" vs "যায়").
    let mut seen_nfc = std::collections::HashSet::with_capacity(out.len());
    let mut deduped = Vec::with_capacity(out.len());
    for word in out.drain(..) {
        let norm = nfc_normalize(&word);
        if !norm.is_empty() && seen_nfc.insert(norm.clone()) {
            deduped.push(norm);
        }
    }
    deduped
}

/// Helper to classify candidate text into semantic CandidateKind
pub fn classify_candidate(
    input: &str,
    cand: &str,
    index: usize,
    db: &PhoneticDatabase,
) -> CandidateKind {
    let lower = input.to_lowercase();
    if cand.is_empty() {
        return CandidateKind::ContextualAi;
    }
    // 1. Numeric / currency / digit unit
    if cand
        .chars()
        .any(|c| ('\u{09E6}'..='\u{09EF}').contains(&c) || c.is_ascii_digit())
        && (cand.contains("টাকা")
            || cand.contains("টি")
            || cand.contains("টা")
            || cand.starts_with('৳')
            || cand.starts_with('$')
            || cand.chars().all(|c| {
                ('\u{09E6}'..='\u{09EF}').contains(&c)
                    || c.is_ascii_digit()
                    || c == '.'
                    || c == ','
                    || c == ' '
            }))
    {
        return CandidateKind::NumericLiteral;
    }
    // 2. English / Acronym passthrough
    if cand.is_ascii() {
        return CandidateKind::EnglishPassthrough;
    }
    // 3. Learned Memory
    if let Ok(learner) = db.learner.read() {
        if learner.lookup_input_error(input) == Some(cand)
            || learner.lookup_input_error(&lower) == Some(cand)
            || learner.candidate_memory.get(input).map(|s| s.as_str()) == Some(cand)
            || learner.candidate_memory.get(&lower).map(|s| s.as_str()) == Some(cand)
            || learner.custom_user_words.contains(cand)
        {
            return CandidateKind::LearnedMemory;
        }
    }
    // 4. Deterministic Avro
    let def = crate::avro::get_avro_parser().convert(input);
    if !def.is_empty() && cand == def {
        return CandidateKind::DeterministicAvro;
    }
    // 5. Grammar Concordant
    if !def.is_empty() && lekhani_ai::AnvayaAgreementEngine::is_honorific_shift(&def, cand) {
        return CandidateKind::GrammarConcordant;
    }
    // 6. Typo rescue (heuristic: placed at slot 3)
    if index == 3 {
        return CandidateKind::TypoRescue;
    }
    // 7. Contextual AI default
    CandidateKind::ContextualAi
}

// ──────────────────────────────────────────────────────────────────────────────
// Thread-safe session — the primary UniFFI export
// ──────────────────────────────────────────────────────────────────────────────

/// Thread-safe mobile session object exported via UniFFI to Kotlin.
///
/// Lifecycle:
///   1. `AndroidLekhaniSession::new()` — called in `onCreateInputView()`
///   2. `set_private_field()` — called on every `onStartInput()` to enforce
///      password / incognito policy.
///   3. `set_context()` — called after `getTextBeforeCursor()` to refresh AI
///      surrounding-text context.
///   4. `process_key()` / `handle_backspace()` / `handle_space()` — hot path;
///      must remain zero-allocation on the happy path.
///   5. `reset()` — called on `onFinishInput()` to clear composing state.
#[derive(uniffi::Object)]
pub struct AndroidLekhaniSession {
    state: Mutex<SessionState>,
}

impl Default for AndroidLekhaniSession {
    fn default() -> Self {
        Self::new()
    }
}

fn build_lps_chips_for_input(
    input: &str,
    ranked: &[String],
    pinned_positions: &[usize],
) -> Vec<LpsLetterChipItem> {
    let engine = crate::layout::get_lps_engine();
    let expanded = crate::layout::expand_lps_shift_shortcuts(input);
    let (cands, _) = engine.parse(expanded.as_ref());
    build_lps_chips_from_parsed(input, ranked, &cands, pinned_positions)
}

fn build_lps_chips_from_parsed(
    input: &str,
    ranked: &[String],
    cands: &[lekhani_parser::lps::LpsCandidate],
    pinned_positions: &[usize],
) -> Vec<LpsLetterChipItem> {
    if ranked
        .first()
        .is_some_and(|s| !s.is_empty() && s.is_ascii())
    {
        return Vec::new();
    }
    let top_text = ranked
        .first()
        .map(String::as_str)
        .filter(|s| !s.is_empty())
        .unwrap_or("");
    let db = get_core_database();
    let selected = cands
        .iter()
        .find(|c| nfc_normalize(&c.text) == top_text && !c.chips.is_empty())
        .or_else(|| cands.iter().find(|c| !c.chips.is_empty()));

    // Prefer top_text when non-empty so char_index always aligns with Slot 0 (including after
    // dictionary overrides or exact chip taps); fall back to selected candidate text otherwise.
    let reference_text = if !top_text.is_empty() {
        nfc_normalize(top_text)
    } else if let Some(cand) = selected {
        nfc_normalize(&cand.text)
    } else {
        return Vec::new();
    };
    let base_chars: Vec<char> = reference_text.chars().collect();
    if base_chars.is_empty() {
        return Vec::new();
    }

    // Collect raw chip positions: Stage 2 chips (if aligned with reference_text) + symmetric
    // orthographic / vowel-sign alternatives (including inverse chips after exact operators).
    let mut raw_positions: Vec<(usize, String, Vec<String>)> = Vec::new();
    if let Some(cand) = selected {
        if nfc_normalize(&cand.text).chars().count() == base_chars.len() {
            for c in &cand.chips {
                if c.siblings.len() > 1 && c.char_index < base_chars.len() {
                    let base_ch = base_chars[c.char_index];
                    if !lekhani_parser::lps::is_lps_chip_class_aligned(
                        base_ch,
                        &c.active,
                        &c.siblings,
                    ) {
                        continue;
                    }
                    let active_ch = base_ch.to_string();
                    let mut sibs = c.siblings.clone();
                    if !sibs.contains(&active_ch) {
                        sibs.insert(0, active_ch.clone());
                    }
                    raw_positions.push((c.char_index, active_ch, sibs));
                }
            }
        }
    }

    let has_latin_o = input.bytes().any(|b| b == b'o' || b == b'O');
    for (idx, &ch) in base_chars.iter().enumerate() {
        let prev_ch = if idx > 0 {
            base_chars.get(idx - 1).copied()
        } else {
            None
        };
        let is_yaphola_ya = prev_ch == Some('্') && ch == 'য';
        let ortho: &[char] = if is_yaphola_ya {
            &[]
        } else {
            crate::layout::lps_ortho_alts(ch)
        };
        let is_cons =
            ('\u{0995}'..='\u{09B9}').contains(&ch) || ('\u{09DC}'..='\u{09DF}').contains(&ch);
        let next_ch = base_chars.get(idx + 1).copied();
        let next_is_bare_or_end = !matches!(
            next_ch,
            Some('া' | 'ি' | 'ী' | 'ু' | 'ূ' | 'ৃ' | 'ে' | 'ৈ' | 'ো' | 'ৌ' | '্')
        );
        let can_add_okar = has_latin_o && is_cons && next_is_bare_or_end;
        let can_add_yaphola = is_cons
            && (matches!(next_ch, Some('া' | 'ে'))
                || next_ch.is_none()
                || (next_ch == Some('ো') && idx + 2 == base_chars.len()));
        // Extra disambiguation chips surfaced by real-world rare/proper-noun audits:
        // - `ই` <-> `য়` (rescues `alamai`, `kalamai`, `nabilai` -> `আলামাই`, `কালামাই`, `নাবিলাই`)
        // - `ঢ়` -> `রহ` (rescues `farhanur` / `farhana` -> `ফারহানুর` / `ফারহানা`)
        let extra_alt: Option<&str> = match ch {
            'ই' => Some("য়"),
            'য়' => Some("ই"),
            'ঢ়' => Some("রহ"),
            _ => None,
        };

        if ortho.is_empty() && !can_add_okar && !can_add_yaphola && extra_alt.is_none() {
            continue;
        }
        if let Some((_, _, existing_sibs)) = raw_positions.iter_mut().find(|(i, _, _)| *i == idx) {
            for &alt in ortho {
                let s = alt.to_string();
                if !existing_sibs.contains(&s) {
                    existing_sibs.push(s);
                }
            }
            if let Some(ext) = extra_alt {
                let s = ext.to_string();
                if !existing_sibs.contains(&s) {
                    existing_sibs.push(s);
                }
            }
            if can_add_okar {
                let okar_form = format!("{ch}ো");
                if !existing_sibs.contains(&okar_form) {
                    existing_sibs.push(okar_form);
                }
            }
            if can_add_yaphola {
                let ya_form = format!("{ch}্য");
                if !existing_sibs.contains(&ya_form) {
                    existing_sibs.push(ya_form);
                }
            }
        } else {
            let mut sibs = Vec::with_capacity(ortho.len() + 4);
            sibs.push(ch.to_string());
            for &alt in ortho {
                sibs.push(alt.to_string());
            }
            if let Some(ext) = extra_alt {
                let s = ext.to_string();
                if !sibs.contains(&s) {
                    sibs.push(s);
                }
            }
            if can_add_okar {
                let okar_form = format!("{ch}ো");
                if !sibs.contains(&okar_form) {
                    sibs.push(okar_form);
                }
            }
            if can_add_yaphola {
                let ya_form = format!("{ch}্য");
                if !sibs.contains(&ya_form) {
                    sibs.push(ya_form);
                }
            }
            raw_positions.push((idx, ch.to_string(), sibs));
        }
    }

    let score_variant = |idx: usize, sib: &str| -> (usize, i64, i64) {
        let mut out = String::with_capacity(reference_text.len() + sib.len());
        for (i, ch) in base_chars.iter().enumerate() {
            if i == idx {
                out.push_str(sib);
            } else {
                out.push(*ch);
            }
        }
        let variant_nfc = nfc_normalize(&out);
        let mut exact_freq = db.get_frequency(&variant_nfc) as i64;
        let mut rank_pos = ranked
            .iter()
            .position(|r| r == &variant_nfc)
            .unwrap_or(usize::MAX);
        // When swapping a consonant immediately after another bare consonant that forms
        // a licit Bengali cluster (e.g. কাণদ -> ড => কাণ্ড, কষত -> ট => কষ্ট), also check
        // the conjunct form so the chip ranks with the dictionary word's frequency.
        if exact_freq == 0 {
            if let Some(conj) =
                lekhani_parser::lps::build_licit_conjunct_variant(&base_chars, idx, sib)
            {
                let conj_nfc = nfc_normalize(&conj);
                let conj_freq = db.get_frequency(&conj_nfc) as i64;
                if conj_freq > 0 {
                    exact_freq = conj_freq;
                    if let Some(cp) = ranked.iter().position(|r| r == &conj_nfc) {
                        rank_pos = rank_pos.min(cp);
                    }
                }
            }
        }
        let prefix_freq = db
            .trie
            .find_prefix_entries(&variant_nfc, 3)
            .into_iter()
            .map(|(_, f)| f as i64)
            .max()
            .unwrap_or(0);
        let freq_score = (exact_freq * 2) + prefix_freq;
        (rank_pos, exact_freq, freq_score)
    };

    let mut scored_items: Vec<(bool, i64, bool, usize, LpsLetterChipItem)> = raw_positions
        .into_iter()
        .filter_map(|(idx, active, siblings)| {
            if siblings.len() <= 1 || idx >= base_chars.len() {
                return None;
            }
            // Drop any sibling that NFC-normalizes to the exact same text as `active`
            // (prevents dead no-op ghost chips like precomposed 'য়' -> decomposed 'য়').
            // Also block standalone য->জ swaps inside a ্+য conjunct (য-ফলা) regardless of source.
            let is_yaphola_ya = idx > 0 && base_chars[idx - 1] == '্' && base_chars[idx] == 'য';
            let active_nfc = nfc_normalize(&active);
            let mut dedup_nfc = std::collections::HashSet::with_capacity(siblings.len());
            dedup_nfc.insert(active_nfc.clone());
            let mut filtered_sibs: Vec<String> = Vec::with_capacity(siblings.len());
            filtered_sibs.push(active.clone());
            for s in siblings {
                if s == active {
                    continue;
                }
                if is_yaphola_ya && s == "জ" {
                    continue;
                }
                let s_nfc = nfc_normalize(&s);
                if dedup_nfc.insert(s_nfc) {
                    filtered_sibs.push(s);
                }
            }
            if filtered_sibs.len() <= 1 {
                return None;
            }
            // Precompute (rank_pos, exact_freq, freq_score) once per sibling to avoid repeated trie scans in sort_by.
            let mut scored_sibs: Vec<(String, bool, usize, i64, i64)> = filtered_sibs
                .into_iter()
                .map(|s| {
                    let is_act = s == active;
                    let (rpos, efreq, fscore) = score_variant(idx, &s);
                    (s, is_act, rpos, efreq, fscore)
                })
                .collect();
            // Drop speculative য-ফলা (্য) and ও-কার (ো) siblings unless the exact swapped word
            // exists in the dictionary, while always keeping real orthographic alternates.
            scored_sibs.retain(|(s, is_act, _, efreq, _)| {
                *is_act || !(s.ends_with("্য") || s.ends_with('ো')) || *efreq > 0
            });
            if scored_sibs.len() <= 1 {
                return None;
            }
            scored_sibs.sort_by(|a, b| {
                b.1.cmp(&a.1)
                    .then_with(|| a.2.cmp(&b.2))
                    .then_with(|| b.4.cmp(&a.4))
            });
            let best_alt_freq = scored_sibs
                .iter()
                .filter(|(_, is_act, _, _, _)| !*is_act)
                .map(|(_, _, _, _, f)| *f)
                .max()
                .unwrap_or(0);
            let sorted_siblings: Vec<String> =
                scored_sibs.into_iter().map(|(s, _, _, _, _)| s).collect();
            let has_valid = best_alt_freq > 0;
            let is_unresolved = !pinned_positions.contains(&idx);
            Some((
                is_unresolved,
                best_alt_freq,
                has_valid,
                idx,
                LpsLetterChipItem {
                    char_index: idx as u32,
                    active,
                    siblings: sorted_siblings,
                },
            ))
        })
        .collect();

    // Keep all real orthographic alternates (e.g. দ/ড, ন/ণ, ত/ট) even when the intermediate
    // word isn't yet in the dictionary so tapping one chip never traps the user without the next.
    // Order ascending by (is_unresolved, valid, best_alt_freq, char_index) so unresolved positions
    // always sit last (selected first via lastOrNull), while resolved positions keep their
    // inverse chip available as a 1-tap toggle-back.
    scored_items.sort_by(|a, b| {
        a.0.cmp(&b.0)
            .then_with(|| a.2.cmp(&b.2))
            .then_with(|| a.1.cmp(&b.1))
            .then_with(|| a.3.cmp(&b.3))
    });
    scored_items
        .into_iter()
        .map(|(_, _, _, _, item)| item)
        .collect()
}

#[uniffi::export]
impl AndroidLekhaniSession {
    // ── Constructor ──────────────────────────────────────────────────────────

    #[uniffi::constructor]
    pub fn new() -> Self {
        let epoch_now = std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)
            .map(|d| d.as_secs())
            .unwrap_or(0);
        if epoch_now > 0 {
            let db = get_core_database();
            if let Ok(mut l) = db.learner.write() {
                l.decay_if_needed(epoch_now);
            };
        }

        Self {
            state: Mutex::new(SessionState {
                layout: LekhaniLayoutType::Probaho,
                composing_buffer: String::with_capacity(64),
                surrounding_context: String::with_capacity(256),
                surrounding_context_len: 0,
                context_word_spans: Vec::with_capacity(16),
                right_context: String::with_capacity(64),
                is_private_field: false,
                auto_learn_enabled: true,
                last_commit_action: None,
                spatial_model: crate::spatial::SpatialTouchModel::new(),
                pending_touch_samples: Vec::with_capacity(16),
                had_backspace_in_word: false,
                spatial_aspect_bucket: "port",
                smart_initial_kar_enabled: true,
                geminate_double_tap_enabled: false,
                hasanta_conjuncts_enabled: true,
                last_consonant_tap: None,
                pure_avro_mode: false,
                phonetic_mode: PhoneticEngineMode::Smart,
                retro_dampener: RetroDampener::default(),
                lps_cache: None,
                pinned_lps_positions: Vec::with_capacity(4),
                lps_buffer_from_chip: false,
                pending_retype_correction: None,
                user_trigrams: std::collections::HashMap::with_capacity(16),
            }),
        }
    }

    // ── Layout management ────────────────────────────────────────────────────

    /// Set the active typing layout.
    /// Clears the composing buffer to prevent carry-over across layout boundaries.
    pub fn set_layout(&self, layout: LekhaniLayoutType) {
        if let Ok(mut state) = self.state.lock() {
            state.layout = layout;
            state.composing_buffer.clear();
            state.pinned_lps_positions.clear();
            state.lps_buffer_from_chip = false;
            state.pending_retype_correction = None;
            state.pending_touch_samples.clear();
            state.had_backspace_in_word = false;
            let profile = format!("{:?}_{}", state.layout, state.spatial_aspect_bucket);
            state.spatial_model.set_profile(profile);
            state.last_consonant_tap = None;
            state.lps_cache = None;
        }
    }

    /// Return the currently active layout.
    pub fn get_layout(&self) -> LekhaniLayoutType {
        self.state
            .lock()
            .map(|s| s.layout)
            .unwrap_or(LekhaniLayoutType::Probaho)
    }

    /// Returns the letter-level disambiguation chips for the active LPS composing buffer.
    pub fn get_lps_letter_chips(&self) -> Vec<LpsLetterChipItem> {
        if let Ok(state) = self.state.lock() {
            if state.layout == LekhaniLayoutType::LpsPhonetic && !state.composing_buffer.is_empty()
            {
                if let Some(ref cache) = state.lps_cache {
                    if cache.input == state.composing_buffer
                        && cache.mode == state.phonetic_mode
                        && cache.is_private == state.is_private_field
                    {
                        return build_lps_chips_from_parsed(
                            &cache.input,
                            &cache.last_candidates,
                            &cache.last_raw_cands,
                            &state.pinned_lps_positions,
                        );
                    }
                }
                let ranked = crate::layout::resolve_lps_candidates(&state, &state.composing_buffer);
                return build_lps_chips_for_input(
                    &state.composing_buffer,
                    &ranked,
                    &state.pinned_lps_positions,
                );
            }
        }
        Vec::new()
    }

    /// Generates context- and frequency-ranked LPS letter disambiguation chips for an
    /// already-committed Bengali word (used when tapping back into a word in the editor).
    pub fn get_lps_letter_chips_for_word(&self, word: String) -> Vec<LpsLetterChipItem> {
        if word.is_empty() {
            return Vec::new();
        }
        if let Ok(state) = self.state.lock() {
            if state.layout == LekhaniLayoutType::LpsPhonetic {
                let norm = nfc_normalize(&word);
                let exact_latin = lekhani_parser::lps::exact(&norm);
                if exact_latin.is_empty() {
                    return Vec::new();
                }
                let ranked = vec![norm];
                return build_lps_chips_for_input(&exact_latin, &ranked, &[]);
            }
        }
        Vec::new()
    }

    /// Generates canonical exact LPS Latin form for given Bengali text.
    pub fn exact_form(&self, text: String) -> String {
        lekhani_parser::lps::exact(&text)
    }

    /// Returns the current raw composing buffer.
    pub fn get_composing_buffer(&self) -> String {
        self.state
            .lock()
            .map(|s| s.composing_buffer.clone())
            .unwrap_or_default()
    }

    /// Applies an in-flight LPS letter disambiguation chip at `char_index` without committing
    /// or inserting a trailing space, keeping composition active for subsequent keystrokes.
    pub fn apply_lps_letter_chip(
        &self,
        char_index: u32,
        replacement: String,
    ) -> Result<TypingResult, LekhaniError> {
        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        if state.layout != LekhaniLayoutType::LpsPhonetic || state.composing_buffer.is_empty() {
            let preedit = state.composing_buffer.clone();
            return Ok(TypingResult {
                cursor_position: preedit.chars().count() as u32,
                preedit,
                commit_text: None,
                candidates: Vec::new(),
            });
        }

        let current_ranked = crate::layout::resolve_lps_candidates(&state, &state.composing_buffer);
        let base_text = current_ranked
            .first()
            .cloned()
            .unwrap_or_else(|| state.composing_buffer.clone());
        let base_chars: Vec<char> = base_text.chars().collect();
        let idx = char_index as usize;

        let updated = if idx < base_chars.len() && !replacement.is_empty() {
            let mut out = String::with_capacity(base_text.len() + replacement.len());
            for (i, ch) in base_chars.iter().enumerate() {
                if i == idx {
                    out.push_str(&replacement);
                } else {
                    out.push(*ch);
                }
            }
            nfc_normalize(&out)
        } else {
            nfc_normalize(&base_text)
        };

        let db = get_core_database();
        // Respect the user's explicit chip pick verbatim — never silently rewrite it
        // to a conjunct form behind their back.
        if !state.is_private_field
            && state.auto_learn_enabled
            && !state.is_classic_mode()
            && !state.lps_buffer_from_chip
            && !state
                .composing_buffer
                .contains(['-', '`', '\'', '+', '^', '\\'])
            && updated.chars().count() >= 2
            && (db.is_exact_dictionary_word(&updated) || db.trie.contains_exact(&updated))
        {
            if let Ok(mut learner) = db.learner.write() {
                learner.record_candidate_selection_direct(&state.composing_buffer, &updated);
                learner.record_input_error_direct(&state.composing_buffer, &updated);
            }
        }

        let exact_latin = lekhani_parser::lps::exact(&updated);
        if !exact_latin.is_empty() {
            state.composing_buffer = exact_latin;
            state.lps_buffer_from_chip = true;
        }
        // Invalidate cached LPS parse and pin this position so the strip advances cleanly
        // to the next unresolved ambiguous letter in the active word.
        if !state.pinned_lps_positions.contains(&idx) {
            state.pinned_lps_positions.push(idx);
        }
        state.lps_cache = None;

        let mut candidates = crate::layout::resolve_lps_candidates(&state, &state.composing_buffer);
        // Surface valid dictionary conjunct (e.g. কাণড -> কাণ্ড) as a Slot 1 suggestion
        // WITHOUT overwriting the user's exact chip choice at Slot 0.
        if !db.is_exact_dictionary_word(&updated) && !db.trie.contains_exact(&updated) {
            if let Some(conj) =
                lekhani_parser::lps::build_licit_conjunct_variant(&base_chars, idx, &replacement)
            {
                let conj_nfc = nfc_normalize(&conj);
                if (db.is_exact_dictionary_word(&conj_nfc) || db.trie.contains_exact(&conj_nfc))
                    && !candidates.iter().any(|c| c == &conj_nfc)
                {
                    let insert_at = candidates.len().min(1);
                    candidates.insert(insert_at, conj_nfc);
                }
            }
        }
        if let Some(pos) = candidates.iter().position(|c| c == &updated) {
            if pos != 0 {
                candidates.remove(pos);
                candidates.insert(0, updated.clone());
            }
        } else {
            candidates.insert(0, updated.clone());
        }

        Ok(TypingResult {
            cursor_position: updated.graphemes(true).count() as u32,
            preedit: updated,
            commit_text: None,
            candidates,
        })
    }

    /// Transliterates the given raw Latin string into pure, rule-based deterministic Avro (NFC),
    /// completely bypassing any surrounding context, N-gram scorer, or AI contextual adaptation.
    pub fn transliterate_pure_avro(&self, raw: String) -> String {
        let (primary, _) = crate::avro::transliterate_avro(&raw);
        crate::probaho::nfc_normalize(&primary)
    }

    /// Enable or disable auto-promotion of word-initial vowel signs (e.g. া -> আ)
    /// and post-consonant demotion (e.g. ক + আ -> কা).
    pub fn set_smart_initial_kar_enabled(&self, enabled: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.smart_initial_kar_enabled = enabled;
        }
    }

    /// Enable or disable double-tap consonant gemination (e.g. ত + ত -> ত্ত).
    pub fn set_geminate_double_tap_enabled(&self, enabled: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.geminate_double_tap_enabled = enabled;
        }
    }

    /// Enable or disable dynamic conjunct suggestions on Hasanta (`্`).
    pub fn set_hasanta_conjuncts_enabled(&self, enabled: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.hasanta_conjuncts_enabled = enabled;
        }
    }

    // ── Privacy / incognito policy ───────────────────────────────────────────

    /// Called on every `onStartInput()`.
    ///
    /// When `is_private` is `true` (password fields, incognito text areas):
    /// - Freezes dictionary learning and clipboard capture.
    /// - Clears transient composing buffers.
    ///
    /// Note: Layout switching to English is managed by the Android IME layer (`switchLayout`),
    /// preserving the user's layout preferences.
    pub fn set_private_field(&self, is_private: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.is_private_field = is_private;
            if is_private {
                state.composing_buffer.clear();
            }
        }
    }

    /// Returns whether the session is currently in a private/password field.
    pub fn is_private_field(&self) -> bool {
        self.state
            .lock()
            .map(|s| s.is_private_field)
            .unwrap_or(false)
    }

    /// Enable or disable autonomous dictionary learning from user typing.
    pub fn set_auto_learn_enabled(&self, enabled: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.auto_learn_enabled = enabled;
        }
    }

    /// Returns whether autonomous dictionary learning is enabled.
    pub fn is_auto_learn_enabled(&self) -> bool {
        self.state
            .lock()
            .map(|s| s.auto_learn_enabled)
            .unwrap_or(true)
    }

    /// Enable or disable Pure Classic Avro Mode (bypasses all AI ranking & Anvaya).
    pub fn set_pure_avro_mode(&self, enabled: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.pure_avro_mode = enabled;
            state.phonetic_mode = if enabled {
                PhoneticEngineMode::Classic
            } else {
                PhoneticEngineMode::Smart
            };
            state.lps_cache = None;
        }
    }

    /// Returns whether Pure Classic Avro Mode is currently enabled.
    pub fn is_pure_avro_mode(&self) -> bool {
        self.state.lock().map(|s| s.pure_avro_mode).unwrap_or(false)
    }

    /// Set the phonetic engine mode (Smart AI vs Classic deterministic) for Avro & LPS.
    pub fn set_phonetic_mode(&self, mode: PhoneticEngineMode) {
        if let Ok(mut state) = self.state.lock() {
            state.phonetic_mode = mode;
            state.pure_avro_mode = mode == PhoneticEngineMode::Classic;
            state.lps_cache = None;
        }
    }

    /// Returns the active phonetic engine mode (Smart or Classic).
    pub fn get_phonetic_mode(&self) -> PhoneticEngineMode {
        self.state
            .lock()
            .map(|s| s.phonetic_mode)
            .unwrap_or(PhoneticEngineMode::Smart)
    }

    /// Enable or disable bilingual hyphen/unhyphenated clitic resolution (default: false).
    pub fn set_bilingual_clitic_enabled(&self, enabled: bool) {
        crate::avro::set_bilingual_clitic_enabled(enabled);
    }

    /// Returns whether bilingual clitic resolution is currently enabled.
    pub fn is_bilingual_clitic_enabled(&self) -> bool {
        crate::avro::is_bilingual_clitic_enabled()
    }

    // ── Surrounding text context ─────────────────────────────────────────────

    /// Provide the text before the cursor (from `getTextBeforeCursor(256, 0)`)
    /// for contextual homophone disambiguation in the AI scorer.
    pub fn set_context(&self, context: String) {
        if let Ok(mut state) = self.state.lock() {
            // Cap at MAX_CONTEXT_CHARS to prevent unbounded growth over a long session.
            // Trim from the start, always keeping the tail (most recent context).
            let char_count = context.chars().count();
            if char_count > MAX_CONTEXT_CHARS {
                let trim_chars = char_count - MAX_CONTEXT_CHARS;
                let trim_at = context
                    .char_indices()
                    .nth(trim_chars)
                    .map(|(i, _)| i)
                    .unwrap_or(0);
                state.surrounding_context = context[trim_at..].to_string();
            } else {
                state.surrounding_context = context;
            }
            state.surrounding_context_len = state.surrounding_context.chars().count();
            state.rebuild_context_spans();
            state.lps_cache = None;
        }
    }

    /// Provide the text after the cursor (from `getTextAfterCursor(64, 0)`)
    /// for bi-directional contextual ranking in the AI scorer.
    pub fn set_right_context(&self, context: String) {
        if let Ok(mut state) = self.state.lock() {
            let char_count = context.chars().count();
            if char_count > 64 {
                let trim_at = context
                    .char_indices()
                    .nth(64)
                    .map(|(i, _)| i)
                    .unwrap_or(context.len());
                state.right_context = context[..trim_at].to_string();
            } else {
                state.right_context = context;
            }
            state.lps_cache = None;
        }
    }

    // ── Spatial touch correction ─────────────────────────────────────────────

    /// Update keyboard geometry for spatial touch error correction.
    /// Called from Android when onSizeChanged() or layout switch occurs.
    pub fn update_keyboard_geometry(&self, configs: Vec<crate::spatial::KeyGeometryConfig>) {
        if let Ok(mut state) = self.state.lock() {
            let mut max_x: f32 = 0.0;
            let mut max_y: f32 = 0.0;
            for c in &configs {
                max_x = max_x.max(c.center_x + c.width * 0.5);
                max_y = max_y.max(c.center_y + c.height * 0.5);
            }
            if max_y > 0.0 {
                state.spatial_aspect_bucket = if max_x / max_y > 2.8 { "land" } else { "port" };
            }
            let profile = format!("{:?}_{}", state.layout, state.spatial_aspect_bucket);
            state.spatial_model.set_profile(profile);
            state.spatial_model.update_geometry(configs);
        }
    }

    /// Retrieve spatial log-probability for a given key label at touch coordinate (x, y).
    pub fn get_spatial_log_prob(&self, key: String, touch_x: f32, touch_y: f32) -> f32 {
        self.state
            .lock()
            .map(|s| s.spatial_model.log_prob_for_key(&key, touch_x, touch_y))
            .unwrap_or(-20.0)
    }

    /// Rank candidate keys by descending spatial probability at touch coordinate (x, y).
    pub fn rank_spatial_keys(
        &self,
        touch_x: f32,
        touch_y: f32,
        top_k: u32,
    ) -> Vec<crate::spatial::SpatialKeyCandidate> {
        self.state
            .lock()
            .map(|s| {
                s.spatial_model
                    .rank_keys_at(touch_x, touch_y, top_k as usize)
            })
            .unwrap_or_default()
    }

    /// Calibrates the personal spatial touch model with a verified key tap coordinate (x, y).
    pub fn record_touch_sample(&self, key: String, touch_x: f32, touch_y: f32) {
        if let Ok(mut state) = self.state.lock() {
            state
                .spatial_model
                .record_touch_sample(&key, touch_x, touch_y);
        }
    }

    /// Exports learned touch calibration offsets to a compact JSON string for DPS persistence.
    pub fn export_spatial_calibration(&self) -> String {
        self.state
            .lock()
            .map(|s| s.spatial_model.export_calibration_json())
            .unwrap_or_else(|_| "{}".to_string())
    }

    /// Imports personal touch calibration offsets from JSON and restores active key offsets.
    pub fn import_spatial_calibration(&self, json_str: String) -> bool {
        if let Ok(mut state) = self.state.lock() {
            state.spatial_model.import_calibration_json(&json_str)
        } else {
            false
        }
    }

    /// Process a typed character or key token with physical touch coordinates (x, y).
    /// Incorporates bivariate Gaussian spatial probabilities to handle fat-finger errors
    /// on key boundaries across the active composing word, and queues touch samples for
    /// verified post-commit calibration (never calibrating on unverified/mistyped taps).
    pub fn process_key_with_touch(
        &self,
        key: String,
        touch_x: f32,
        touch_y: f32,
    ) -> Result<TypingResult, LekhaniError> {
        let mut result = self.process_key(key.clone())?;
        if !touch_x.is_finite() || !touch_y.is_finite() {
            return Ok(result);
        }

        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        if result.commit_text.is_some() || state.composing_buffer.is_empty() {
            state.pending_touch_samples.clear();
            state.had_backspace_in_word = false;
            let profile = format!("{:?}_{}", state.layout, state.spatial_aspect_bucket);
            state.spatial_model.set_profile(profile);
            return Ok(result);
        }

        if state.pending_touch_samples.len() < 32 {
            state.pending_touch_samples.push((key, touch_x, touch_y));
        }

        if !state.spatial_model.is_empty() && state.phonetic_mode != PhoneticEngineMode::Classic {
            let raw_buf = state.composing_buffer.clone();
            crate::spatial::evaluate_spatial_neighbors(
                state.layout,
                &state.spatial_model,
                &state.pending_touch_samples,
                &raw_buf,
                &mut result,
            );
        }

        Ok(result)
    }

    // ── Key processing hot path ──────────────────────────────────────────────

    /// Process a typed character or key token.
    ///
    /// # Performance contract
    /// This method must perform **zero heap allocations** on the happy path
    /// (non-Hasanta, non-word-start characters in Probaho layout).
    /// All buffers are pre-allocated in `new()`.
    pub fn process_key(&self, key: String) -> Result<TypingResult, LekhaniError> {
        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        if key == " " {
            drop(state);
            return self.handle_space();
        }

        // Universal punctuation flush across all layouts:
        // Punctuation and newlines immediately flush the composing buffer as committed text.
        // Exception: In Avro layout, a dot preceded by purely numeric digits is a decimal fraction separator (e.g. 8.4, 21.7).
        let is_phonetic = state.layout == LekhaniLayoutType::Avro
            || state.layout == LekhaniLayoutType::LpsPhonetic;
        let is_decimal_dot_in_flight = key == "."
            && is_phonetic
            && !state.composing_buffer.is_empty()
            && state
                .composing_buffer
                .chars()
                .all(|c| c.is_ascii_digit() || ('\u{09E6}'..='\u{09EF}').contains(&c));
        let is_url_email_sep_in_flight = (key == "." || key == ":")
            && is_phonetic
            && crate::avro::is_url_or_email_token(&state.composing_buffer);
        let is_fixed_bengali = matches!(
            state.layout,
            LekhaniLayoutType::Probaho
                | LekhaniLayoutType::National
                | LekhaniLayoutType::Probhat
                | LekhaniLayoutType::Gboard
        );
        let is_common_delim = matches!(
            key.as_str(),
            "। " | "।"
                | "॥"
                | ","
                | ";"
                | "?"
                | "!"
                | "."
                | "\n"
                | "("
                | ")"
                | "["
                | "]"
                | "{"
                | "}"
                | "<"
                | ">"
                | "\""
                | "—"
                | "–"
                | "…"
                | "•"
        );
        let is_fixed_bn_non_letter = is_fixed_bengali
            && key.chars().count() == 1
            && key.chars().next().is_some_and(|c| {
                c.is_ascii_digit()
                    || ('\u{09E6}'..='\u{09EF}').contains(&c)
                    || matches!(
                        c,
                        '/' | '+'
                            | '-'
                            | '\''
                            | '`'
                            | '^'
                            | '\\'
                            | '@'
                            | '#'
                            | '$'
                            | '%'
                            | '&'
                            | '*'
                            | '='
                            | '_'
                            | '~'
                            | '|'
                            | '৳'
                            | '€'
                            | '£'
                            | '¥'
                            | '₹'
                    )
            });
        let is_punct = (is_common_delim || (key == ":" && !is_phonetic) || is_fixed_bn_non_letter)
            && !is_decimal_dot_in_flight
            && !is_url_email_sep_in_flight;

        if is_punct {
            let mut committed =
                if state.layout == LekhaniLayoutType::Avro && !state.composing_buffer.is_empty() {
                    let raw = std::mem::take(&mut state.composing_buffer);
                    if state.pure_avro_mode {
                        let parser = crate::avro::get_avro_parser();
                        parser.convert(&raw)
                    } else {
                        let mut words_buf = [""; 16];
                        let count = if !state.surrounding_context.is_empty() {
                            get_context_words(&state.surrounding_context, &mut words_buf)
                        } else {
                            0
                        };
                        let words = &words_buf[..count];
                        let right_word = state.right_context.split_whitespace().next();
                        let (preedit, candidates) =
                            crate::avro::resolve_avro_candidates(&raw, words, right_word);
                        candidates.first().cloned().unwrap_or(preedit)
                    }
                } else if state.layout == LekhaniLayoutType::LpsPhonetic
                    && !state.composing_buffer.is_empty()
                {
                    let raw = std::mem::take(&mut state.composing_buffer);
                    let candidates = crate::layout::resolve_lps_candidates(&state, &raw);
                    candidates.first().cloned().unwrap_or(raw)
                } else {
                    std::mem::take(&mut state.composing_buffer)
                };
            state.composing_buffer = String::with_capacity(64);
            state.pinned_lps_positions.clear();
            state.lps_buffer_from_chip = false;

            let word = committed.clone();
            if !word.is_empty()
                && !state.is_private_field
                && state.auto_learn_enabled
                && !state.is_classic_mode()
                && state.layout != LekhaniLayoutType::English
            {
                let prev_word = state
                    .surrounding_context
                    .split_whitespace()
                    .last()
                    .map(|s| s.to_string());
                let db = get_core_database();
                if let Ok(mut learner) = db.learner.write() {
                    if !word.is_ascii() {
                        if let Some(ref p) = prev_word {
                            learner.observe_committed_pair(p, &word);
                        }
                    }
                }
                state.last_commit_action = Some(CommitAction::new(prev_word, word.clone()));
            }

            let punct_str: &str = if key == "." && state.layout != LekhaniLayoutType::English {
                let last_char = committed
                    .chars()
                    .last()
                    .or_else(|| state.surrounding_context.chars().last());
                let is_digit = last_char
                    .map(|c| c.is_ascii_digit() || ('\u{09E6}'..='\u{09EF}').contains(&c))
                    .unwrap_or(false);
                if is_digit {
                    "."
                } else {
                    "।"
                }
            } else {
                &key
            };

            committed.push_str(punct_str);
            state.append_to_context(&committed);
            state.last_consonant_tap = None;

            let next_words = if state.is_private_field || state.pure_avro_mode {
                Vec::new()
            } else if state.layout == LekhaniLayoutType::English {
                // Fix #1: Filter surrounding_context to only ASCII words so Bengali
                // context accumulated from a previous layout session never leaks into
                // English next-word predictions after punctuation flush.
                let words: Vec<&str> = state
                    .surrounding_context
                    .split_whitespace()
                    .filter(|w| w.is_ascii())
                    .collect();
                crate::english::get_english_next_words(&words, 5)
            } else {
                get_bengali_next_words(&state.surrounding_context, Some(&state.right_context))
            };

            state.retro_dampener.on_word_typed();

            return Ok(TypingResult {
                preedit: String::new(),
                commit_text: Some(nfc_normalize(&committed)),
                candidates: next_words,
                cursor_position: 0,
            });
        }

        if state.layout == LekhaniLayoutType::Avro && !state.pure_avro_mode {
            state.composing_buffer.push_str(&key);
            let buf = state.composing_buffer.clone();
            let surr = state.surrounding_context.clone();
            let right = state.right_context.clone();
            drop(state);

            let mut words_buf = [""; 16];
            let count = if !surr.is_empty() {
                get_context_words(&surr, &mut words_buf)
            } else {
                0
            };
            let words = &words_buf[..count];
            let right_word = right.split_whitespace().next();
            let (preedit, candidates) =
                crate::avro::resolve_avro_candidates(&buf, words, right_word);
            let len = preedit.graphemes(true).count() as u32;
            return Ok(TypingResult {
                preedit,
                commit_text: None,
                candidates,
                cursor_position: len,
            });
        }

        crate::layout::get_layout_strategy(state.layout).process_key(&key, &mut state)
    }

    // ── Glide / Gesture Typing ───────────────────────────────────────────────

    /// Decode a continuous swipe/glide path represented by visited key tokens.
    /// Returns the top decoded candidate word to commit immediately, along
    /// with alternative candidates for the candidate strip.
    pub fn decode_glide(&self, keys: Vec<String>) -> Result<TypingResult, LekhaniError> {
        let state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        if keys.len() < 2 {
            return Ok(TypingResult {
                preedit: String::new(),
                commit_text: None,
                candidates: Vec::new(),
                cursor_position: 0,
            });
        }

        match state.layout {
            LekhaniLayoutType::Avro => {
                let raw_token = keys.join("");
                let surr = state.surrounding_context.clone();
                let right = state.right_context.clone();
                drop(state);

                let mut words_buf = [""; 16];
                let count = if !surr.is_empty() {
                    get_context_words(&surr, &mut words_buf)
                } else {
                    0
                };
                let words = &words_buf[..count];
                let right_word = right.split_whitespace().next();
                let (top_word, candidates) =
                    crate::avro::resolve_avro_candidates(&raw_token, words, right_word);

                if candidates.is_empty() {
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else {
                    let len = top_word.graphemes(true).count() as u32;
                    Ok(TypingResult {
                        preedit: top_word.clone(),
                        commit_text: Some(format!("{} ", top_word)),
                        candidates,
                        cursor_position: len,
                    })
                }
            }
            LekhaniLayoutType::English => {
                let mut candidates = crate::english::decode_english_glide(&keys, 5);
                if candidates.is_empty() {
                    let raw = keys.join("").to_lowercase();
                    candidates = crate::english::get_english_candidates(&raw, 5);
                }
                if candidates.is_empty() {
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else {
                    let top_word = candidates[0].clone();
                    let len = top_word.graphemes(true).count() as u32;
                    Ok(TypingResult {
                        preedit: top_word.clone(),
                        commit_text: Some(format!("{} ", top_word)),
                        candidates,
                        cursor_position: len,
                    })
                }
            }
            _ => {
                // Bengali fixed layouts (Probaho, Probhat, National, Gboard)
                // Use grapheme sequence matching heuristic to recover single glide words
                let Some(start_key) = keys.first() else {
                    return Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    });
                };
                let Some(end_key) = keys.last() else {
                    return Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    });
                };
                let db = get_core_database();
                let prefix_2 = if keys.len() >= 2 {
                    format!("{}{}", keys[0], keys[1])
                } else {
                    start_key.clone()
                };
                let mut entries = db.trie.find_prefix_entries(&prefix_2, 300);
                if entries.is_empty() {
                    entries = db.trie.find_prefix_entries(start_key, 1500);
                }
                let path_chars: Vec<char> = keys.iter().filter_map(|k| k.chars().next()).collect();

                let mut scored: Vec<(String, i64)> = Vec::new();
                for (word, freq) in entries {
                    if !word.ends_with(end_key.as_str()) {
                        continue;
                    }
                    let word_chars: Vec<char> = word.chars().collect();
                    let mut key_idx = 0;
                    let mut matched = true;
                    let mut prev = '\0';
                    for &c in &word_chars {
                        if c == prev {
                            continue;
                        }
                        prev = c;
                        let mut found = false;
                        while key_idx < path_chars.len() {
                            if path_chars[key_idx] == c {
                                key_idx += 1;
                                found = true;
                                break;
                            }
                            key_idx += 1;
                        }
                        if !found {
                            matched = false;
                            break;
                        }
                    }
                    if matched {
                        let len_diff =
                            (word.chars().count() as isize - path_chars.len() as isize).abs();
                        scored.push((word.to_string(), freq as i64 - len_diff as i64 * 30));
                    }
                }
                scored.sort_unstable_by_key(|a| std::cmp::Reverse(a.1));
                let mut candidates: Vec<String> =
                    scored.into_iter().take(5).map(|(w, _)| w).collect();

                if candidates.len() > 1 {
                    let words: Vec<&str> = state.surrounding_context.split_whitespace().collect();
                    let scorer = get_context_scorer();
                    candidates = scorer.rank_candidates(&words, &candidates);
                }

                if candidates.is_empty() {
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else {
                    let top_word = candidates[0].clone();
                    let len = top_word.graphemes(true).count() as u32;
                    Ok(TypingResult {
                        preedit: top_word.clone(),
                        commit_text: Some(format!("{} ", top_word)),
                        candidates,
                        cursor_position: len,
                    })
                }
            }
        }
    }

    // ── Dictionary Management & User Data Freedom (Phase 9) ──────────────────

    /// Get all user-learned and custom words.
    pub fn get_user_words(&self) -> Result<Vec<String>, LekhaniError> {
        crate::learner_bridge::get_user_words()
    }

    /// Checks whether `candidate` represents an honorific register shift relative to `typed`.
    #[uniffi::method]
    pub fn is_honorific_shift(&self, typed: String, candidate: String) -> bool {
        crate::context_nlp::is_honorific_shift(&typed, &candidate)
    }

    /// Returns the honorific verb paradigm (Formal, Familiar, Intimate) if `verb` is a recognized inflected verb.
    #[uniffi::method]
    pub fn get_verb_honorific_paradigm(&self, verb: String) -> Vec<String> {
        crate::context_nlp::get_verb_honorific_paradigm(&verb)
    }

    /// Disambiguates between two competing phonetic homophones based on surrounding conversational topic.
    /// Returns the winning candidate, confidence delta, and optional semantic domain hint.
    #[uniffi::method]
    pub fn disambiguate_homophone(
        &self,
        cand_a: String,
        cand_b: String,
    ) -> Option<TopicDisambiguationResult> {
        let ctx = self.state.lock().ok()?.surrounding_context.clone();
        crate::context_nlp::disambiguate_homophone(&ctx, cand_a, cand_b)
    }

    /// Evaluates the candidate list against the active semantic topic vector.
    /// Detects homophones, determines topic-grounded winners, and attaches domain hints.
    #[uniffi::method]
    pub fn annotate_candidate_topics(
        &self,
        candidates: Vec<String>,
    ) -> Vec<CandidateTopicAnnotation> {
        let ctx = match self.state.lock() {
            Ok(s) => s.surrounding_context.clone(),
            Err(_) => return Vec::new(),
        };
        crate::context_nlp::annotate_candidate_topics(&ctx, candidates)
    }

    /// Add a custom word to the user dictionary with high initial priority.
    pub fn add_user_word(&self, word: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::add_user_word(&word)
    }

    /// Delete a word from the user dictionary and memory.
    pub fn delete_user_word(&self, word: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::delete_user_word(&word)
    }

    /// Export the personal learned dictionary and bigram associations to JSON.
    pub fn export_dictionary_json(&self) -> Result<String, LekhaniError> {
        crate::learner_bridge::export_dictionary_json()
    }

    /// Import learned dictionary from JSON.
    pub fn import_dictionary_json(&self, json_content: String) -> Result<u32, LekhaniError> {
        crate::learner_bridge::import_dictionary_json(&json_content)
    }

    /// Import a list of raw words (from Ridmik Keyboard backup, Avro .txt, or word list).
    pub fn import_raw_words(&self, words: Vec<String>) -> Result<u32, LekhaniError> {
        crate::learner_bridge::import_raw_words(&words)
    }

    /// Clear all user-learned vocabulary and associations.
    pub fn clear_user_dictionary(&self) -> Result<bool, LekhaniError> {
        crate::learner_bridge::clear_user_dictionary()
    }

    /// Persist user-learned vocabulary, candidate memory, and bigrams to disk.
    pub fn save_user_learned(&self, path: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::save_user_learned(&path)
    }

    /// Load user-learned vocabulary, candidate memory, and bigrams from disk.
    pub fn load_user_learned(&self, path: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::load_user_learned(&path)
    }

    /// Check if the user learner has unsaved modifications.
    pub fn is_user_learned_dirty(&self) -> bool {
        crate::learner_bridge::is_user_learned_dirty()
    }

    /// Retrieve the count of auto-learned words from typing stream.
    pub fn get_learned_words_count(&self) -> Result<u32, LekhaniError> {
        crate::learner_bridge::get_learned_words_count()
    }

    /// Clear background auto-learned words while preserving explicit user custom words.
    pub fn clear_learned_history(&self) -> Result<bool, LekhaniError> {
        crate::learner_bridge::clear_learned_history()
    }

    /// Add a custom user autocorrect / shortcut rule.
    pub fn add_autocorrect_rule(
        &self,
        trigger: String,
        replacement: String,
    ) -> Result<bool, LekhaniError> {
        crate::learner_bridge::add_autocorrect_rule(&trigger, &replacement)
    }

    /// Delete a custom user autocorrect rule.
    pub fn delete_autocorrect_rule(&self, trigger: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::delete_autocorrect_rule(&trigger)
    }

    /// Clear all custom user autocorrect rules.
    pub fn clear_autocorrect_rules(&self) -> Result<bool, LekhaniError> {
        crate::learner_bridge::clear_autocorrect_rules()
    }

    /// Retrieve all custom user autocorrect rules as a key-value map.
    pub fn get_autocorrect_rules(
        &self,
    ) -> Result<std::collections::HashMap<String, String>, LekhaniError> {
        crate::learner_bridge::get_autocorrect_rules()
    }

    /// Save custom user autocorrect rules to JSON file.
    pub fn save_user_autocorrect(&self, path: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::save_user_autocorrect(&path)
    }

    /// Load custom user autocorrect rules from JSON file.
    pub fn load_user_autocorrect(&self, path: String) -> Result<bool, LekhaniError> {
        crate::learner_bridge::load_user_autocorrect(&path)
    }

    // ── Backspace ────────────────────────────────────────────────────────────

    /// Handle Backspace keypress.
    ///
    /// Deletes exactly one **Unicode grapheme cluster** from the end of the
    /// composing buffer.  This correctly handles multi-codepoint clusters such
    /// as Bengali conjuncts (`ক্ষ` = U+0995 U+09CD U+09B7) and emoji with
    /// skin-tone/gender modifiers, which naïve `String::pop()` would corrupt.
    pub fn handle_backspace(&self) -> Result<TypingResult, LekhaniError> {
        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
        state.last_consonant_tap = None;

        if !state.composing_buffer.is_empty() {
            state.pending_touch_samples.pop();
            state.had_backspace_in_word = true;
            if state.layout == LekhaniLayoutType::Avro {
                // Grapheme-safe removal: pop the last Unicode grapheme cluster,
                // not just the last char code-point. Safe for any future Unicode
                // input into the Avro composing buffer.
                let new_len = state
                    .composing_buffer
                    .grapheme_indices(true)
                    .next_back()
                    .map(|(i, _)| i)
                    .unwrap_or(0);
                state.composing_buffer.truncate(new_len);
                if state.composing_buffer.is_empty() {
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else if state.pure_avro_mode {
                    let (preedit, candidates) =
                        crate::avro::resolve_classic_avro_candidates(&state.composing_buffer);
                    let len = preedit.graphemes(true).count() as u32;
                    Ok(TypingResult {
                        preedit,
                        commit_text: None,
                        candidates,
                        cursor_position: len,
                    })
                } else {
                    let mut words_buf = [""; 16];
                    let count = if !state.surrounding_context.is_empty() {
                        get_context_words(&state.surrounding_context, &mut words_buf)
                    } else {
                        0
                    };
                    let words = &words_buf[..count];
                    let right_word = state.right_context.split_whitespace().next();
                    let (preedit, candidates) = crate::avro::resolve_avro_candidates(
                        &state.composing_buffer,
                        words,
                        right_word,
                    );
                    let len = preedit.graphemes(true).count() as u32;
                    Ok(TypingResult {
                        preedit,
                        commit_text: None,
                        candidates,
                        cursor_position: len,
                    })
                }
            } else if state.layout == LekhaniLayoutType::English {
                state.composing_buffer.pop();
                if state.composing_buffer.is_empty() {
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else {
                    let candidates =
                        crate::english::get_english_candidates(&state.composing_buffer, 5);
                    let len = state.composing_buffer.len() as u32;
                    Ok(TypingResult {
                        preedit: state.composing_buffer.clone(),
                        commit_text: None,
                        candidates,
                        cursor_position: len,
                    })
                }
            } else if state.layout == LekhaniLayoutType::LpsPhonetic {
                if state.lps_buffer_from_chip
                    || state.composing_buffer.ends_with(['\'', '+', '-', '^'])
                {
                    let cur_cands =
                        crate::layout::resolve_lps_candidates(&state, &state.composing_buffer);
                    let mut cur_bengali = cur_cands
                        .first()
                        .cloned()
                        .unwrap_or_else(|| state.composing_buffer.clone());
                    cur_bengali.pop();
                    if cur_bengali.is_empty() {
                        state.composing_buffer.clear();
                        state.pinned_lps_positions.clear();
                        state.lps_buffer_from_chip = false;
                    } else {
                        state.composing_buffer = lekhani_parser::lps::exact(&cur_bengali);
                        state.lps_buffer_from_chip = true;
                    }
                } else {
                    state.composing_buffer.pop();
                }
                if state.composing_buffer.is_empty() {
                    state.pinned_lps_positions.clear();
                    state.lps_buffer_from_chip = false;
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else {
                    let candidates =
                        crate::layout::resolve_lps_candidates(&state, &state.composing_buffer);
                    let preedit = candidates
                        .first()
                        .cloned()
                        .unwrap_or_else(|| state.composing_buffer.clone());
                    let len = unicode_segmentation::UnicodeSegmentation::graphemes(
                        preedit.as_str(),
                        true,
                    )
                    .count() as u32;
                    Ok(TypingResult {
                        preedit,
                        commit_text: None,
                        candidates,
                        cursor_position: len,
                    })
                }
            } else {
                // Key-by-key char deletion for all Bengali fixed layouts
                // (Probaho, National, Probhat, Gboard) inside active composing buffer
                state.composing_buffer.pop();

                if state.composing_buffer.is_empty() {
                    Ok(TypingResult {
                        preedit: String::new(),
                        commit_text: None,
                        candidates: Vec::new(),
                        cursor_position: 0,
                    })
                } else {
                    let len = state.composing_buffer.graphemes(true).count() as u32;
                    let mut candidates = Vec::new();
                    let db = get_core_database();
                    let prefix_matches = db.trie.find_prefix_entries(&state.composing_buffer, 8);
                    candidates.push(state.composing_buffer.clone());
                    for (word, _) in prefix_matches {
                        if !candidates.iter().any(|c| c == word) {
                            candidates.push(word.to_string());
                        }
                    }
                    Ok(TypingResult {
                        preedit: state.composing_buffer.clone(),
                        commit_text: None,
                        candidates,
                        cursor_position: len,
                    })
                }
            }
        } else {
            // Buffer empty — signal Android to delete the preceding character
            // in the target application's InputConnection.
            // Check for rapid backspace mistake penalty (<1500 ms).
            if let Some(action) = state.last_commit_action.take() {
                if action.is_rapid_backspace(1500)
                    && !state.is_private_field
                    && state.auto_learn_enabled
                {
                    let db = get_core_database();
                    if let Ok(mut learner) = db.learner.write() {
                        learner.penalize_mistake(
                            action.previous_word.as_deref(),
                            &action.committed_text,
                        );
                    };
                }
                if action.is_rapid_backspace(2500)
                    && !state.is_private_field
                    && state.auto_learn_enabled
                    && !state.is_classic_mode()
                {
                    if let Some(raw_old) = action.raw_input.clone() {
                        if raw_old.len() > 2
                            && raw_old.len() <= 32
                            && raw_old.bytes().all(|b| b.is_ascii_alphabetic())
                            && !lekhani_parser::lps::has_lps_explicit_operator(&raw_old)
                        {
                            state.pending_retype_correction = Some((
                                raw_old,
                                action.committed_text.clone(),
                                std::time::Instant::now(),
                            ));
                        }
                    }
                }
                action.undo_context(&mut state.surrounding_context);
                state.surrounding_context_len = state.surrounding_context.chars().count();
                state.rebuild_context_spans();
            }

            Ok(TypingResult {
                preedit: String::new(),
                commit_text: None,
                candidates: Vec::new(),
                cursor_position: 0,
            })
        }
    }

    // ── Spacebar ─────────────────────────────────────────────────────────────

    /// Handle Spacebar tap: NFC-normalize and commit the current composing buffer.
    pub fn handle_space(&self) -> Result<TypingResult, LekhaniError> {
        self.handle_space_with_choice(None)
    }

    /// Handle Spacebar tap with an optional user-selected or active UI-highlighted candidate.
    /// If `chosen_candidate` is provided (e.g. from the Android candidate strip),
    /// commits that candidate directly, establishing 100% WYSIWYG synchronization between
    /// the UI highlight and the spacebar commit.
    pub fn handle_space_with_choice(
        &self,
        chosen_candidate: Option<String>,
    ) -> Result<TypingResult, LekhaniError> {
        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        if !state.composing_buffer.is_empty() {
            let raw = std::mem::take(&mut state.composing_buffer);
            // Reallocate the buffer to its pre-allocated capacity to avoid
            // the composing buffer shrinking to zero capacity after `take`.
            state.composing_buffer = String::with_capacity(64);
            let from_chip = state.lps_buffer_from_chip;
            state.pinned_lps_positions.clear();
            state.lps_buffer_from_chip = false;
            let pending_taps = std::mem::take(&mut state.pending_touch_samples);
            let had_backspace = std::mem::take(&mut state.had_backspace_in_word);
            if chosen_candidate.is_none()
                && !had_backspace
                && !state.is_private_field
                && state.auto_learn_enabled
                && !state.is_classic_mode()
            {
                for (tap_key, tx, ty) in pending_taps {
                    state.spatial_model.record_touch_sample(&tap_key, tx, ty);
                }
            }
            let prev_word = state
                .surrounding_context
                .split_whitespace()
                .last()
                .map(|s| s.to_string());

            let mut normalized = crate::layout::get_layout_strategy(state.layout)
                .resolve_space_commit(&raw, &mut state, chosen_candidate.as_deref());
            let word = normalized.clone();
            normalized.push(' ');

            if !state.is_private_field
                && state.auto_learn_enabled
                && !state.is_classic_mode()
                && state.layout != LekhaniLayoutType::English
            {
                let mut prev2_opt: Option<String> = None;
                {
                    let mut wbuf = [""; 16];
                    let wc = state.fill_context_words(&mut wbuf);
                    if wc >= 2 {
                        prev2_opt = Some(wbuf[wc - 2].to_string());
                    }
                }
                let retype_old = state.pending_retype_correction.take();
                let db = get_core_database();
                if let Ok(mut learner) = db.learner.write() {
                    if !word.is_ascii() {
                        learner.observe_and_learn(&word, &db.trie);
                        if let Some(ref p) = prev_word {
                            learner.observe_committed_pair(p, &word);
                        }
                        if let Some((old_raw, old_bn, ts)) = retype_old {
                            if ts.elapsed().as_millis() <= 5000 && old_bn != word {
                                learner.record_input_error_direct(&old_raw, &word);
                            }
                        }
                    }
                }
                if !word.is_ascii() {
                    if let (Some(ref p2), Some(ref p1)) = (prev2_opt, &prev_word) {
                        state.record_user_trigram(p2, p1, &word);
                    }
                }
                let raw_for_action = if matches!(
                    state.layout,
                    LekhaniLayoutType::Avro | LekhaniLayoutType::LpsPhonetic
                ) && !raw.is_empty()
                    && !from_chip
                {
                    Some(raw.clone())
                } else {
                    None
                };
                state.last_commit_action = Some(CommitAction::with_raw(
                    prev_word,
                    word.clone(),
                    raw_for_action,
                ));
            } else {
                state.pending_retype_correction = None;
                state.last_commit_action = None;
            }

            state.append_to_context(&word);
            state.retro_dampener.on_word_typed();

            let next_words = if state.is_private_field || state.pure_avro_mode {
                Vec::new()
            } else if state.layout == LekhaniLayoutType::English {
                let words: Vec<&str> = state.surrounding_context.split_whitespace().collect();
                crate::english::get_english_next_words(&words, 5)
            } else {
                get_bengali_next_words(&state.surrounding_context, Some(&state.right_context))
            };

            Ok(TypingResult {
                preedit: String::new(),
                commit_text: Some(normalized),
                candidates: next_words,
                cursor_position: 0,
            })
        } else {
            state.last_commit_action = None;
            state.retro_dampener.on_word_typed();
            let next_words = if state.is_private_field || state.pure_avro_mode {
                Vec::new()
            } else if state.layout == LekhaniLayoutType::English {
                let words: Vec<&str> = state.surrounding_context.split_whitespace().collect();
                crate::english::get_english_next_words(&words, 5)
            } else {
                get_bengali_next_words(&state.surrounding_context, Some(&state.right_context))
            };

            Ok(TypingResult {
                preedit: String::new(),
                commit_text: Some(" ".to_string()),
                candidates: next_words,
                cursor_position: 0,
            })
        }
    }

    // ── Candidate selection ───────────────────────────────────────────────────

    /// Commit a candidate selected from the strip.
    /// The candidate is NFC-normalized before commitment.
    pub fn select_candidate(&self, candidate: String) -> Result<TypingResult, LekhaniError> {
        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        // ── Fixed Layouts (Probaho, Probhat, Gboard, National) In-Flight Conjunct Substitution ────────────────
        // If a fixed Bengali layout is active and the composing buffer ends with Hasanta (`্`),
        // selecting a conjunct candidate (e.g. `ক্ষ` or `ক্ত`) replaces the base consonant
        // and Hasanta in-place, keeping the composing buffer alive so the typist can
        // seamlessly continue typing subsequent Kars/consonants (e.g. `শিক্` + `ক্ষ` -> `শিক্ষ` + `া` -> `শিক্ষা`).
        if state.layout != LekhaniLayoutType::Avro
            && state.layout != LekhaniLayoutType::English
            && state.layout != LekhaniLayoutType::LpsPhonetic
            && state.composing_buffer.ends_with('্')
        {
            let mut chars: Vec<char> = state.composing_buffer.chars().collect();
            if chars.len() >= 2 {
                chars.pop(); // Remove '্'
                chars.pop(); // Remove base consonant
                let prefix: String = chars.into_iter().collect();
                let new_buffer = if !prefix.is_empty() && candidate.starts_with(&prefix) {
                    nfc_normalize(&candidate)
                } else {
                    nfc_normalize(&format!("{}{}", prefix, candidate))
                };
                state.composing_buffer = new_buffer.clone();

                let mut candidates = Vec::new();
                let db = get_core_database();
                let prefix_matches = db.trie.find_prefix_entries(&state.composing_buffer, 5);
                if !prefix_matches.is_empty() {
                    candidates.push(state.composing_buffer.clone());
                    for (word, _) in prefix_matches {
                        if !candidates.iter().any(|c| c == word) {
                            candidates.push(word.to_string());
                        }
                    }
                }

                return Ok(TypingResult {
                    preedit: state.composing_buffer.clone(),
                    commit_text: None,
                    candidates,
                    cursor_position: state.composing_buffer.chars().count() as u32,
                });
            }
        }

        let typed_buffer = std::mem::take(&mut state.composing_buffer);
        let lps_cache_snap = state.lps_cache.take();
        state.composing_buffer = String::with_capacity(64);
        state.pending_touch_samples.clear();
        state.last_consonant_tap = None;
        let normalized = nfc_normalize(&candidate);
        let commit = format!("{} ", normalized);

        let prev_word = state
            .surrounding_context
            .split_whitespace()
            .last()
            .map(|s| s.to_string());

        if !state.is_private_field
            && state.auto_learn_enabled
            && !state.is_classic_mode()
            && state.layout != LekhaniLayoutType::English
        {
            let (chosen_feat, rejected_feat) = if state.layout == LekhaniLayoutType::LpsPhonetic {
                lps_cache_snap
                    .as_ref()
                    .and_then(|cache| {
                        let idx = cache
                            .last_candidates
                            .iter()
                            .position(|c| c == &normalized)?;
                        if idx > 0 {
                            Some((
                                cache.last_features.get(idx).copied(),
                                cache.last_features.first().copied(),
                            ))
                        } else {
                            None
                        }
                    })
                    .unwrap_or((None, None))
            } else {
                let sugg_mutex = get_phonetic_suggestion();
                let sugg = match sugg_mutex.lock() {
                    Ok(g) => g,
                    Err(p) => p.into_inner(),
                };
                let last_cands = sugg.get_last_computed_candidates();
                let last_feats = sugg.get_last_computed_features();
                let chosen_idx = last_cands.iter().position(|c| c == &normalized);
                if let Some(idx) = chosen_idx {
                    if idx > 0 {
                        (last_feats.get(idx).copied(), last_feats.first().copied())
                    } else {
                        (None, None)
                    }
                } else {
                    (None, None)
                }
            };

            let db = get_core_database();
            if let Ok(mut learner) = db.learner.write() {
                if let (Some(c), Some(r)) = (chosen_feat, rejected_feat) {
                    learner.rank_weights.update_online(&c, &r, 20.0);
                    learner.dirty = true;
                }
                // Record candidate selection overrides for inputs > 2 characters
                // and non-ASCII candidates to prevent Latin/English selections from poisoning Bengali phonetic memory.
                // Uses 1-shot direct learning for explicit candidate strip taps (matching desktop parity).
                if typed_buffer.chars().count() > 2
                    && !normalized.is_ascii()
                    && !typed_buffer.eq_ignore_ascii_case(&normalized)
                    && !is_honorific_shift_internal(&typed_buffer, &normalized)
                {
                    learner.record_candidate_selection_direct(&typed_buffer, &normalized);
                    learner.record_input_error_direct(&typed_buffer, &normalized);
                    if let Some(ref p) = prev_word {
                        crate::avro_helpers::record_bigram_memory(p, &typed_buffer, &normalized);
                    }
                }
                if !normalized.is_ascii() {
                    learner.observe_and_learn(&normalized, &db.trie);
                    if let Some(ref p) = prev_word {
                        learner.observe_committed_pair(p, &normalized);
                    }
                }
                let now_secs = std::time::SystemTime::now()
                    .duration_since(std::time::UNIX_EPOCH)
                    .map(|d| d.as_secs())
                    .unwrap_or(0);
                if now_secs > 0 {
                    learner.decay_if_needed(now_secs);
                }
            }
            state.last_commit_action = Some(CommitAction::new(prev_word, normalized.clone()));
        } else {
            state.last_commit_action = None;
        }

        state.append_to_context(&normalized);

        let next_words = if state.is_private_field {
            Vec::new()
        } else if state.layout == LekhaniLayoutType::English {
            let words: Vec<&str> = state.surrounding_context.split_whitespace().collect();
            crate::english::get_english_next_words(&words, 5)
        } else {
            get_bengali_next_words(&state.surrounding_context, Some(&state.right_context))
        };

        Ok(TypingResult {
            preedit: String::new(),
            commit_text: Some(commit),
            candidates: next_words,
            cursor_position: 0,
        })
    }

    /// Asynchronous next-word prediction helper for background coroutine dispatch.
    /// Reads surrounding context without blocking UI typing loop.
    pub fn predict_next_words(&self, max_results: u32) -> Vec<String> {
        // Explicit lock-free pre-warm when called with 0 (used on cold boot off the UI thread).
        if max_results == 0 {
            struct WarmGuard;
            impl Drop for WarmGuard {
                fn drop(&mut self) {
                    set_phonetic_warming(false);
                }
            }
            set_phonetic_warming(true);
            let _guard = WarmGuard;
            let _ = get_context_scorer();
            let _ = get_next_word_predictor();
            let _ = get_phonetic_suggestion();
            let _ = get_neural_predictor();
            return Vec::new();
        }
        let limit = (max_results as usize).clamp(1, 10);
        let (layout, ctx, right_ctx, trigram_hits) = {
            let state = match self.state.lock() {
                Ok(s) => s,
                Err(_) => return Vec::new(),
            };
            if state.is_private_field || state.surrounding_context.is_empty() {
                return Vec::new();
            }
            (
                state.layout,
                state.surrounding_context.clone(),
                state.right_context.clone(),
                if state.layout != LekhaniLayoutType::English && !state.is_classic_mode() {
                    state.lookup_user_trigrams(limit.min(3))
                } else {
                    Vec::new()
                },
            )
        }; // Lock released BEFORE running N-gram / GRU neural inference

        if layout == LekhaniLayoutType::English {
            let words: Vec<&str> = ctx.split_whitespace().collect();
            crate::english::get_english_next_words(&words, limit)
        } else {
            let mut merged = trigram_hits;
            for w in get_bengali_next_words(&ctx, Some(&right_ctx)) {
                if !merged.contains(&w) {
                    merged.push(w);
                    if merged.len() >= limit {
                        break;
                    }
                }
            }
            merged.truncate(limit);
            merged
        }
    }

    // ── Lifecycle helpers ─────────────────────────────────────────────────────

    /// Sets an explicit file path for auto-saving learner data on finish/destroy.
    pub fn set_learner_autosave_path(&self, path: String) {
        set_learner_autosave_path(path);
    }

    /// Reset and clear all internal composing state.
    /// Called on `onFinishInput()` and layout switches.
    pub fn reset(&self) {
        if let Ok(mut state) = self.state.lock() {
            state.composing_buffer.clear();
            state.pending_touch_samples.clear();
            state.had_backspace_in_word = false;
            let profile = format!("{:?}_{}", state.layout, state.spatial_aspect_bucket);
            state.spatial_model.set_profile(profile);
            state.surrounding_context.clear();
            state.surrounding_context_len = 0;
            state.context_word_spans.clear();
            state.right_context.clear();
            state.last_commit_action = None;
            state.last_consonant_tap = None;
            state.lps_cache = None;
            state.pinned_lps_positions.clear();
            state.lps_buffer_from_chip = false;
            state.pending_retype_correction = None;
        }
    }

    /// Explicitly penalize a reverted commit or mistaken auto-correction
    pub fn penalize_commit(&self, reverted_word: String) -> Result<(), LekhaniError> {
        let mut state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;

        if !state.is_private_field {
            let prev = state
                .last_commit_action
                .take()
                .and_then(|a| a.previous_word);
            let db = get_core_database();
            if let Ok(mut learner) = db.learner.write() {
                learner.penalize_mistake(prev.as_deref(), &reverted_word);
            };
        }
        Ok(())
    }

    /// Returns whether the keyboard is currently composing a word.
    pub fn is_composing(&self) -> bool {
        self.state
            .lock()
            .map(|s| !s.composing_buffer.is_empty())
            .unwrap_or(false)
    }

    /// Explicitly loads an English dictionary from an external file path.
    pub fn load_english_dictionary(&self, path: String) -> bool {
        crate::english::load_english_dictionary_from_path(&path)
    }

    /// Evaluates the active clause for Project "পশ্চাৎ-শোধন" (Retro-Correction).
    pub fn get_retro_correction(&self) -> Option<RetroCorrection> {
        let state = match self.state.lock() {
            Ok(guard) => guard,
            Err(poisoned) => poisoned.into_inner(),
        };
        if state.is_private_field || state.pure_avro_mode || state.retro_dampener.is_suppressed() {
            return None;
        }
        evaluate_retro_correction(&state.surrounding_context)
    }

    /// Record whether the user explicitly or passively dismissed a retro-correction chip.
    pub fn record_retro_correction_dismissed(&self, explicit: bool) {
        if let Ok(mut state) = self.state.lock() {
            state.retro_dampener.record_dismiss(explicit);
        }
    }

    /// Atomically applies a retro-correction to the active editor.
    pub fn apply_retro_correction(
        &self,
        correction: RetroCorrection,
    ) -> Result<TypingResult, LekhaniError> {
        let mut state = match self.state.lock() {
            Ok(guard) => guard,
            Err(poisoned) => poisoned.into_inner(),
        };

        state.retro_dampener.record_accept();

        if state.surrounding_context_len >= correction.chars_to_backspace as usize {
            let trim_chars = state.surrounding_context_len - correction.chars_to_backspace as usize;
            let byte_idx = state
                .surrounding_context
                .char_indices()
                .nth(trim_chars)
                .map(|(i, _)| i)
                .unwrap_or(0);
            state.surrounding_context.truncate(byte_idx);
            state.surrounding_context_len = trim_chars;
        }

        state.append_to_context(&correction.text_to_commit);

        Ok(TypingResult {
            preedit: String::new(),
            commit_text: Some(correction.text_to_commit),
            candidates: Vec::new(),
            cursor_position: 0,
        })
    }

    /// Returns rich semantic candidate items for the active composing buffer or context.
    pub fn get_candidate_items(&self) -> Result<Vec<CandidateItem>, LekhaniError> {
        let state = self
            .state
            .lock()
            .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
        let input = state.composing_buffer.clone();
        let db = get_core_database();
        if input.is_empty() {
            let next_words = if state.layout == LekhaniLayoutType::English {
                let words: Vec<&str> = state
                    .surrounding_context
                    .split_whitespace()
                    .filter(|w| w.is_ascii())
                    .collect();
                crate::english::get_english_next_words(&words, 5)
            } else {
                get_bengali_next_words(&state.surrounding_context, Some(&state.right_context))
            };
            return Ok(next_words
                .into_iter()
                .enumerate()
                .map(|(i, w)| CandidateItem {
                    text: w,
                    kind: CandidateKind::ContextualAi,
                    score: 1.0 - (i as f64 * 0.1),
                    is_primary: i == 0,
                })
                .collect());
        }

        let candidates =
            crate::layout::get_layout_strategy(state.layout).regenerate_candidates(&state, &input);

        let total = candidates.len();
        let items = candidates
            .into_iter()
            .enumerate()
            .map(|(i, cand)| {
                let kind = classify_candidate(&input, &cand, i, &db);
                let score = if total <= 1 {
                    1.0
                } else {
                    1.0 - (i as f64 / total as f64) * 0.5
                };
                CandidateItem {
                    text: cand,
                    kind,
                    score,
                    is_primary: i == 0,
                }
            })
            .collect();
        Ok(items)
    }

    /// Classifies an arbitrary list of candidate strings against an input token.
    pub fn classify_candidates(
        &self,
        input: String,
        candidates: Vec<String>,
    ) -> Vec<CandidateItem> {
        let db = get_core_database();
        let total = candidates.len();
        candidates
            .into_iter()
            .enumerate()
            .map(|(i, cand)| {
                let kind = classify_candidate(&input, &cand, i, &db);
                let score = if total <= 1 {
                    1.0
                } else {
                    1.0 - (i as f64 / total as f64) * 0.5
                };
                CandidateItem {
                    text: cand,
                    kind,
                    score,
                    is_primary: i == 0,
                }
            })
            .collect()
    }
}

/// Project "পশ্চাৎ-শোধন" (Retro-Correction) Engine
///
/// Analyzes the active clause in the surrounding context to surface discrete, 1-tap
/// corrections for honorific clashes, intimate clashes, and contextual homophones.
pub fn evaluate_retro_correction(surrounding_context: &str) -> Option<RetroCorrection> {
    if surrounding_context.is_empty() {
        return None;
    }

    let clause = surrounding_context
        .rsplit(['।', '?', '!', '\n'])
        .next()
        .unwrap_or(surrounding_context)
        .trim();

    let tokens: Vec<&str> = clause.split_whitespace().collect();
    if tokens.is_empty() {
        return None;
    }

    let token_count = tokens.len();

    // 1. Honorific Concordance: Formal Subject (আপনি, আপনারা, তিনি, তাঁরা)
    let has_formal_subject = tokens.iter().any(|&t| {
        matches!(
            t,
            "আপনি"
                | "আপনারা"
                | "আপনার"
                | "আপনাকে"
                | "তিনি"
                | "তাঁরা"
                | "তাঁর"
                | "তাঁকে"
                | "উনি"
        )
    });

    if has_formal_subject {
        for (idx, &token) in tokens.iter().enumerate().rev().take(2) {
            let replacement = match token {
                "আছো" => Some("আছেন"),
                "করছো" => Some("করছেন"),
                "যাচ্ছো" => Some("যাচ্ছেন"),
                "বলছো" => Some("বলছেন"),
                "খাচ্ছো" => Some("খাচ্ছেন"),
                "দেখছো" => Some("দেখছেন"),
                "শুনছো" => Some("শুনছেন"),
                "আসছো" => Some("আসছেন"),
                _ => None,
            };

            if let Some(repl) = replacement {
                let offset_from_end = token_count - 1 - idx;
                let chars_to_backspace = if offset_from_end == 0 {
                    token.chars().count() as u32
                } else {
                    let trailing_tokens = &tokens[idx..];
                    trailing_tokens.join(" ").chars().count() as u32
                };

                let text_to_commit = if offset_from_end == 0 {
                    repl.to_string()
                } else {
                    let mut text = repl.to_string();
                    for t in &tokens[idx + 1..] {
                        text.push(' ');
                        text.push_str(t);
                    }
                    text
                };

                return Some(RetroCorrection {
                    original_word: token.to_string(),
                    replacement_word: repl.to_string(),
                    reason: "শ্রদ্ধাবাচক সর্বনামের সাথে ক্রিয়ার সঙ্গতি".to_string(),
                    chip_label: repl.to_string(),
                    chars_to_backspace,
                    text_to_commit,
                });
            }
        }
    }

    // 2. Intimate Concordance: Intimate Subject (তুই, তোরা, তোর)
    let has_intimate_subject = tokens
        .iter()
        .any(|&t| matches!(t, "তুই" | "তোরা" | "তোর" | "তোকে"));
    if has_intimate_subject {
        for (idx, &token) in tokens.iter().enumerate().rev().take(2) {
            let replacement = match token {
                "আছো" | "আছেন" => Some("আছিস"),
                "করছো" | "করছেন" => Some("করছিস"),
                "যাচ্ছো" | "যাচ্ছেন" => Some("যাচ্ছিস"),
                "বলছো" | "বলছেন" => Some("বলছিস"),
                "খাচ্ছো" | "খাচ্ছেন" => Some("খাচ্ছিস"),
                _ => None,
            };

            if let Some(repl) = replacement {
                let offset_from_end = token_count - 1 - idx;
                let chars_to_backspace = if offset_from_end == 0 {
                    token.chars().count() as u32
                } else {
                    let trailing_tokens = &tokens[idx..];
                    trailing_tokens.join(" ").chars().count() as u32
                };

                let text_to_commit = if offset_from_end == 0 {
                    repl.to_string()
                } else {
                    let mut text = repl.to_string();
                    for t in &tokens[idx + 1..] {
                        text.push(' ');
                        text.push_str(t);
                    }
                    text
                };

                return Some(RetroCorrection {
                    original_word: token.to_string(),
                    replacement_word: repl.to_string(),
                    reason: "ঘনিষ্ঠ সর্বনামের সাথে ক্রিয়ার সঙ্গতি".to_string(),
                    chip_label: repl.to_string(),
                    chars_to_backspace,
                    text_to_commit,
                });
            }
        }
    }

    // 3. Contextual Homophone Retro-Correction
    if token_count >= 2 {
        for idx in 0..token_count - 1 {
            let t1 = tokens[idx];
            let t2 = tokens[idx + 1];

            // Case A: [বই, পরা] or [পরা, বই]
            if (matches!(t1, "বই" | "পত্রিকা" | "ক্লাস" | "পরীক্ষা" | "লেখা") && t2 == "পরা")
                || (t1 == "পরা" && matches!(t2, "বই" | "পত্রিকা" | "ক্লাস" | "পরীক্ষা" | "লেখা"))
            {
                let target_idx = if t2 == "পরা" { idx + 1 } else { idx };
                let offset_from_end = token_count - 1 - target_idx;
                let chars_to_backspace = if offset_from_end == 0 {
                    t2.chars().count() as u32
                } else {
                    let trailing_tokens = &tokens[target_idx..];
                    trailing_tokens.join(" ").chars().count() as u32
                };

                let text_to_commit = if offset_from_end == 0 {
                    "পড়া".to_string()
                } else {
                    let mut text = "পড়া".to_string();
                    for t in &tokens[target_idx + 1..] {
                        text.push(' ');
                        text.push_str(t);
                    }
                    text
                };

                return Some(RetroCorrection {
                    original_word: "পরা".to_string(),
                    replacement_word: "পড়া".to_string(),
                    reason: "বই পড়ার সাথে সঙ্গতিপূর্ণ বানান".to_string(),
                    chip_label: "পড়া".to_string(),
                    chars_to_backspace,
                    text_to_commit,
                });
            }

            // Case B: [শার্ট, পড়া] or [পড়া, শার্ট]
            if (matches!(t1, "শার্ট" | "প্যান্ট" | "জামা" | "কাপড়" | "জুতো" | "ঘড়ি") && t2 == "পড়া")
                || (t1 == "পড়া"
                    && matches!(
                        t2,
                        "শার্ট"
                            | "প্যান্ট"
                            | "জামা"
                            | "কাপড়"
                            | "জুতো"
                            | "ঘড়ি"
                    ))
            {
                let target_idx = if t2 == "পড়া" { idx + 1 } else { idx };
                let offset_from_end = token_count - 1 - target_idx;
                let chars_to_backspace = if offset_from_end == 0 {
                    t2.chars().count() as u32
                } else {
                    let trailing_tokens = &tokens[target_idx..];
                    trailing_tokens.join(" ").chars().count() as u32
                };

                let text_to_commit = if offset_from_end == 0 {
                    "পরা".to_string()
                } else {
                    let mut text = "পরা".to_string();
                    for t in &tokens[target_idx + 1..] {
                        text.push(' ');
                        text.push_str(t);
                    }
                    text
                };

                return Some(RetroCorrection {
                    original_word: "পড়া".to_string(),
                    replacement_word: "পরা".to_string(),
                    reason: "পোশাক পরার সাথে সঙ্গতিপূর্ণ বানান".to_string(),
                    chip_label: "পরা".to_string(),
                    chars_to_backspace,
                    text_to_commit,
                });
            }
        }
    }

    None
}

// ──────────────────────────────────────────────────────────────────────────────
// Tests
// ──────────────────────────────────────────────────────────────────────────────

#[cfg(test)]
#[path = "session_tests.rs"]
mod tests;

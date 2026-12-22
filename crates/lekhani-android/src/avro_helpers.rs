use crate::avro::{
    get_avro_parser, has_explicit_avro_intent, is_bilingual_clitic_enabled, is_common_tech_acronym,
    is_contextual_homophone_winner,
};
use crate::avro_stages::{resolve_bilingual_hyphen_clitic, resolve_unhyphenated_bilingual_clitic};

/// Prioritizes candidate matching static common words or data-driven phonetic overrides.
/// Places the preferred candidate at position 0 without reallocating when possible.
pub fn prioritize_common_or_override_candidate(input: &str, candidates: &mut Vec<String>) {
    prioritize_common_or_override_candidate_with_context(input, candidates, false);
}

pub fn prioritize_common_or_override_candidate_with_context(
    input: &str,
    candidates: &mut Vec<String>,
    has_context: bool,
) {
    if candidates.len() <= 1 {
        return;
    }
    // If candidates already has a concordant verb ranked by Anvaya, preserve it at position 0
    // (unless it introduced a continuous tense 'ছ' that the user did not type).
    if let Some(first_cand) = candidates.first() {
        let first_nfc = crate::probaho::nfc_normalize(first_cand);
        let lower = input.to_lowercase();
        let introduced_untyped_continuous =
            (first_nfc.ends_with("রছো") || first_nfc.ends_with("রছেন")) && !lower.contains("ch");
        let is_concordant = !introduced_untyped_continuous
            && [
                lekhani_ai::HonorificRegister::FormalHonorific,
                lekhani_ai::HonorificRegister::Intimate,
                lekhani_ai::HonorificRegister::Familiar,
            ]
            .iter()
            .any(|&r| {
                lekhani_ai::AnvayaAgreementEngine::synthesize_concordant_verb(input, r)
                    .or_else(|| {
                        lekhani_ai::AnvayaAgreementEngine::synthesize_concordant_verb(&lower, r)
                    })
                    .map(|v| crate::probaho::nfc_normalize(v) == first_nfc)
                    .unwrap_or(false)
            });
        if is_concordant {
            return;
        }
    }
    if is_contextual_homophone_winner(input, &[], candidates.first()) {
        return;
    }

    // 0. Check all-caps acronyms & English code-switching passthrough (Slot 0 Latin)
    let lower = input.to_lowercase();
    let is_all_caps = input.len() >= 2
        && input.chars().any(|c| c.is_ascii_alphabetic())
        && input
            .chars()
            .all(|c| c.is_ascii_uppercase() || !c.is_alphabetic());
    let db = crate::session::get_core_database();
    let def_conv = get_avro_parser().convert(input);
    let def_lower_conv = get_avro_parser().convert(&lower);
    let _is_bengali_dict_word = (!def_conv.is_empty() && db.is_exact_dictionary_word(&def_conv))
        || (!def_lower_conv.is_empty() && db.is_exact_dictionary_word(&def_lower_conv));

    let is_verified_tech_acronym = is_common_tech_acronym(input);
    if is_verified_tech_acronym {
        if let Some(pos) = candidates
            .iter()
            .position(|c| c.eq_ignore_ascii_case(input))
        {
            let cand = candidates.remove(pos);
            candidates.insert(0, cand);
            return;
        }
    } else if let Some(pos) = candidates
        .iter()
        .position(|c| c.eq_ignore_ascii_case(input))
    {
        // Enforce Sacred Slot 0: In Avro Bengali layout, English candidate sits at Slot 1 (Rank 2),
        // NEVER stealing Slot 0 from valid Bengali transliterations.
        if pos == 0 && candidates.len() > 1 {
            let cand = candidates.remove(0);
            candidates.insert(1, cand);
        }
    }

    if has_explicit_avro_intent(input) {
        // User explicitly specified exact Avro grammar (e.g. paR, kOno, c^ad, du:kho, hot`at).
        // Deterministic Avro preedit at Slot 0 must remain locked and immune to generic fuzzy overrides.
        return;
    }

    if is_bilingual_clitic_enabled()
        && (resolve_bilingual_hyphen_clitic(input).is_some()
            || resolve_unhyphenated_bilingual_clitic(input).is_some())
    {
        return;
    }

    // 1. Check dynamic/bundled supervised phonetic overrides (phonetic_overrides.bin / json)
    let is_title_case = input.len() >= 2
        && input.chars().next().is_some_and(|c| c.is_uppercase())
        && input
            .chars()
            .skip(1)
            .all(|c| c.is_lowercase() || !c.is_alphabetic());
    let collapsed_opt = collapse_elongation(&lower);
    let override_opt = db
        .lookup_override_inflected(input)
        .or_else(|| {
            if is_title_case {
                db.lookup_override_inflected(&lower)
            } else {
                None
            }
        })
        .or_else(|| {
            collapsed_opt
                .as_deref()
                .and_then(|c| db.lookup_override_inflected(c))
        });
    let mut inserted_idx = 0;
    if let Some(overrides) = override_opt {
        // Multi-homophone list (e.g. "pora" -> ["পরা", "পড়া"], "ki" -> ["কি", "কী"]):
        // If the top candidate is ALREADY in the overrides list with equal/higher score, keep it at position 0!
        // Never keep a lower-scoring override or titlecase retroflex at position 0.
        let top_override_score = overrides.first().map(|(_, s)| *s).unwrap_or(0.0);
        let has_top_in_overrides = if !is_title_case && overrides.len() > 1 {
            if let Some(first_cand) = candidates.first() {
                let first_nfc = crate::probaho::nfc_normalize(first_cand);
                if has_context {
                    overrides
                        .iter()
                        .any(|(w, _)| crate::probaho::nfc_normalize(w) == first_nfc)
                } else {
                    overrides.iter().any(|(w, s)| {
                        crate::probaho::nfc_normalize(w) == first_nfc && *s >= top_override_score
                    })
                }
            } else {
                false
            }
        } else {
            false
        };

        if has_top_in_overrides {
            inserted_idx = 1;
        }
        for (override_word, score) in overrides {
            let target_nfc = crate::probaho::nfc_normalize(&override_word);
            if has_top_in_overrides
                && candidates
                    .first()
                    .map(|s| crate::probaho::nfc_normalize(s) == target_nfc)
                    .unwrap_or(false)
            {
                continue;
            }
            if let Some(pos) = candidates
                .iter()
                .position(|c| crate::probaho::nfc_normalize(c) == target_nfc)
            {
                let cand = candidates.remove(pos);
                candidates.insert(inserted_idx.min(candidates.len()), cand);
                inserted_idx += 1;
            } else if score >= 0.70 {
                candidates.insert(inserted_idx.min(candidates.len()), target_nfc.clone());
                inserted_idx += 1;
            } else if !candidates
                .iter()
                .any(|c| crate::probaho::nfc_normalize(c) == target_nfc)
            {
                if candidates.len() >= 12 {
                    candidates.pop();
                }
                candidates.push(target_nfc);
            }
        }
        return;
    }

    // 2. Sentence-initial titlecase & All-caps normalization when no explicit override exists (e.g. Din -> দিন vs ডিন, DESH -> দেশ vs ডেশ)
    if is_title_case || (is_all_caps && !is_common_tech_acronym(input)) {
        let def_lower_norm = crate::probaho::nfc_normalize(&def_lower_conv);
        let def_norm = crate::probaho::nfc_normalize(&def_conv);
        if !def_lower_norm.is_empty() && def_lower_norm != def_norm {
            let lower_in_dict = db.is_exact_dictionary_word(&def_lower_norm);
            let _def_in_dict = db.is_exact_dictionary_word(&def_norm);
            let freq_lower = db.get_frequency(&def_lower_norm);
            let freq_def = db.get_frequency(&def_norm);
            if lower_in_dict || freq_lower >= freq_def {
                if let Some(pos) = candidates
                    .iter()
                    .position(|c| crate::probaho::nfc_normalize(c) == def_lower_norm)
                {
                    let cand = candidates.remove(pos);
                    candidates.insert(0, cand);
                } else {
                    candidates.insert(0, def_lower_norm);
                }
                if !candidates
                    .iter()
                    .any(|c| crate::probaho::nfc_normalize(c) == def_norm)
                {
                    let insert_idx = 1.min(candidates.len());
                    candidates.insert(insert_idx, def_norm);
                }
                return;
            }
        }
    }

    // 3. Check phonetic variant equivalences (geminates, S-class, Sanskrit initial vowels, compound Reph)
    // 3. Check phonetic variant equivalences (geminates, S-class, retroflex stops, elided vowels)
    let equivs = get_phonetic_equivalence_candidates(input);
    let mut inserted_idx = 0;
    for eq_word in equivs {
        let eq_freq = db.get_frequency(&eq_word);
        let top_freq = candidates.first().map(|w| db.get_frequency(w)).unwrap_or(0);

        let top_is_valid = candidates
            .first()
            .map(|w| {
                db.is_exact_dictionary_word(w)
                    || db.trie.contains_exact(w)
                    || lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(&lower)
                        .is_some()
            })
            .unwrap_or(false);

        let has_double_cons = lower.contains("cc")
            || lower.contains("kk")
            || lower.contains("tt")
            || lower.contains("dd")
            || lower.contains("bb")
            || lower.contains("pp")
            || lower.contains("mm")
            || lower.contains("nn")
            || lower.contains("ll")
            || lower.contains("ss")
            || lower.contains("jj")
            || lower.contains("gg");
        let is_geminate_input = has_double_cons && eq_word.contains('্');
        let top_is_geminate_conjunct =
            has_double_cons && candidates.first().is_some_and(|w| w.contains('্'));

        let should_promote_to_slot0 = inserted_idx == 0
            && (is_geminate_input
                || (!top_is_geminate_conjunct
                    && ((!top_is_valid
                        && (eq_freq >= 50 || db.is_exact_dictionary_word(&eq_word)))
                        || (eq_freq >= 500 && eq_freq >= top_freq.saturating_mul(10)))));

        let target_idx = if should_promote_to_slot0 {
            0
        } else {
            inserted_idx.max(1).min(candidates.len())
        };

        if let Some(pos) = candidates.iter().position(|c| c == &eq_word) {
            if pos == 0 {
                // Already the top candidate; keep at Slot 0 and advance inserted_idx!
                inserted_idx = inserted_idx.max(1);
                continue;
            }
            let cand = candidates.remove(pos);
            candidates.insert(target_idx, cand);
            if target_idx == 0 {
                inserted_idx = 1;
            } else {
                inserted_idx += 1;
            }
        } else {
            candidates.insert(target_idx, eq_word);
            if target_idx == 0 {
                inserted_idx = 1;
            } else {
                inserted_idx += 1;
            }
        }
        if candidates.len() > 12 {
            candidates.pop();
        }
    }

    // 4. Clitic-ও De-greediness:
    // If the top candidate ends with 'ও' (e.g. 'সম্পর্কও', 'কতও'), check if removing 'ও' gives an exact dictionary word.
    // If the input represents the natural inherent vowel rather than an explicit clitic, prioritize the base word!
    if let Some(top) = candidates.first() {
        if top.ends_with('ও') && top.chars().count() >= 3 && !input.contains("-o") {
            let base = &top[..top.len() - 'ও'.len_utf8()];
            let db = crate::session::get_core_database();
            if db.trie.contains_exact(base) || db.is_exact_dictionary_word(base) {
                let base_str = base.to_string();
                if let Some(pos) = candidates.iter().position(|c| c == &base_str) {
                    candidates.remove(pos);
                }
                candidates.insert(0, base_str);
            }
        }
    }
}

pub fn get_phonetic_equivalence_candidates(input: &str) -> Vec<String> {
    let db = crate::session::get_core_database();
    db.suggest_phonetic_equivalences(input, |k| get_avro_parser().convert(k), 16)
}

/// Determines if two Bengali words share a compatible phonetic root consonant or vowel,
/// distinguishing authentic homophones (e.g. করি vs কড়ি, সকাল vs শকাল) from
/// fat-finger QWERTY key substitutions (e.g. বান [typed 'b'] vs গান [typo 'g']).
pub fn are_phonetically_compatible(w1: &str, w2: &str) -> bool {
    let c1 = match w1.chars().next() {
        Some(c) => c,
        None => return true,
    };
    let c2 = match w2.chars().next() {
        Some(c) => c,
        None => return true,
    };
    if c1 == c2 {
        return true;
    }
    let is_sibilant = |c| c == 'স' || c == 'শ' || c == 'ষ';
    if is_sibilant(c1) && is_sibilant(c2) {
        return true;
    }
    let is_rhotic = |c| c == 'র' || c == 'ড়' || c == 'ঢ়';
    if is_rhotic(c1) && is_rhotic(c2) {
        return true;
    }
    let is_nasal = |c| c == 'ন' || c == 'ণ' || c == 'ঙ' || c == 'ঞ' || c == 'ং';
    if is_nasal(c1) && is_nasal(c2) {
        return true;
    }
    let is_ja_ya = |c| c == 'জ' || c == 'য' || c == 'য়';
    if is_ja_ya(c1) && is_ja_ya(c2) {
        return true;
    }
    let is_dental_retroflex_t = |c| c == 'ত' || c == 'ট' || c == 'ৎ' || c == 'থ' || c == 'ঠ';
    if is_dental_retroflex_t(c1) && is_dental_retroflex_t(c2) {
        return true;
    }
    let is_dental_retroflex_d = |c| c == 'দ' || c == 'ড' || c == 'ধ' || c == 'ঢ';
    if is_dental_retroflex_d(c1) && is_dental_retroflex_d(c2) {
        return true;
    }
    let is_palatal = |c| c == 'চ' || c == 'ছ';
    if is_palatal(c1) && is_palatal(c2) {
        return true;
    }
    let is_velar = |c| c == 'ক' || c == 'খ' || c == 'গ' || c == 'ঘ';
    if is_velar(c1) && is_velar(c2) {
        return true;
    }
    let is_labial = |c| c == 'প' || c == 'ফ' || c == 'ব' || c == 'ভ';
    if is_labial(c1) && is_labial(c2) {
        return true;
    }
    let is_vowel = |c| "অআইঈউঊঋএঐওঔািীুূৃেৈোৌ".contains(c);
    is_vowel(c1) && is_vowel(c2)
}

/// Looks up offline supervised phonetic override candidates for a key (including inflected suffix peeling).
pub fn get_override_words(key: &str) -> Option<Vec<String>> {
    let db = crate::session::get_core_database();
    db.lookup_override_inflected(key)
        .map(|ov| ov.into_iter().map(|(w, _)| w).collect())
}

pub fn has_override_word(key: &str) -> bool {
    let db = crate::session::get_core_database();
    db.lookup_override(key).is_some()
}

/// Collapses repeated characters (3+ identical consecutive characters) in chat typing.
/// E.g. "haaa" -> "ha", "naaa" -> "na", "oneeeek" -> "onek", "plzzz" -> "plz".
pub fn collapse_elongation(input: &str) -> Option<String> {
    let chars: Vec<char> = input.chars().collect();
    if chars.len() < 3 {
        return None;
    }

    let mut has_elongation = false;
    let mut collapsed = String::with_capacity(chars.len());
    let mut i = 0;
    while i < chars.len() {
        let ch = chars[i];
        let mut count = 1;
        while i + count < chars.len() && chars[i + count].eq_ignore_ascii_case(&ch) {
            count += 1;
        }

        if count >= 3 {
            has_elongation = true;
            collapsed.push(ch);
        } else {
            for j in 0..count {
                collapsed.push(chars[i + j]);
            }
        }
        i += count;
    }

    if has_elongation {
        Some(collapsed)
    } else {
        None
    }
}

/// Bidirectional contextual homophone disambiguation accepting an optional following word (`right_word`).
/// Returns `true` when a contextual rule promoted a candidate (shared across Avro and LPS).
pub(crate) fn apply_shared_contextual_homophone_winner_with_right(
    raw: &str,
    context_words: &[&str],
    right_word: Option<&str>,
    has_explicit_intent: bool,
    candidates: &mut Vec<String>,
) -> bool {
    if context_words.is_empty() && right_word.is_none() && raw.is_empty() {
        return false;
    }
    let mut ctx_probe = Vec::with_capacity(1);
    lekhani_core::phonetic::contextual_rules::apply_contextual_homophone_rules_with_right(
        raw,
        context_words,
        right_word,
        "",
        "",
        false,
        has_explicit_intent,
        &mut ctx_probe,
    );
    if let Some(ctx_winner) = ctx_probe.first() {
        let norm_winner = crate::probaho::nfc_normalize(ctx_winner);
        if let Some(pos) = candidates.iter().position(|c| c == &norm_winner) {
            if pos != 0 {
                let cand = candidates.remove(pos);
                candidates.insert(0, cand);
            }
        } else {
            candidates.insert(0, norm_winner);
        }
        true
    } else {
        false
    }
}

/// Coarse local tone derived strictly on-device from the active app's package name.
/// Zero telemetry: never logged, persisted, or transmitted.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[repr(u8)]
pub(crate) enum InputTone {
    Default = 0,
    Casual = 1,
    Formal = 2,
}

static CURRENT_INPUT_TONE: std::sync::atomic::AtomicU8 =
    std::sync::atomic::AtomicU8::new(InputTone::Default as u8);

#[allow(dead_code)]
pub(crate) fn set_input_tone(tone: InputTone) {
    CURRENT_INPUT_TONE.store(tone as u8, std::sync::atomic::Ordering::Relaxed);
}

pub(crate) fn get_input_tone() -> InputTone {
    match CURRENT_INPUT_TONE.load(std::sync::atomic::Ordering::Relaxed) {
        1 => InputTone::Casual,
        2 => InputTone::Formal,
        _ => InputTone::Default,
    }
}

fn bigram_memory_store() -> &'static std::sync::RwLock<hashbrown::HashMap<String, String>> {
    static STORE: std::sync::OnceLock<std::sync::RwLock<hashbrown::HashMap<String, String>>> =
        std::sync::OnceLock::new();
    STORE.get_or_init(|| std::sync::RwLock::new(hashbrown::HashMap::new()))
}

fn bigram_dirty_flag() -> &'static std::sync::atomic::AtomicBool {
    static DIRTY: std::sync::atomic::AtomicBool = std::sync::atomic::AtomicBool::new(false);
    &DIRTY
}

pub(crate) fn is_bigram_memory_dirty() -> bool {
    bigram_dirty_flag().load(std::sync::atomic::Ordering::Relaxed)
}

/// Persists bounded bigram personal memory to a sibling JSON file beside `user_learned.json`.
pub(crate) fn save_bigram_memory_beside(learner_path: &str) {
    let parent = std::path::Path::new(learner_path)
        .parent()
        .unwrap_or_else(|| std::path::Path::new("."));
    let target = parent.join("user_bigram_memory.json");
    let entries: Vec<(String, String)> = match bigram_memory_store().read() {
        Ok(map) => map.iter().map(|(k, v)| (k.clone(), v.clone())).collect(),
        Err(_) => return,
    };
    if let Ok(json) = serde_json::to_string(&entries) {
        let tmp = parent.join("user_bigram_memory.json.tmp");
        if std::fs::write(&tmp, json).is_ok() && std::fs::rename(&tmp, &target).is_ok() {
            bigram_dirty_flag().store(false, std::sync::atomic::Ordering::Relaxed);
        }
    }
}

/// Loads bounded bigram personal memory from the sibling JSON file beside `user_learned.json`.
pub(crate) fn load_bigram_memory_beside(learner_path: &str) {
    let parent = std::path::Path::new(learner_path)
        .parent()
        .unwrap_or_else(|| std::path::Path::new("."));
    let target = parent.join("user_bigram_memory.json");
    let Ok(raw) = std::fs::read_to_string(&target) else {
        return;
    };
    let Ok(entries) = serde_json::from_str::<Vec<(String, String)>>(&raw) else {
        return;
    };
    if let Ok(mut map) = bigram_memory_store().write() {
        map.clear();
        for (k, v) in entries.into_iter().take(512) {
            if !k.is_empty() && !v.is_empty() {
                map.insert(k, v);
            }
        }
        bigram_dirty_flag().store(false, std::sync::atomic::Ordering::Relaxed);
    }
}

fn make_bigram_key(prev_word: &str, input_lower: &str) -> String {
    let mut k = String::with_capacity(prev_word.len() + 1 + input_lower.len());
    k.push_str(prev_word);
    k.push('\u{0000}');
    k.push_str(input_lower);
    k
}

/// Zero-copy lowercase helper: avoids allocating a new `String` when an ASCII string
/// is already lowercase (the common case on ~95% of keystrokes).
pub(crate) fn ascii_lower_cow(s: &str) -> std::borrow::Cow<'_, str> {
    if s.is_ascii() && !s.bytes().any(|b| b.is_ascii_uppercase()) {
        std::borrow::Cow::Borrowed(s)
    } else if s.is_ascii() {
        std::borrow::Cow::Owned(s.to_ascii_lowercase())
    } else {
        std::borrow::Cow::Owned(s.to_lowercase())
    }
}

/// Bounded incremental prefix lookup combining a 64-entry ring cache with
/// `IncrementalPrefixCursor` so extending a word narrows in RAM and Backspace pops in O(1).
pub(crate) fn cached_prefix_entries(
    db: &lekhani_core::PhoneticDatabase,
    stem: &str,
    limit: usize,
) -> Vec<(String, u32)> {
    const MAX_CACHE: usize = 64;
    type CacheMap = std::collections::VecDeque<(String, usize, Vec<(String, u32)>)>;
    thread_local! {
        static PREFIX_CACHE: std::cell::RefCell<CacheMap> =
            std::cell::RefCell::new(std::collections::VecDeque::with_capacity(MAX_CACHE));
        static PREFIX_CURSOR: std::cell::RefCell<crate::phonetic_postprocess::IncrementalPrefixCursor> =
            std::cell::RefCell::new(crate::phonetic_postprocess::IncrementalPrefixCursor::default());
    }
    if let Some(hit) = PREFIX_CACHE.with(|cell| {
        let cache = cell.borrow();
        cache
            .iter()
            .find(|(k, l, _)| k == stem && *l == limit)
            .map(|(_, _, v)| v.clone())
    }) {
        return hit;
    }
    let fresh = PREFIX_CURSOR.with(|cell| cell.borrow_mut().lookup_or_query(db, stem, limit));
    PREFIX_CACHE.with(|cell| {
        let mut cache = cell.borrow_mut();
        if cache.len() >= MAX_CACHE {
            cache.pop_front();
        }
        cache.push_back((stem.to_string(), limit, fresh.clone()));
    });
    fresh
}

/// Records a context-scoped preference `(prev_word, input) -> choice` (bounded to 512 entries).
pub(crate) fn record_bigram_memory(prev_word: &str, raw_input: &str, choice: &str) {
    if prev_word.is_empty() || raw_input.is_empty() || choice.is_empty() {
        return;
    }
    let lower = raw_input.to_lowercase();
    let key = make_bigram_key(prev_word, &lower);
    if let Ok(mut map) = bigram_memory_store().write() {
        if map.len() >= 512 && !map.contains_key(&key) {
            // Simple bounded eviction to keep RAM strictly capped.
            if let Some(evict_key) = map.keys().next().cloned() {
                map.remove(&evict_key);
            }
        }
        map.insert(key, crate::probaho::nfc_normalize(choice));
        bigram_dirty_flag().store(true, std::sync::atomic::Ordering::Relaxed);
    }
}

/// Looks up a context-scoped preference for `(prev_word, input)`.
pub(crate) fn lookup_bigram_memory(
    prev_word: Option<&str>,
    raw_input: &str,
    lower_input: &str,
) -> Option<String> {
    let prev = prev_word?;
    if prev.is_empty() || raw_input.is_empty() {
        return None;
    }
    let key = make_bigram_key(prev, lower_input);
    bigram_memory_store()
        .read()
        .ok()
        .and_then(|map| map.get(&key).cloned())
}

#[cfg(test)]
pub(crate) fn clear_bigram_memory_for_test() {
    if let Ok(mut map) = bigram_memory_store().write() {
        map.clear();
    }
}

/// Returns true if `s` looks like a pure emoji / symbol suggestion (non-alphanumeric, non-Bengali).
pub(crate) fn is_emoji_candidate(s: &str) -> bool {
    !s.is_empty()
        && !s.is_ascii()
        && !s
            .chars()
            .any(|c| ('\u{0980}'..='\u{09FF}').contains(&c) || c.is_alphanumeric())
}

/// Drops broken un-reduced double-consonant forms (e.g. `বিদদু` / `বিদদুত`) when they are NOT
/// exact dictionary words and a conjunct/dictionary form is already present in `candidates`.
pub(crate) fn prune_unreduced_duplicate_noise(
    db: &lekhani_core::PhoneticDatabase,
    candidates: &mut Vec<String>,
) {
    if candidates.len() <= 1 {
        return;
    }
    // Fast zero-alloc pre-scan: skip cloning `candidates` on ~95% of keystrokes when no
    // non-dictionary candidate contains an adjacent duplicate or dental/retroflex twin pair.
    let mut needs_prune = false;
    for cand in candidates.iter() {
        if cand.is_ascii() || is_emoji_candidate(cand) {
            continue;
        }
        let mut prev: Option<char> = None;
        let mut has_pair = false;
        for ch in cand.chars() {
            if let Some(p) = prev {
                if (p == ch && ('\u{0995}'..='\u{09B9}').contains(&p))
                    || matches!((p, ch), ('দ', 'ড') | ('ড', 'দ') | ('ত', 'ট') | ('ট', 'ত'))
                {
                    has_pair = true;
                    break;
                }
            }
            prev = Some(ch);
        }
        if has_pair && !(db.is_exact_dictionary_word(cand) || db.trie.contains_exact(cand)) {
            needs_prune = true;
            break;
        }
    }
    if !needs_prune {
        return;
    }

    let snapshot = candidates.clone();
    candidates.retain(|cand| {
        if cand.is_ascii() || is_emoji_candidate(cand) {
            return true;
        }
        if db.is_exact_dictionary_word(cand) || db.trie.contains_exact(cand) {
            return true;
        }
        // Detect adjacent identical Bengali consonants (e.g. দদ) or dental/retroflex twins
        // (e.g. দড, তট) where the conjunct form (দ্দ, ত্ত) is already present in `candidates`.
        let chars: Vec<char> = cand.chars().collect();
        for i in 0..chars.len().saturating_sub(1) {
            let c1 = chars[i];
            let c2 = chars[i + 1];
            let is_dup_or_twin = (c1 == c2 && ('\u{0995}'..='\u{09B9}').contains(&c1))
                || matches!((c1, c2), ('দ', 'ড') | ('ড', 'দ') | ('ত', 'ট') | ('ট', 'ত'));
            if is_dup_or_twin {
                let mut conjunct = String::with_capacity(cand.len() + 3);
                for &ch in &chars[..=i] {
                    conjunct.push(ch);
                }
                conjunct.push('্');
                conjunct.push(c1);
                for &ch in &chars[i + 2..] {
                    conjunct.push(ch);
                }
                if snapshot.iter().any(|other| other == &conjunct) {
                    return false;
                }
            }
        }
        true
    });
}

/// Shared emoji hint policy across Avro Smart and LPS Smart:
/// - Hidden in Classic mode, private/incognito fields, and Formal apps.
/// - Otherwise, keeps at most 1 matching emoji in a trailing slot (index >= 3) so Slots 0..=2
///   always remain real Bengali words (or Slot 1 raw Latin in LPS).
pub(crate) fn apply_emoji_hint_hygiene(
    db: &lekhani_core::PhoneticDatabase,
    is_classic: bool,
    is_private: bool,
    candidates: &mut Vec<String>,
) {
    let mut existing_emoji: Option<String> = None;
    candidates.retain(|c| {
        if is_emoji_candidate(c) {
            if existing_emoji.is_none() {
                existing_emoji = Some(c.clone());
            }
            false
        } else {
            true
        }
    });
    if is_classic || is_private || get_input_tone() == InputTone::Formal {
        return;
    }
    let emoji = existing_emoji.or_else(|| {
        let top_bn = candidates.first().filter(|w| {
            !w.is_ascii() && (db.is_exact_dictionary_word(w) || db.trie.contains_exact(w))
        })?;
        db.lookup_emoji_keywords(top_bn).into_iter().next()
    });
    if let Some(em) = emoji {
        let target_idx = candidates.len().min(3);
        candidates.insert(target_idx, em);
    }
}

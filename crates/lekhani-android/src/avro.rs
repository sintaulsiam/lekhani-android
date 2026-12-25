//! Avro Phonetic Transliteration Engine powered by `lekhani-parser` and `lekhani-ai`
//!
//! Provides deterministic Roman-to-Bengali transliteration according to
//! classic Avro Phonetic muscle memory standards using the upstream
//! zero-allocation L1 Trie grammar compiler from `lekhani-parser`.

use hashbrown::HashMap;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::OnceLock;

static BILINGUAL_CLITIC_ENABLED: AtomicBool = AtomicBool::new(false);

/// Enable or disable bilingual clitic resolution globally (default: false)
pub fn set_bilingual_clitic_enabled(enabled: bool) {
    BILINGUAL_CLITIC_ENABLED.store(enabled, Ordering::Relaxed);
    lekhani_core::bilingual::set_bilingual_clitic_enabled(enabled);
}

/// Returns true if bilingual clitic resolution is currently enabled
pub fn is_bilingual_clitic_enabled() -> bool {
    BILINGUAL_CLITIC_ENABLED.load(Ordering::Relaxed)
}

static PARSER: OnceLock<lekhani_parser::LekhaniParser> = OnceLock::new();

pub fn get_avro_parser() -> &'static lekhani_parser::LekhaniParser {
    PARSER.get_or_init(lekhani_parser::default_avro_parser)
}

pub use crate::avro_helpers::{
    are_phonetically_compatible, collapse_elongation, get_override_words,
    get_phonetic_equivalence_candidates, has_override_word,
    prioritize_common_or_override_candidate, prioritize_common_or_override_candidate_with_context,
};

pub use lekhani_core::bilingual::{
    ascii_digits_to_bengali, bengali_digits_to_ascii, is_common_tech_acronym,
    resolve_digit_unit_candidates, COMMON_TECH_ACRONYMS,
};

/// Returns true if the token contains explicit, unambiguous Avro grammatical operators
/// or mid-word case distinctions that indicate intentional phonetic rule typing.
///
/// Executes in single-pass linear byte time (< 5 nanoseconds) with zero heap allocations.
#[inline]
pub fn has_explicit_avro_intent(input: &str) -> bool {
    lekhani_parser::has_explicit_avro_intent(input)
        || (input.contains('\'')
            && lekhani_parser::has_explicit_avro_intent(&input.replace('\'', "`")))
}

/// Detects social media mentions (@user) and hashtags (#tag) to preserve verbatim ASCII handles
pub use crate::avro_stages::{
    resolve_bilingual_hyphen_clitic, resolve_generative_morphology,
    resolve_social_mention_or_hashtag, resolve_unhyphenated_bilingual_clitic,
};

/// Returns true if the token is strictly non-phonetic (social mention, hashtag, or numeric expression)
/// where NLP context scoring is irrelevant.
pub fn is_avro_special_fastpath(input: &str) -> bool {
    input.starts_with('@')
        || input.starts_with('#')
        || (!input.is_empty()
            && input.chars().all(|c| {
                c.is_ascii_digit() || ('\u{09E6}'..='\u{09EF}').contains(&c) || c == '.' || c == ','
            })
            && input
                .chars()
                .any(|c| c.is_ascii_digit() || ('\u{09E6}'..='\u{09EF}').contains(&c)))
        || resolve_digit_unit_candidates(input).is_some()
        || has_explicit_avro_intent(input)
        || repeated_vowel_candidate(input).is_some()
        || (is_bilingual_clitic_enabled()
            && (resolve_bilingual_hyphen_clitic(input).is_some()
                || resolve_unhyphenated_bilingual_clitic(input).is_some()))
}

// ──────────────────────────────────────────────────────────────────────────────
// Transliteration Pipeline Stages (Modular & Decomposed)
// ──────────────────────────────────────────────────────────────────────────────

fn stage_user_autocorrect(
    input: &str,
    lower: &str,
    db: &lekhani_core::phonetic::PhoneticDatabase,
) -> Option<(String, Vec<String>)> {
    if let Ok(uac) = db.user_autocorrect.read() {
        if let Some(replacement) = uac.get(input).or_else(|| uac.get(lower)) {
            let primary = replacement.clone();
            let mut candidates = vec![primary.clone()];
            let parser = get_avro_parser();
            let def = parser.convert(input);
            if def != primary {
                candidates.push(def);
            }
            append_prefix_matches(lower, &primary, &mut candidates);
            return Some((primary, candidates));
        }
    }
    None
}

fn stage_social_mentions(input: &str) -> Option<(String, Vec<String>)> {
    if let Some((primary, mut candidates)) = resolve_social_mention_or_hashtag(input) {
        let def_pure = get_avro_parser().convert(input);
        if !def_pure.is_empty() && !candidates.contains(&def_pure) {
            candidates.push(def_pure);
        }
        return Some((primary, candidates));
    }
    None
}

fn stage_digit_units_and_numbers(input: &str) -> Option<(String, Vec<String>)> {
    // Fast-path 2: Digit units, quantifiers, currency, and ordinals (e.g. 10ta -> ১০টা, 500tk -> ৫০০ টাকা, 1st -> ১ম)
    if let Some((primary, mut candidates)) = resolve_digit_unit_candidates(input) {
        let def_pure = get_avro_parser().convert(input);
        if !def_pure.is_empty() && !candidates.contains(&def_pure) {
            candidates.push(def_pure);
        }
        return Some((primary, candidates));
    }

    // Fast-path 2a: Bengali date/ordinal suffixes on ASCII digits (e.g. "21she" -> "২১শে", "1la" -> "১লা")
    let digit_prefix_len = input.bytes().take_while(|b| b.is_ascii_digit()).count();
    if (1..=4).contains(&digit_prefix_len) && digit_prefix_len < input.len() {
        let (digits, suffix) = input.split_at(digit_prefix_len);
        let bn_suffix = match suffix {
            "she" => Some("শে"),
            "la" => Some("লা"),
            "ra" => Some("রা"),
            "tha" => Some("ঠা"),
            _ => None,
        };
        if let Some(suf) = bn_suffix {
            let bn = format!("{}{}", ascii_digits_to_bengali(digits), suf);
            return Some((bn.clone(), vec![bn, input.to_string()]));
        }
    }

    // Fast-path 2b: Pure numeric literals, decimals, times, percentages, and hyphenated numbers
    // (e.g. "12486" -> "১২৪৮৬", "8.4" -> "৮.৪", "10:30" -> "১০:৩০", "100%" -> "১০০%", "01711-000000" -> "০১৭১১-০০০০০০")
    if !input.is_empty()
        && !input.starts_with('-')
        && input.chars().all(|c| {
            c.is_ascii_digit()
                || ('\u{09E6}'..='\u{09EF}').contains(&c)
                || matches!(c, '.' | ',' | ':' | '%' | '-')
        })
        && input
            .chars()
            .any(|c| c.is_ascii_digit() || ('\u{09E6}'..='\u{09EF}').contains(&c))
    {
        let b_num = ascii_digits_to_bengali(input);
        let a_num = bengali_digits_to_ascii(input);
        let candidates = if b_num == a_num {
            vec![b_num.clone()]
        } else {
            vec![b_num.clone(), a_num]
        };
        return Some((b_num, candidates));
    }

    None
}

pub(crate) fn stage_bilingual_clitics(input: &str) -> Option<(String, Vec<String>)> {
    if is_bilingual_clitic_enabled() {
        if let Some((primary, mut candidates)) = resolve_bilingual_hyphen_clitic(input) {
            let def_pure = get_avro_parser().convert(input);
            if !def_pure.is_empty() && !candidates.contains(&def_pure) {
                candidates.push(def_pure);
            }
            return Some((primary, candidates));
        }

        if let Some((primary, mut candidates)) = resolve_unhyphenated_bilingual_clitic(input) {
            let def_pure = get_avro_parser().convert(input);
            if !def_pure.is_empty() && !candidates.contains(&def_pure) {
                candidates.push(def_pure);
            }
            return Some((primary, candidates));
        }
    }
    None
}

fn stage_explicit_avro_intent(
    input: &str,
    lower: &str,
    db: &lekhani_core::phonetic::PhoneticDatabase,
) -> Option<(String, Vec<String>)> {
    // Fast-path 3b: Explicit Avro Grammar & Intent Fast-Path
    if has_explicit_avro_intent(input) {
        let parser = get_avro_parser();
        let def = parser.convert(input);
        if !def.is_empty() {
            let mut candidates = vec![def.clone()];
            let lower_def = parser.convert(lower);
            if !lower_def.is_empty() && lower_def != def && !candidates.contains(&lower_def) {
                candidates.push(lower_def);
            }
            if let Some(cands) = db.lookup_override(lower) {
                for (w, _) in cands {
                    let w_str = w.to_string();
                    if !candidates.contains(&w_str) {
                        candidates.push(w_str);
                    }
                }
            }
            append_prefix_matches(lower, &def, &mut candidates);
            if !candidates.iter().any(|c| c.eq_ignore_ascii_case(input)) {
                candidates.push(input.to_string());
            }
            return Some((def, candidates));
        }
    }
    None
}

fn stage_generative_morphology(input: &str) -> Option<(String, Vec<String>)> {
    if !has_explicit_avro_intent(input)
        && lekhani_core::phonetic::contextual_rules::resolve_acronym_with_suffix(input).is_some()
    {
        return None;
    }
    if let Some((primary, mut candidates)) = resolve_generative_morphology(input) {
        let def_pure = get_avro_parser().convert(input);
        let def_nfc = crate::probaho::nfc_normalize(&def_pure);
        let lit_skel = build_phonetic_skeleton(&def_nfc);
        if lit_skel.len() >= 2 {
            let mut cand_skel = Vec::with_capacity(16);
            let mut dp = Vec::with_capacity(17);
            candidates.retain(|c| {
                c == &primary
                    || c == &def_nfc
                    || c.eq_ignore_ascii_case(input)
                    || !is_phonetic_skeleton_noise_precomputed(
                        c,
                        &lit_skel,
                        &mut cand_skel,
                        &mut dp,
                    )
            });
        }
        if !def_pure.is_empty() && !candidates.contains(&def_pure) {
            candidates.push(def_pure);
        }
        if !candidates.iter().any(|c| c.eq_ignore_ascii_case(input)) {
            candidates.push(input.to_string());
        }
        return Some((primary, candidates));
    }
    None
}

fn stage_short_input_phonetic(
    input: &str,
    lower: &str,
    def: &str,
    db: &lekhani_core::phonetic::PhoneticDatabase,
) -> (String, Vec<String>) {
    let mut short_candidates = Vec::with_capacity(12);

    // 1. Direct phonetic transliteration is always the primary preedit for short inputs
    let primary = def.to_string();
    short_candidates.push(primary.clone());

    // 2a. Short English words, digits & Latin escape hatch (e.g. "ok", "hi", "fb", "id", "to", "no")
    let is_passthrough = (crate::english::is_recognized_english_word(input)
        && !short_candidates
            .iter()
            .any(|c| c.eq_ignore_ascii_case(input)))
        || (input.chars().all(|c| c.is_ascii_digit())
            && !short_candidates.contains(&input.to_string()));
    if is_passthrough {
        short_candidates.insert(1.min(short_candidates.len()), input.to_string());
    }

    // 2. Shorthand & Common Contractions (offered as secondary suggestions)
    if let Some(words) = get_override_words(input).or_else(|| get_override_words(lower)) {
        for w in words {
            if !short_candidates.contains(&w) {
                short_candidates.push(w);
            }
        }
    }
    if let Some(shorthand) = db.shorthand.get(input).or_else(|| db.shorthand.get(lower)) {
        if !short_candidates.iter().any(|c| c == shorthand) {
            short_candidates.push(shorthand.clone());
        }
    }

    // Common word prefixes sorted by confidence score descending, then length ascending
    let max_len = if lower.len() == 1 { 3 } else { 6 };
    let mut prefix_entries = db.lookup_override_prefix(lower, max_len, 256);
    prefix_entries.sort_by(|a, b| {
        let score_a = a.1.first().map(|(_, s)| s).unwrap_or(0.0);
        let score_b = b.1.first().map(|(_, s)| s).unwrap_or(0.0);
        score_b
            .partial_cmp(&score_a)
            .unwrap_or(std::cmp::Ordering::Equal)
            .then_with(|| a.0.len().cmp(&b.0.len()))
    });
    for (_, entry) in prefix_entries {
        for (w, score) in entry {
            if score >= 0.90 && !short_candidates.iter().any(|c| c == w) {
                short_candidates.push(w.to_string());
            }
            if short_candidates.len() >= 8 {
                break;
            }
        }
        if short_candidates.len() >= 8 {
            break;
        }
    }

    // Common word prefixes sorted by frequency
    if short_candidates.len() < 8 {
        for p in db.search_dictionary(&primary, 8 - short_candidates.len()) {
            if !short_candidates.contains(&p) {
                short_candidates.push(p);
            }
        }
    }

    // 3. High-frequency natural completions from CORE_BENGALI_FREQUENCIES
    let freq_completions = get_frequency_completions(&primary, 8);
    for word in freq_completions {
        if !short_candidates.iter().any(|c| c == &word) {
            short_candidates.push(word);
        }
        if short_candidates.len() >= 8 {
            break;
        }
    }

    // 4. Custom User Words
    if let Ok(learner) = db.learner.read() {
        for w in &learner.custom_user_words {
            if w.starts_with(&primary) && !short_candidates.iter().any(|c| c == w) {
                short_candidates.push(w.clone());
            }
            if short_candidates.len() >= 8 {
                break;
            }
        }
    }

    // Ensure def is present
    if !short_candidates.iter().any(|c| c == def) {
        short_candidates.push(def.to_string());
    }

    lekhani_core::phonetic::contextual_rules::apply_contextual_homophone_rules(
        input,
        &[],
        "",
        "",
        false,
        has_explicit_avro_intent(input),
        &mut short_candidates,
    );
    let primary = short_candidates.first().cloned().unwrap_or(primary);

    (primary, short_candidates)
}

/// Context object encapsulating the environment and inputs for phonetic transliteration.
pub struct AvroRequestContext<'a> {
    pub input: &'a str,
    pub context: &'a [&'a str],
    pub lower: &'a str,
    pub def: &'a str,
    pub db: &'a lekhani_core::phonetic::PhoneticDatabase,
    pub remembered_choice: Option<String>,
    pub autocorrect_replacement: Option<&'a str>,
    pub is_explicit_common: bool,
}

/// Returns `true` when an ASCII phonetic buffer is too long or resembles keyboard mash /
/// mixed alphanumeric text, so heavy beam/neural/fuzzy recovery should be skipped immediately.
pub(crate) fn is_likely_gibberish_or_too_long(input: &str) -> bool {
    const MAX_HEAVY_LEN: usize = 22;
    if input.len() > MAX_HEAVY_LEN {
        return true;
    }
    let mut has_alpha = false;
    let mut has_digit = false;
    let mut consonant_run = 0u8;
    for b in input.bytes() {
        if b.is_ascii_digit() {
            has_digit = true;
            consonant_run = 0;
        } else if b.is_ascii_alphabetic() {
            has_alpha = true;
            let low = b.to_ascii_lowercase();
            if matches!(low, b'a' | b'e' | b'i' | b'o' | b'u' | b'y') {
                consonant_run = 0;
            } else {
                consonant_run = consonant_run.saturating_add(1);
                if consonant_run >= 8 {
                    return true;
                }
            }
        } else {
            consonant_run = 0;
        }
    }
    has_alpha && has_digit
}

fn stage_phonetic_engine(ctx: &AvroRequestContext<'_>) -> (String, Vec<String>) {
    if is_likely_gibberish_or_too_long(ctx.input) {
        let def_norm = if ctx.def.contains('\u{09BC}') {
            crate::probaho::nfc_normalize(ctx.def)
        } else {
            ctx.def.to_string()
        };
        let mut cands = Vec::with_capacity(2);
        if !def_norm.is_empty() {
            cands.push(def_norm.clone());
        }
        if !ctx.input.is_empty() && !cands.iter().any(|c| c == ctx.input) {
            cands.push(ctx.input.to_string());
        }
        return (def_norm, cands);
    }

    let mut candidate_memory = HashMap::new();
    if let Some(ref choice) = ctx.remembered_choice {
        candidate_memory.insert(ctx.input.to_string(), choice.clone());
    }

    let def_norm_early = if ctx.def.contains('\u{09BC}') {
        crate::probaho::nfc_normalize(ctx.def)
    } else {
        ctx.def.to_string()
    };
    let (mut raw_candidates, _selected_idx) = if crate::session::is_phonetic_warming() {
        match crate::session::try_get_phonetic_suggestion().and_then(|m| m.try_lock().ok()) {
            Some(mut sugg) => sugg.suggest_with_multi_context(
                ctx.input,
                ctx.context,
                false,
                true,
                &candidate_memory,
            ),
            None => {
                let mut cands = Vec::with_capacity(2);
                if !def_norm_early.is_empty() {
                    cands.push(def_norm_early.clone());
                }
                if !ctx.input.is_empty() && !cands.iter().any(|c| c == ctx.input) {
                    cands.push(ctx.input.to_string());
                }
                return (def_norm_early, cands);
            }
        }
    } else {
        let sugg_mutex = crate::session::get_phonetic_suggestion();
        let mut sugg = match sugg_mutex.lock() {
            Ok(guard) => guard,
            Err(poisoned) => poisoned.into_inner(),
        };
        sugg.suggest_with_multi_context(ctx.input, ctx.context, false, true, &candidate_memory)
    };

    if raw_candidates.is_empty() && !ctx.def.is_empty() {
        raw_candidates.push(ctx.def.to_string());
    }

    // 1. Muscle-memory invariant: literal Avro conversion is ALWAYS retained
    let def_norm = if ctx.def.contains('\u{09BC}') {
        crate::probaho::nfc_normalize(ctx.def)
    } else {
        ctx.def.to_string()
    };
    if !def_norm.is_empty() {
        let db = crate::session::get_core_database();
        let top_is_in_dict = raw_candidates
            .first()
            .map(|w| db.is_exact_dictionary_word(w) || db.trie.contains_exact(w))
            .unwrap_or(false);
        let top_is_override = ctx.is_explicit_common;
        let top_is_contextual =
            is_contextual_homophone_winner(ctx.input, ctx.context, raw_candidates.first());
        let is_bilingual_loanword =
            lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(ctx.lower).is_some();
        let top_is_valid =
            top_is_in_dict || top_is_override || top_is_contextual || is_bilingual_loanword;
        let def_in_dict =
            db.is_exact_dictionary_word(&def_norm) || db.trie.contains_exact(&def_norm);
        let is_top_distant = !top_is_valid
            || (!top_is_contextual
                && !is_bilingual_loanword
                && is_top_truncated_or_distant(
                    raw_candidates.first(),
                    &def_norm,
                    def_in_dict,
                    top_is_in_dict,
                ));

        if let Some(pos) = raw_candidates.iter().position(|c| c == &def_norm) {
            if is_top_distant
                && pos > 0
                && ctx.remembered_choice.is_none()
                && !has_explicit_avro_intent(ctx.input)
                && !ctx.is_explicit_common
            {
                let cand = raw_candidates.remove(pos);
                raw_candidates.insert(0, cand);
            }
        } else {
            let insert_idx =
                if is_top_distant && ctx.remembered_choice.is_none() && !ctx.is_explicit_common {
                    0
                } else {
                    1.min(raw_candidates.len())
                };
            raw_candidates.insert(insert_idx, def_norm.clone());
        }

        // 1b. For OOV words with merged conjuncts (e.g. "sintaul" -> "সিন্তাউল"), surface the
        // unmerged syllable-split variant ("সিনতাউল") in Slot 1 so one tap selects & learns it.
        if !def_in_dict && !ctx.is_explicit_common && !has_explicit_avro_intent(ctx.input) {
            let parser = get_avro_parser();
            for split_cand in lekhani_core::phonetic::text_utils::collect_split_conjunct_candidates(
                ctx.input,
                &def_norm,
                |s| crate::probaho::nfc_normalize(&parser.convert(s)),
            ) {
                if !raw_candidates.contains(&split_cand) {
                    let idx = 1.min(raw_candidates.len());
                    raw_candidates.insert(idx, split_cand);
                }
            }
        }
    }

    // 2. Verbatim Latin input escape hatch
    if ctx.input.is_ascii()
        && ctx.input.len() >= 2
        && !raw_candidates
            .iter()
            .any(|c| c.eq_ignore_ascii_case(ctx.input))
    {
        raw_candidates.push(ctx.input.to_string());
    }

    // 3. User remembered choice takes Slot 0 if not explicitly Avro grammar
    if let Some(ref choice) = ctx.remembered_choice {
        if !has_explicit_avro_intent(ctx.input) {
            if let Some(pos) = raw_candidates.iter().position(|c| c == choice) {
                raw_candidates.remove(pos);
            }
            raw_candidates.insert(0, choice.clone());
        }
    }

    if !has_explicit_avro_intent(ctx.input) && ctx.remembered_choice.is_none() {
        prioritize_common_or_override_candidate_with_context(
            ctx.input,
            &mut raw_candidates,
            !ctx.context.is_empty(),
        );
    }

    // Prune divergent fuzzy/stem noise (e.g. "আকছি" for "akram", "লঙ্ঘ" for "ongh")
    // while keeping literal transliteration, explicit overrides, phonetic equivalents, and contextual winners.
    if !has_explicit_avro_intent(ctx.input)
        && lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(ctx.lower).is_none()
    {
        let lit_skel = build_phonetic_skeleton(&def_norm);
        if lit_skel.len() >= 2 {
            let override_words = ctx
                .db
                .lookup_override(ctx.input)
                .or_else(|| ctx.db.lookup_override(ctx.lower));
            let mut cand_skel = Vec::with_capacity(16);
            let mut dp = Vec::with_capacity(17);
            raw_candidates.retain(|c| {
                if c == &def_norm
                    || ctx.remembered_choice.as_deref() == Some(c.as_str())
                    || c.eq_ignore_ascii_case(ctx.input)
                    || override_words
                        .as_ref()
                        .is_some_and(|e| e.iter().any(|(w, _)| w == c))
                {
                    return true;
                }
                if !is_phonetic_skeleton_noise_precomputed(c, &lit_skel, &mut cand_skel, &mut dp) {
                    return true;
                }
                is_contextual_homophone_winner(ctx.input, ctx.context, Some(c))
            });
        }
    }

    let primary = raw_candidates.first().cloned().unwrap_or_default();
    let primary_nfc = if primary.contains('\u{09BC}') {
        crate::probaho::nfc_normalize(&primary)
    } else {
        primary
    };

    append_prefix_matches(ctx.lower, &primary_nfc, &mut raw_candidates);

    let mut normalized_candidates = Vec::with_capacity(raw_candidates.len());
    for c in raw_candidates {
        let norm = if c.contains('\u{09BC}') {
            crate::probaho::nfc_normalize(&c)
        } else {
            c
        };
        if !normalized_candidates.contains(&norm) {
            normalized_candidates.push(norm);
        }
    }

    (primary_nfc, normalized_candidates)
}

/// Transliterates Romanized ASCII text to Bengali script using `lekhani-core`'s
/// production PhoneticSuggestion engine, bilingual loanwords, and Avro Trie parser.
///
/// Returns (primary_transliteration, list_of_candidates).
pub fn transliterate_avro_with_context(input: &str, context: &[&str]) -> (String, Vec<String>) {
    transliterate_avro_with_context_inner(input, context, true)
}

pub(crate) fn transliterate_avro_no_morphology(input: &str) -> (String, Vec<String>) {
    transliterate_avro_with_context_inner(input, &[], false)
}

/// Returns true if the token is an in-flight URL or email address that should stay Latin.
pub(crate) fn is_url_or_email_token(s: &str) -> bool {
    let lower = s.to_ascii_lowercase();
    lower.starts_with("http://")
        || lower.starts_with("https://")
        || lower.starts_with("www.")
        || (!s.starts_with('@') && s.contains('@'))
}

/// Runs shared phonetic pre-stages common to Avro and LPS:
/// user autocorrect, social mentions/hashtags, URLs/emails, digit units/numbers, bilingual clitics, and repeated vowels.
pub(crate) fn try_shared_phonetic_prestages(
    input: &str,
    lower: &str,
    db: &lekhani_core::phonetic::PhoneticDatabase,
) -> Option<(String, Vec<String>)> {
    if let Some(res) = stage_user_autocorrect(input, lower, db) {
        return Some(res);
    }
    if is_url_or_email_token(input) {
        return Some((input.to_string(), vec![input.to_string()]));
    }
    if let Some(res) = stage_social_mentions(input) {
        return Some(res);
    }
    if let Some(res) = stage_digit_units_and_numbers(input) {
        return Some(res);
    }
    if let Some(res) = stage_bilingual_clitics(input) {
        return Some(res);
    }
    if let Some(rep) = repeated_vowel_candidate(input) {
        let mut cands = vec![rep.clone()];
        let conv = crate::probaho::nfc_normalize(&get_avro_parser().convert(input));
        if !conv.is_empty() && !cands.contains(&conv) {
            cands.push(conv);
        }
        if !cands.iter().any(|c| c == input) {
            cands.push(input.to_string());
        }
        return Some((rep, cands));
    }
    None
}

fn transliterate_avro_with_context_inner(
    input: &str,
    context: &[&str],
    allow_morphology: bool,
) -> (String, Vec<String>) {
    if input.is_empty() {
        return (String::new(), Vec::new());
    }

    // Soft apostrophe escape: mobile users type ' as a consonant/vowel separator (e.g. k'kh -> k`kh -> কখ)
    let escaped_storage: String;
    let effective_input = if input.contains('\'') {
        escaped_storage = input.replace('\'', "`");
        escaped_storage.as_str()
    } else {
        input
    };
    let input = effective_input;

    // Guard against pure-escape / pure-symbol inputs (e.g. "'''", "```", "^^") that have no
    // alphanumeric or Bengali characters and can yield empty candidate lists in lekhani-core.
    if !input
        .chars()
        .any(|c| c.is_alphanumeric() || ('\u{0980}'..='\u{09FF}').contains(&c))
    {
        let conv = get_avro_parser().convert(input);
        let norm = if conv.contains('\u{09BC}') {
            crate::probaho::nfc_normalize(&conv)
        } else {
            conv
        };
        return if norm.is_empty() {
            (String::new(), vec![input.to_string()])
        } else {
            (norm.clone(), vec![norm, input.to_string()])
        };
    }

    let lower = if input.is_ascii() {
        input.to_ascii_lowercase()
    } else {
        input.to_lowercase()
    };
    let db = crate::session::get_core_database();

    // Stages 1..4.5: Shared Phonetic Pre-Stages (user autocorrect, mentions, digits/units, clitics, repeated vowels)
    if let Some(res) = try_shared_phonetic_prestages(input, &lower, &db) {
        return res;
    }

    // Stage 5: Explicit Avro Grammar & Intent Fast-Path
    if let Some(res) = stage_explicit_avro_intent(input, &lower, &db) {
        return res;
    }

    // Stage 5.5: Canonical phonetic aliases for words whose Avro spelling differs from pronunciation
    if !has_explicit_avro_intent(input) {
        if let Some(alias) = common_phonetic_override(&lower) {
            let def_pure = get_avro_parser().convert(input);
            let mut cands = vec![alias.to_string()];
            if !def_pure.is_empty() && def_pure != alias {
                cands.push(def_pure);
            }
            cands.push(input.to_string());
            return (alias.to_string(), cands);
        }
    }

    // Stage 6: Generative morphology & dialectal verb conjugations
    if allow_morphology {
        if let Some(res) = stage_generative_morphology(input) {
            return res;
        }
    }

    let parser = get_avro_parser();
    let def = parser.convert(input);

    // Stage 7: Short input phonetic (< 2 chars)
    if input.chars().count() <= 2 {
        return stage_short_input_phonetic(input, &lower, &def, &db);
    }

    // Candidate memory & system autocorrect lookup for general inputs
    let mut remembered_choice: Option<String> = None;
    if let Ok(learner) = db.learner.read() {
        if let Some(error_override) = learner
            .lookup_input_error(input)
            .or_else(|| learner.lookup_input_error(&lower))
        {
            remembered_choice = Some(error_override.to_string());
        } else if let Some(user_choice) = learner
            .candidate_memory
            .get(input)
            .or_else(|| learner.candidate_memory.get(&lower))
        {
            remembered_choice = Some(user_choice.clone());
        }
    }

    let is_explicit_common = has_override_word(input)
        || has_override_word(&lower)
        || db.lookup_override(input).is_some()
        || db.lookup_override(&lower).is_some();
    let autocorrect_replacement = if remembered_choice.is_none() && !is_explicit_common {
        db.autocorrect
            .get(input)
            .or_else(|| db.autocorrect.get(&lower))
            .map(|s| s.as_str())
    } else {
        None
    };

    let req_ctx = AvroRequestContext {
        input,
        context,
        lower: &lower,
        def: &def,
        db: &db,
        remembered_choice,
        autocorrect_replacement,
        is_explicit_common,
    };

    // Stage 8: Upstream Phonetic Engine with Multi-Tier Contextual Ranking
    stage_phonetic_engine(&req_ctx)
}

/// Convenience wrapper for zero-context transliteration
pub fn transliterate_avro(input: &str) -> (String, Vec<String>) {
    transliterate_avro_with_context(input, &[])
}

fn get_sorted_autocorrect_index(
    db: &lekhani_core::phonetic::PhoneticDatabase,
) -> &'static [(String, String)] {
    static SORTED_AUTOCORRECT: std::sync::OnceLock<Vec<(String, String)>> =
        std::sync::OnceLock::new();
    SORTED_AUTOCORRECT
        .get_or_init(|| {
            let mut entries: Vec<(String, String)> = db
                .autocorrect
                .iter()
                .map(|(k, v)| (k.clone(), v.clone()))
                .collect();
            entries.sort_unstable_by(|a, b| a.0.cmp(&b.0));
            entries
        })
        .as_slice()
}

fn append_prefix_matches(lower: &str, primary: &str, candidates: &mut Vec<String>) {
    if primary.chars().count() < 2 {
        return;
    }
    let db = crate::session::get_core_database();

    // 1. Direct prefix matches from core Trie (always keep first to preserve explicit intent like "baRi").
    let prefix_matches = crate::avro_helpers::cached_prefix_entries(&db, primary, 4);
    for (w, _) in prefix_matches {
        if candidates.len() >= 10 {
            break;
        }
        if !candidates.iter().any(|c| c == &w) {
            candidates.push(w);
        }
    }

    // 1b. Secondary frequency-sorted prefix matches across top Bengali stems + common
    //     orthographic stem variants (e.g. "বিদ্দু" -> "বিদ্যু" -> "বিদ্যুৎ").
    let mut alt_stems: Vec<String> = Vec::with_capacity(4);
    for c in candidates.iter().take(4) {
        if c.is_ascii() || crate::avro_helpers::is_emoji_candidate(c) {
            continue;
        }
        if c.contains("দ্দ") {
            let ya_variant = c.replacen("দ্দ", "দ্য", 1);
            if !alt_stems.iter().any(|s| s == &ya_variant) {
                alt_stems.push(ya_variant);
            }
        }
    }
    if !alt_stems.is_empty() {
        let mut alt_hits: Vec<(String, u32)> = Vec::with_capacity(8);
        for stem in &alt_stems {
            for (w, freq) in crate::avro_helpers::cached_prefix_entries(&db, stem, 6) {
                if !candidates.iter().any(|c| c == &w) && !alt_hits.iter().any(|(cw, _)| cw == &w) {
                    alt_hits.push((w, freq));
                }
            }
        }
        alt_hits.sort_by_key(|a| std::cmp::Reverse(a.1));
        for (w, _) in alt_hits.into_iter().take(3).rev() {
            // Surface high-frequency completions prominently right after the top 2 Bengali words.
            let idx = candidates.len().min(2);
            candidates.insert(idx, w);
        }
    }

    // 2. Reph variant prefix search (e.g. 'কিংকরত' -> 'কিংকর্ত', 'কিংকরতব্যব' -> 'কিংকর্তব্যব')
    // This allows in-flight un-reduced 'র' + consonant to match Reph words in the 103K vocabulary trie.
    let chars: Vec<char> = primary.chars().collect();
    let mut has_plain_r_cons = false;
    let mut reph_buf = Vec::with_capacity(chars.len() + 2);
    let mut idx = 0;
    while idx < chars.len() {
        if chars[idx] == 'র'
            && idx + 1 < chars.len()
            && (('\u{0995}'..='\u{09B9}').contains(&chars[idx + 1])
                || ('\u{09DC}'..='\u{09DF}').contains(&chars[idx + 1])
                || chars[idx + 1] == 'ৎ')
        {
            reph_buf.push('র');
            reph_buf.push('্');
            reph_buf.push(chars[idx + 1]);
            has_plain_r_cons = true;
            idx += 2;
        } else {
            reph_buf.push(chars[idx]);
            idx += 1;
        }
    }
    if has_plain_r_cons {
        let reph_primary: String = reph_buf.into_iter().collect();
        let reph_matches = db.trie.find_prefix_entries(&reph_primary, 4);
        for (w, _) in reph_matches {
            if candidates.len() >= 8 {
                break;
            }
            if !candidates.iter().any(|c| c == w) {
                candidates.push(w.to_string());
            }
        }
    }

    // 3. Autocorrect prefix lookahead for long compound words (>= 4 Latin characters)
    if lower.len() >= 4 {
        let sorted = get_sorted_autocorrect_index(&db);
        let start = sorted.partition_point(|(k, _)| k.as_str() < lower);
        for (k, v) in &sorted[start..] {
            if !k.starts_with(lower) || candidates.len() >= 8 {
                break;
            }
            if !candidates.contains(v) {
                candidates.push(v.clone());
            }
        }
    }

    // 4. Custom User Words
    if let Ok(learner) = db.learner.read() {
        for w in &learner.custom_user_words {
            if candidates.len() >= 8 {
                break;
            }
            if w.starts_with(primary) && !candidates.contains(w) {
                candidates.push(w.clone());
            }
        }
    };
}

fn get_frequency_completions(prefix: &str, limit: usize) -> Vec<String> {
    if prefix.is_empty() {
        return Vec::new();
    }
    let mut results = Vec::with_capacity(limit);
    for &(word, _freq) in lekhani_core::phonetic::database::CORE_BENGALI_FREQUENCIES {
        if word.starts_with(prefix) && word != prefix && !results.iter().any(|r| r == word) {
            results.push(word.to_string());
            if results.len() >= limit {
                break;
            }
        }
    }
    results
}

/// Unified Phase C / D resolver for Avro candidates and preedit.
/// Guarantees that:
/// 1. Bidirectional context scoring, candidate memory, inflected overrides, and geminate rules execute identically.
/// 2. `preedit` is 100% mathematically synchronized with `candidates[0]`.
/// 3. Normalization is single-pass NFC without duplicate allocations.
#[inline]
fn is_top_truncated_or_distant(
    top: Option<&String>,
    literal: &str,
    literal_in_dict: bool,
    top_in_dict: bool,
) -> bool {
    let Some(top_str) = top else {
        return true;
    };
    let top_len = top_str.chars().count();
    let lit_len = literal.chars().count();
    let dropped_trailing_kar = !literal_in_dict
        && lit_len <= top_len + 2
        && (literal.starts_with(top_str.as_str())
            || (literal
                .chars()
                .last()
                .is_some_and(|c| matches!(c, '\u{09BE}'..='\u{09CC}'))
                && !top_str
                    .chars()
                    .last()
                    .is_some_and(|tc| matches!(tc, '\u{09BE}'..='\u{09CC}'))));
    if dropped_trailing_kar {
        return true;
    }
    lit_len >= 4
        && top_len + 1 < lit_len
        && !(top_in_dict && !literal_in_dict && top_len >= 4 && lit_len <= top_len + 3)
}

/// Generates repeated independent Bengali vowels for expressive elongation (e.g. "iiiii" -> "ইইইইই").
pub(crate) fn repeated_vowel_candidate(input: &str) -> Option<String> {
    let bytes = input.as_bytes();
    if bytes.len() < 3 {
        return None;
    }
    let first = bytes[0];
    if !bytes.iter().all(|&b| b == first) {
        return None;
    }
    let bn = match first {
        b'a' => 'আ',
        b'i' => 'ই',
        b'u' => 'উ',
        b'e' => 'এ',
        b'o' => 'ও',
        _ => return None,
    };
    Some(std::iter::repeat_n(bn, bytes.len()).collect())
}

pub(crate) fn common_phonetic_override(lower: &str) -> Option<&'static str> {
    lekhani_core::phonetic::PhoneticDatabase::lookup_common_phonetic_override(lower)
        .and_then(|entries| entries.first().copied())
}

fn normalize_phonetic_consonant(ch: char) -> Option<char> {
    match ch {
        'ক' | 'খ' => Some('ক'),
        'গ' | 'ঘ' => Some('গ'),
        'চ' | 'ছ' => Some('চ'),
        'জ' | 'ঝ' | 'য' => Some('জ'),
        'ঙ' | 'ঞ' | 'ং' => Some('ঙ'),
        'ট' | 'ঠ' | 'ত' | 'থ' | 'ৎ' => Some('ত'),
        'ড' | 'ঢ' | 'দ' | 'ধ' => Some('দ'),
        'ণ' | 'ন' => Some('ন'),
        'প' | 'ফ' => Some('প'),
        'ব' | 'ভ' => Some('ব'),
        'ম' => Some('ম'),
        'র' | 'ড়' | 'ঢ়' => Some('র'),
        'ল' => Some('ল'),
        'শ' | 'ষ' | 'স' => Some('স'),
        'হ' => Some('হ'),
        'য়' => Some('য়'),
        _ => None,
    }
}

fn build_phonetic_skeleton(s: &str) -> Vec<char> {
    let mut skel = Vec::with_capacity(12);
    skel.extend(s.chars().filter_map(normalize_phonetic_consonant));
    skel
}

fn is_phonetic_skeleton_noise_precomputed(
    cand: &str,
    lit_skel: &[char],
    cand_skel: &mut Vec<char>,
    dp: &mut Vec<usize>,
) -> bool {
    if lit_skel.len() < 2 {
        return false;
    }
    cand_skel.clear();
    cand_skel.extend(cand.chars().filter_map(normalize_phonetic_consonant));
    if cand_skel.is_empty() || cand_skel.starts_with(lit_skel) {
        return false;
    }

    dp.clear();
    dp.extend(0..=cand_skel.len());
    for (i, &lc) in lit_skel.iter().enumerate() {
        let mut prev = dp[0];
        dp[0] = i + 1;
        for (j, &cc) in cand_skel.iter().enumerate() {
            let cur = dp[j + 1];
            dp[j + 1] = if lc == cc {
                prev
            } else {
                1 + prev.min(dp[j]).min(dp[j + 1])
            };
            prev = cur;
        }
    }
    let dist = dp[cand_skel.len()];
    let max_len = lit_skel.len().max(cand_skel.len());
    dist >= 2 && dist * 2 >= max_len
}

pub(crate) fn is_contextual_homophone_winner(
    raw: &str,
    context: &[&str],
    top: Option<&String>,
) -> bool {
    let Some(top_word) = top else {
        return false;
    };
    let mut probe = Vec::with_capacity(1);
    lekhani_core::phonetic::contextual_rules::apply_contextual_homophone_rules(
        raw,
        context,
        "",
        "",
        false,
        has_explicit_avro_intent(raw),
        &mut probe,
    );
    probe.first() == Some(top_word)
}

pub(crate) fn resolve_avro_candidates(
    raw: &str,
    context_words: &[&str],
    right_word: Option<&str>,
) -> (String, Vec<String>) {
    let (preedit, mut candidates) = transliterate_avro_with_context(raw, context_words);
    let lower = crate::avro_helpers::ascii_lower_cow(raw);
    let remembered_choice: Option<String> = {
        let db = crate::session::get_core_database();
        crate::phonetic_postprocess::lookup_preferred_candidate(
            &db,
            context_words.last().copied(),
            raw,
            &lower,
        )
    };
    let has_candidate_memory = remembered_choice.is_some();

    if !is_avro_special_fastpath(raw) && candidates.len() > 1 {
        // Preserve Project Anvaya WYSIWYG guarantee: when `transliterate_avro_with_context`
        // placed the user's literal familiar verb at Slot 0 and a Formal/Intimate shifted
        // verb at Slot 1, bidirectional LM reranking must not silently promote the shifted verb
        // into Slot 0 (which would cause Space to commit a word the user didn't type).
        let has_anvaya_pair = candidates.len() >= 2
            && lekhani_ai::AnvayaAgreementEngine::classify_verb_tier(&candidates[0])
                == lekhani_ai::VerbConjugationTier::Familiar
            && matches!(
                lekhani_ai::AnvayaAgreementEngine::classify_verb_tier(&candidates[1]),
                lekhani_ai::VerbConjugationTier::Formal | lekhani_ai::VerbConjugationTier::Intimate
            );
        if has_anvaya_pair {
            if candidates.len() > 3 {
                crate::phonetic_postprocess::apply_bidirectional_context_ranking(
                    context_words,
                    right_word,
                    &mut candidates[2..],
                );
            }
        } else {
            // Unified with LPS via phonetic_postprocess: runs whenever left OR right context exists.
            crate::phonetic_postprocess::apply_bidirectional_context_ranking(
                context_words,
                right_word,
                &mut candidates,
            );
        }

        let db = crate::session::get_core_database();
        let top_is_in_dict = candidates
            .first()
            .map(|w| db.is_exact_dictionary_word(w) || db.trie.contains_exact(w))
            .unwrap_or(false);
        let preedit_is_in_dict =
            db.is_exact_dictionary_word(&preedit) || db.trie.contains_exact(&preedit);
        let is_top_distant = !top_is_in_dict
            || is_top_truncated_or_distant(
                candidates.first(),
                &preedit,
                preedit_is_in_dict,
                top_is_in_dict,
            );
        let has_override_inflected = db.lookup_override_inflected(raw).is_some()
            || db.lookup_override_inflected(&lower).is_some();
        let is_oov_gibberish = !preedit_is_in_dict
            && !top_is_in_dict
            && !has_override_word(raw)
            && !has_override_inflected;

        // Single explicit PromotionAuthority ladder (highest wins):
        // ExplicitIntent / OOV-distant > LearnedMemory > ContextualOverride > CommonOverride > Heuristic
        use lekhani_core::phonetic::contextual_rules::PromotionAuthority;
        let is_contextual_rule_winner =
            crate::avro_helpers::apply_shared_contextual_homophone_winner_with_right(
                raw,
                context_words,
                right_word,
                has_explicit_avro_intent(raw),
                &mut candidates,
            );
        let mut authority = if is_contextual_rule_winner {
            PromotionAuthority::ContextualOverride
        } else {
            PromotionAuthority::None
        };

        if !authority.is_protected()
            && (has_explicit_avro_intent(raw)
                || (!has_override_inflected
                    && (is_oov_gibberish || (is_top_distant && !has_candidate_memory))))
        {
            if let Some(pos) = candidates.iter().position(|c| c == &preedit) {
                if pos != 0 {
                    let cand = candidates.remove(pos);
                    candidates.insert(0, cand);
                }
                if has_explicit_avro_intent(raw) {
                    authority = PromotionAuthority::ExplicitInflection;
                }
            }
        } else if !authority.is_protected() {
            if let Some(ref pref) = remembered_choice {
                if let Some(pos) = candidates.iter().position(|c| c == pref) {
                    let cand = candidates.remove(pos);
                    candidates.insert(0, cand);
                    authority = PromotionAuthority::ReadingContext;
                }
            } else {
                prioritize_common_or_override_candidate_with_context(
                    raw,
                    &mut candidates,
                    !context_words.is_empty(),
                );
                if has_override_inflected {
                    authority = PromotionAuthority::ExplicitInflection;
                }
            }
        }

        let is_acronym_or_tech = is_common_tech_acronym(raw) || raw == "NaN" || raw == "Infinity";
        let is_english_oov_codeswitch = !is_acronym_or_tech
            && !authority.is_protected()
            && raw.len() >= 4
            && raw.is_ascii()
            && raw.bytes().all(|b| b.is_ascii_alphabetic())
            && !has_explicit_avro_intent(raw)
            && !has_override_word(raw)
            && !has_override_word(&lower)
            && !has_override_inflected
            && lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(&lower).is_none()
            && crate::english::is_recognized_english_word(raw)
            && {
                let def_raw = get_avro_parser().convert(raw);
                let def_nfc_raw = if def_raw.contains('\u{09BC}') {
                    crate::probaho::nfc_normalize(&def_raw)
                } else {
                    def_raw
                };
                let def_raw_in_dict = db.is_exact_dictionary_word(&def_nfc_raw)
                    || db.trie.contains_exact(&def_nfc_raw);
                !def_raw_in_dict
                    && db.trie.find_prefix_entries(&def_nfc_raw, 1).is_empty()
                    && (!top_is_in_dict || candidates.first().is_some_and(|t| t != &def_nfc_raw))
            };
        if is_acronym_or_tech || is_english_oov_codeswitch {
            if let Some(pos) = candidates.iter().position(|c| c.eq_ignore_ascii_case(raw)) {
                let cand = candidates.remove(pos);
                candidates.insert(0, cand);
            } else if is_english_oov_codeswitch {
                candidates.insert(0, raw.to_string());
            }
        } else if let Some(pos) = candidates.iter().position(|c| c.eq_ignore_ascii_case(raw)) {
            // Keep English at Slot 1 (Rank 2) if it somehow landed at Slot 0
            if pos == 0 && candidates.len() > 1 {
                let cand = candidates.remove(0);
                candidates.insert(1, cand);
            }
        }

        if let Some(top_owned) = candidates.first().cloned() {
            let top = top_owned.as_str();
            let db = crate::session::get_core_database();
            let has_override = db.lookup_override_inflected(raw).is_some()
                || db.lookup_override_inflected(&lower).is_some();
            let is_explicit_common = has_override;

            let is_geminate = (lower.contains("cc")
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
                || lower.contains("gg"))
                && preedit.contains('্');

            let freq_preedit = db.get_frequency(&preedit);
            let freq_top = db.get_frequency(top);
            let is_archaic_preedit = freq_preedit == 0 && freq_top > 0;

            const STRONG_CONTEXT_LM_DELTA: f32 = 2.0;
            let has_strong_context_preference = {
                let scorer = crate::session::get_context_scorer();
                let prev1 = context_words.last().copied();
                let prev2 = if context_words.len() >= 2 {
                    Some(context_words[context_words.len() - 2])
                } else {
                    None
                };
                let lm_top = scorer.lm().score_candidate(prev2, prev1, top);
                let lm_pre = scorer.lm().score_candidate(prev2, prev1, &preedit);
                (lm_top - lm_pre) >= STRONG_CONTEXT_LM_DELTA
            };

            if !authority.is_protected()
                && !is_english_oov_codeswitch
                && !has_candidate_memory
                && !is_explicit_common
                && !has_override
                && (db.is_exact_dictionary_word(&preedit)
                    || db.trie.contains_exact(&preedit)
                    || is_geminate)
                && (!are_phonetically_compatible(&preedit, top)
                    || top.chars().count() > preedit.chars().count()
                    || ((is_geminate || !is_archaic_preedit)
                        && !has_strong_context_preference
                        && ((!is_geminate && !db.is_exact_dictionary_word(top))
                            || (is_geminate && !top.contains('্'))
                            || (is_geminate && top.contains('য') && !preedit.contains('য')))))
            {
                if let Some(pos) = candidates.iter().position(|c| c == &preedit) {
                    let cand = candidates.remove(pos);
                    candidates.insert(0, cand);
                }
            }

            if !has_override && !authority.is_protected() {
                let def_pure = get_avro_parser().convert(raw);
                let def_nfc = crate::probaho::nfc_normalize_cow(&def_pure);
                if let Some(pos) = candidates
                    .iter()
                    .position(|c| crate::probaho::nfc_normalize_cow(c) == def_nfc)
                {
                    let is_cch = raw.contains("cch") && def_nfc.contains("চ্ছ");
                    let is_geminate_hijacked = is_geminate
                        && top.contains('য')
                        && !def_nfc.contains('য')
                        && !db.is_exact_dictionary_word(top);
                    if (!are_phonetically_compatible(&def_nfc, top)
                        && db.is_exact_dictionary_word(&def_nfc))
                        || is_cch
                        || is_geminate_hijacked
                    {
                        let cand = candidates.remove(pos);
                        candidates.insert(0, cand);
                    }
                }
            }
        }

        if lower.contains("dd") && !lower.contains("dw") && !lower.contains("ddh") {
            if let Some(pos) = candidates.iter().position(|c| c.contains("দ্দ")) {
                if pos > 0
                    && candidates
                        .first()
                        .map(|s| s.contains("দ্ব"))
                        .unwrap_or(false)
                {
                    let cand = candidates.remove(pos);
                    candidates.insert(0, cand);
                }
            }
        }
    }

    let mut norm_candidates = Vec::with_capacity(candidates.len());
    for c in candidates {
        let n = crate::probaho::nfc_normalize_cow(&c);
        if !norm_candidates.iter().any(|x| x == n.as_ref()) {
            norm_candidates.push(match n {
                std::borrow::Cow::Borrowed(_) => c,
                std::borrow::Cow::Owned(o) => o,
            });
        }
    }

    {
        let db = crate::session::get_core_database();
        crate::phonetic_postprocess::finalize_smart_candidates(
            &db,
            false,
            false,
            &mut norm_candidates,
        );
    }

    let final_preedit = norm_candidates
        .first()
        .cloned()
        .unwrap_or_else(|| crate::probaho::nfc_normalize(&preedit));
    (final_preedit, norm_candidates)
}

pub(crate) struct AvroStrategy;

impl crate::layout::LayoutStrategy for AvroStrategy {
    fn process_key(
        &self,
        key: &str,
        state: &mut crate::session::SessionState,
    ) -> Result<crate::session::TypingResult, crate::error::LekhaniError> {
        state.composing_buffer.push_str(key);
        if state.pure_avro_mode {
            let (preedit, candidates) = resolve_classic_avro_candidates_with_privacy(
                &state.composing_buffer,
                state.is_private_field,
            );
            let len = unicode_segmentation::UnicodeSegmentation::graphemes(preedit.as_str(), true)
                .count() as u32;
            return Ok(crate::session::TypingResult {
                preedit,
                commit_text: None,
                candidates,
                cursor_position: len,
            });
        }
        let mut words_buf = [""; 16];
        let count = state.fill_context_words(&mut words_buf);
        let words = &words_buf[..count];
        let right_word = state.right_context.split_whitespace().next();

        let (preedit, candidates) =
            resolve_avro_candidates(&state.composing_buffer, words, right_word);
        let len = unicode_segmentation::UnicodeSegmentation::graphemes(preedit.as_str(), true)
            .count() as u32;
        Ok(crate::session::TypingResult {
            preedit,
            commit_text: None,
            candidates,
            cursor_position: len,
        })
    }

    fn resolve_space_commit(
        &self,
        raw: &str,
        state: &mut crate::session::SessionState,
        chosen_candidate: Option<&str>,
    ) -> String {
        let mut words_buf = [""; 16];
        let count = state.fill_context_words(&mut words_buf);
        let context_words = &words_buf[..count];

        if let Some(cand) = chosen_candidate {
            crate::probaho::nfc_normalize(cand)
        } else if state.pure_avro_mode {
            let parser = get_avro_parser();
            let def = parser.convert(raw);
            crate::probaho::nfc_normalize(&def)
        } else {
            let right_word = state.right_context.split_whitespace().next();
            let (preedit, candidates) = resolve_avro_candidates(raw, context_words, right_word);
            candidates.first().cloned().unwrap_or(preedit)
        }
    }

    fn regenerate_candidates(
        &self,
        state: &crate::session::SessionState,
        input: &str,
    ) -> Vec<String> {
        if state.pure_avro_mode {
            return resolve_classic_avro_candidates_with_privacy(input, state.is_private_field).1;
        }
        let mut words_buf = [""; 16];
        let count = state.fill_context_words(&mut words_buf);
        let words = &words_buf[..count];
        let right_word = state.right_context.split_whitespace().next();
        let (_, cands) = resolve_avro_candidates(input, words, right_word);
        cands
    }
}

/// Deterministic Avro Classic candidate builder:
/// keeps the literal Avro parse locked at Slot 0 (zero AI / zero autocorrect)
/// while populating Slots 1..5 with static dictionary alternatives & completions.
#[cfg_attr(not(test), allow(dead_code))]
pub(crate) fn resolve_classic_avro_candidates(raw: &str) -> (String, Vec<String>) {
    resolve_classic_avro_candidates_with_privacy(raw, false)
}

/// Privacy-aware Avro Classic candidate builder matching LPS Classic parity
/// (places verbatim Latin fallback at Slot 1 unless inside a private/incognito field).
pub(crate) fn resolve_classic_avro_candidates_with_privacy(
    raw: &str,
    is_private_field: bool,
) -> (String, Vec<String>) {
    let parser = get_avro_parser();
    let preedit = crate::probaho::nfc_normalize(&parser.convert(raw));
    let mut candidates = Vec::with_capacity(6);
    if preedit.is_empty() {
        return (preedit, candidates);
    }
    candidates.push(preedit.clone());

    let db = crate::session::get_core_database();
    let lower = raw.to_ascii_lowercase();
    let mut extras: Vec<(String, u32)> = Vec::with_capacity(8);
    let mut push_extra = |word: &str| {
        let norm = crate::probaho::nfc_normalize(word);
        if !norm.is_empty() && norm != preedit && !extras.iter().any(|(w, _)| w == &norm) {
            let freq = db.get_frequency(&norm);
            extras.push((norm, freq));
        }
    };

    if let Some(aliases) =
        lekhani_core::phonetic::PhoneticDatabase::lookup_common_phonetic_override(&lower)
    {
        for &alias in aliases {
            push_extra(alias);
        }
    }
    if let Some(ov) = db
        .lookup_override(raw)
        .or_else(|| db.lookup_override(&lower))
    {
        for (w, _) in ov.iter() {
            push_extra(w);
        }
    }
    if let Some(ov_inf) = db
        .lookup_override_inflected(raw)
        .or_else(|| db.lookup_override_inflected(&lower))
    {
        for (w, _) in ov_inf {
            push_extra(&w);
        }
    }
    if raw.len() >= 3 && raw.is_ascii() && !is_likely_gibberish_or_too_long(raw) {
        let primary_g =
            unicode_segmentation::UnicodeSegmentation::graphemes(preedit.as_str(), true).count();
        let max_ed = if primary_g >= 5 { 2 } else { 1 };
        for skel_w in db.lookup_skeleton(raw).take(6) {
            if lekhani_core::phonetic::ranking::grapheme_edit_distance(&preedit, skel_w) <= max_ed {
                push_extra(skel_w);
            }
        }
    }
    if raw.chars().count() >= 3 && !preedit.is_ascii() {
        for (word, _) in db.trie.find_prefix_entries(&preedit, 5) {
            push_extra(word);
        }
    }

    extras.sort_by_key(|a| std::cmp::Reverse(a.1));
    for (w, _) in extras.into_iter().take(5) {
        candidates.push(w);
    }
    if !is_private_field && !raw.is_empty() && !candidates.iter().any(|c| c == raw) {
        let insert_idx = candidates.len().min(1);
        candidates.insert(insert_idx, raw.to_string());
    }
    (preedit, candidates)
}

#[cfg(test)]
#[path = "avro_tests.rs"]
mod tests;

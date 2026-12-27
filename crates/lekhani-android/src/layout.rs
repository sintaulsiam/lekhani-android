use crate::error::LekhaniError;
use crate::session::{SessionState, TypingResult};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default, uniffi::Enum)]
pub enum LekhaniLayoutType {
    /// Ergonomic two-thumb flow layout (Vowels on left, Consonants on right)
    #[default]
    Probaho,
    /// Classic phonetic transliteration
    Avro,
    /// Lekhani Phonetic Standard v1.0
    LpsPhonetic,
    /// Official Bangladesh BBS fixed standard (National / জাতীয়)
    National,
    /// Popular phonetic fixed layout (Probhat / প্রভাত)
    Probhat,
    /// Google Gboard style Bengali fixed mapping
    Gboard,
    /// Standard English QWERTY
    English,
}

/// Strategy trait for keyboard layout engines.
pub(crate) trait LayoutStrategy: Send + Sync {
    /// Process an individual keystroke according to the layout's input rules.
    fn process_key(
        &self,
        key: &str,
        state: &mut SessionState,
    ) -> Result<TypingResult, LekhaniError>;

    /// Resolve the committed text upon spacebar press.
    fn resolve_space_commit(
        &self,
        raw: &str,
        state: &mut SessionState,
        chosen_candidate: Option<&str>,
    ) -> String;

    /// Regenerate suggestions for the candidate strip during editing or cursor movement.
    fn regenerate_candidates(&self, state: &SessionState, input: &str) -> Vec<String>;
}

static LPS_ENGINE: std::sync::OnceLock<lekhani_parser::lps::LpsEngine> = std::sync::OnceLock::new();

#[inline]
pub(crate) fn get_lps_engine() -> &'static lekhani_parser::lps::LpsEngine {
    LPS_ENGINE.get_or_init(lekhani_parser::lps::LpsEngine::new)
}

pub(crate) struct LpsStrategy;

fn lps_qwerty_neighbors(ch: char) -> &'static [char] {
    match ch.to_ascii_lowercase() {
        'a' => &['s', 'q', 'w', 'z'],
        'b' => &['v', 'g', 'h', 'n'],
        'c' => &['x', 'd', 'f', 'v'],
        'd' => &['s', 'e', 'r', 'f', 'c', 'x'],
        'e' => &['w', 's', 'd', 'r'],
        'f' => &['d', 'r', 't', 'g', 'v', 'c'],
        'g' => &['f', 't', 'y', 'h', 'b', 'v'],
        'h' => &['g', 'y', 'u', 'j', 'n', 'b'],
        'i' => &['u', 'j', 'k', 'o'],
        'j' => &['h', 'u', 'i', 'k', 'm', 'n'],
        'k' => &['j', 'i', 'o', 'l', 'm'],
        'l' => &['k', 'o', 'p'],
        'm' => &['n', 'j', 'k'],
        'n' => &['b', 'h', 'j', 'm'],
        'o' => &['i', 'k', 'l', 'p'],
        'p' => &['o', 'l'],
        'q' => &['w', 'a'],
        'r' => &['e', 'd', 'f', 't'],
        's' => &['a', 'w', 'e', 'd', 'x', 'z'],
        't' => &['r', 'f', 'g', 'y'],
        'u' => &['y', 'h', 'j', 'i'],
        'v' => &['c', 'f', 'g', 'b'],
        'w' => &['q', 'a', 's', 'e'],
        'x' => &['z', 's', 'd', 'c'],
        'y' => &['t', 'g', 'h', 'u'],
        'z' => &['a', 's', 'x'],
        _ => &[],
    }
}

#[inline]
fn push_unique_nfc(candidates: &mut Vec<String>, raw: &str) {
    let norm = crate::probaho::nfc_normalize(raw);
    if !norm.is_empty() && !candidates.contains(&norm) {
        candidates.push(norm);
    }
}

#[inline]
fn promote_unique_nfc(candidates: &mut Vec<String>, raw: &str) {
    let norm = crate::probaho::nfc_normalize(raw);
    if norm.is_empty() {
        return;
    }
    if let Some(pos) = candidates.iter().position(|c| c == &norm) {
        if pos == 0 {
            return;
        }
        candidates.remove(pos);
    }
    candidates.insert(0, norm);
}

#[inline]
fn lps_skeleton_shorthand(lower: &str) -> Option<&'static [&'static str]> {
    lekhani_core::phonetic::PhoneticDatabase::lookup_skeleton_shorthand(lower)
}

fn recover_lps_skeleton_candidates(
    input: &str,
    db: &lekhani_core::PhoneticDatabase,
    candidates: &mut Vec<String>,
) {
    let lower = input.to_ascii_lowercase();
    if let Some(words) = lps_skeleton_shorthand(&lower) {
        for &w in words {
            let norm = crate::probaho::nfc_normalize(w);
            if !candidates.contains(&norm) {
                candidates.push(norm);
            }
        }
        return;
    }

    // Dynamic consonant-skeleton recovery for 2..=6 consonant-only ASCII inputs (e.g. "ghr" -> "ঘর")
    let len = lower.len();
    let is_consonant_only = (2..=6).contains(&len)
        && lower.is_ascii()
        && lower
            .bytes()
            .all(|b| b.is_ascii_alphabetic() && !matches!(b, b'a' | b'e' | b'i' | b'o' | b'u'));
    if !is_consonant_only {
        return;
    }

    let engine = get_lps_engine();
    let mut recovered: Vec<(String, u32)> = Vec::with_capacity(4);
    for vowel in ['o', 'a', 'i', 'e', 'u'] {
        let mut expanded = String::with_capacity(len + 1);
        let mut chars = lower.chars();
        if let Some(first) = chars.next() {
            expanded.push(first);
            expanded.push(vowel);
            expanded.extend(chars);
        }
        let (parsed, _) = engine.parse(&expanded);
        for cand in parsed.into_iter().take(2) {
            let norm = crate::probaho::nfc_normalize(&cand.text);
            if (db.is_exact_dictionary_word(&norm) || db.trie.contains_exact(&norm))
                && !candidates.contains(&norm)
                && !recovered.iter().any(|(w, _)| w == &norm)
            {
                let freq = db.get_frequency(&norm);
                recovered.push((norm, freq));
            }
        }
    }
    recovered.sort_by_key(|a| std::cmp::Reverse(a.1));
    for (word, _) in recovered.into_iter().take(3) {
        candidates.push(word);
    }
}

pub(crate) use lekhani_parser::lps::lps_ortho_alts;

#[inline]
fn dedup_nfc_in_place(candidates: &mut Vec<String>) {
    let mut i = 0;
    while i < candidates.len() {
        let norm = crate::probaho::nfc_normalize(&candidates[i]);
        let is_dup = norm.is_empty() || candidates[..i].iter().any(|prev| prev == &norm);
        if is_dup {
            candidates.remove(i);
        } else {
            if candidates[i] != norm {
                candidates[i] = norm;
            }
            i += 1;
        }
    }
}

#[inline]
fn record_ortho_probe(
    s: String,
    db: &lekhani_core::PhoneticDatabase,
    candidates: &[String],
    hits: &mut Vec<(String, u32)>,
    one_flip_seeds: Option<&mut Vec<Vec<char>>>,
) {
    let norm = crate::probaho::nfc_normalize(&s);
    if db.is_exact_dictionary_word(&norm) || db.trie.contains_exact(&norm) {
        if !candidates.contains(&norm) && !hits.iter().any(|(w, _)| w == &norm) {
            let freq = db.get_frequency(&norm);
            hits.push((norm, freq));
        }
    } else if let Some(seeds) = one_flip_seeds {
        if seeds.len() < 24 {
            seeds.push(norm.chars().collect());
        }
    }
}

#[inline]
fn is_bengali_consonant(ch: char) -> bool {
    matches!(ch, '\u{0995}'..='\u{09B9}' | 'ড়' | 'ঢ়' | 'য়')
}

/// Fast zero-parse orthographic disambiguation against `db.trie`:
/// resolves `ি/ী`, `ু/ূ`, `ন/ণ`, `ত/ট/ৎ`, `থ/ঠ`, `দ/ড`, `শ/ষ/স`, `র/ড়`, `ৃ/্রি`, `ন্দ/ণ্ড`, and `ো` in microseconds.
fn recover_lps_orthographic_dict_hits(
    db: &lekhani_core::PhoneticDatabase,
    candidates: &mut Vec<String>,
    allow_two_flip: bool,
    is_classic: bool,
) -> Vec<String> {
    let mut hits: Vec<(String, u32)> = Vec::with_capacity(4);
    let mut inflected_hits: Vec<(String, u32)> = Vec::with_capacity(2);
    let mut one_flip_seeds: Vec<Vec<char>> = Vec::with_capacity(24);

    for base in candidates.iter().take(4) {
        if base.is_ascii() {
            continue;
        }
        if base.contains('ৃ') {
            // Probe replacing one 'ৃ' at a time first (e.g. অকৃতৃমরূপ -> অকৃত্রিমরূপ, not অক্রিত্রিমরূপ).
            let ri_chars: Vec<char> = base.chars().collect();
            let mut ri_count = 0usize;
            for (idx, &ch) in ri_chars.iter().enumerate() {
                if ch == 'ৃ' {
                    ri_count += 1;
                    let mut probe = Vec::with_capacity(ri_chars.len() + 2);
                    probe.extend_from_slice(&ri_chars[..idx]);
                    probe.push('্');
                    probe.push('র');
                    probe.push('ি');
                    probe.extend_from_slice(&ri_chars[idx + 1..]);
                    record_ortho_probe(
                        probe.iter().collect(),
                        db,
                        candidates,
                        &mut hits,
                        Some(&mut one_flip_seeds),
                    );
                }
            }
            if ri_count > 1 {
                record_ortho_probe(
                    base.replace('ৃ', "্রি"),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
        }
        if base.matches('ন').count() >= 2 {
            record_ortho_probe(
                base.replace('ন', "ণ"),
                db,
                candidates,
                &mut hits,
                Some(&mut one_flip_seeds),
            );
        }
        if base.contains('ঞ') {
            for cand in [
                base.replace('ঞ', "ন্য"),
                base.replace('ঞ', "ণ্য"),
                base.replacen('ঞ', "ণ্য", 1).replace('ঞ', "ন্য"),
            ] {
                record_ortho_probe(cand, db, candidates, &mut hits, Some(&mut one_flip_seeds));
            }
        }
        for (from, to) in [("ন্দ", "ণ্ড"), ("ন্ত", "ণ্ট"), ("ন্ধ", "ণ্ঠ")]
        {
            if base.contains(from) {
                record_ortho_probe(
                    base.replacen(from, to, 1),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
                let replaced_all = base.replace(from, to);
                if replaced_all != base.replacen(from, to, 1) {
                    record_ortho_probe(
                        replaced_all,
                        db,
                        candidates,
                        &mut hits,
                        Some(&mut one_flip_seeds),
                    );
                }
            }
        }
        if base.contains('খ') {
            record_ortho_probe(
                base.replacen('খ', "ক্ষ", 1),
                db,
                candidates,
                &mut hits,
                Some(&mut one_flip_seeds),
            );
        }
        if base.contains("ক্ষ") {
            record_ortho_probe(
                base.replacen("ক্ষ", "খ", 1),
                db,
                candidates,
                &mut hits,
                Some(&mut one_flip_seeds),
            );
        }
        let chars: Vec<char> = base.chars().collect();
        for (idx, &ch) in chars.iter().enumerate() {
            for &alt in lps_ortho_alts(ch) {
                let mut probe = chars.clone();
                probe[idx] = alt;
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
            // Probe inserting 'ঁ' after first-syllable vowel/kar (e.g. আকা -> আঁকা, কাদা -> কাঁদা, ধাধার -> ধাঁধার).
            if idx <= 2 && matches!(ch, 'া' | 'ে' | 'ো' | 'আ' | 'এ' | 'ও') && !chars.contains(&'ঁ')
            {
                let mut probe = Vec::with_capacity(chars.len() + 1);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('ঁ');
                probe.extend_from_slice(&chars[idx + 1..]);
                record_ortho_probe(probe.iter().collect(), db, candidates, &mut hits, None);
            }
            // Probe inserting 'ো' after a bare consonant followed by another consonant (e.g. অগ্নিগলক -> অগ্নিগোলক).
            if is_bengali_consonant(ch)
                && idx + 1 < chars.len()
                && is_bengali_consonant(chars[idx + 1])
            {
                let mut probe = Vec::with_capacity(chars.len() + 1);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('ো');
                probe.extend_from_slice(&chars[idx + 1..]);
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
            // Probe visarga ('ঃ') when 'হ' precedes a voiceless consonant (e.g. অতহপর -> অতঃপর).
            if ch == 'হ'
                && idx + 1 < chars.len()
                && matches!(chars[idx + 1], 'প' | 'ক' | 'ত' | 'স' | 'শ' | 'ছ')
            {
                let mut probe = chars.clone();
                probe[idx] = 'ঃ';
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
            // Probe inserting য-ফলা ('্য') after a consonant (e.g. বাপার -> ব্যাপার, ববহার -> ব্যবহার).
            if is_bengali_consonant(ch)
                && idx + 1 < chars.len()
                && (matches!(chars[idx + 1], 'া' | 'ে') || is_bengali_consonant(chars[idx + 1]))
            {
                let mut probe = Vec::with_capacity(chars.len() + 2);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('্');
                probe.push('য');
                probe.extend_from_slice(&chars[idx + 1..]);
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
                // Also probe replacing 'া' with '্য' (e.g. বাবহার -> ব্যবহার).
                if chars[idx + 1] == 'া' {
                    let mut probe_drop_aa = Vec::with_capacity(chars.len() + 1);
                    probe_drop_aa.extend_from_slice(&chars[..=idx]);
                    probe_drop_aa.push('্');
                    probe_drop_aa.push('য');
                    probe_drop_aa.extend_from_slice(&chars[idx + 2..]);
                    record_ortho_probe(
                        probe_drop_aa.iter().collect(),
                        db,
                        candidates,
                        &mut hits,
                        Some(&mut one_flip_seeds),
                    );
                }
            }
            // Probe word-final য-ফলা ('্য') after a bare consonant (e.g. অবশ -> অবশ্য).
            if is_bengali_consonant(ch) && idx + 1 == chars.len() {
                let mut probe = Vec::with_capacity(chars.len() + 2);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('্');
                probe.push('য');
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
            // Probe replacing word-final 'ো' with '্য' (e.g. অবশো -> অবশ্য).
            if is_bengali_consonant(ch) && idx + 2 == chars.len() && chars[idx + 1] == 'ো' {
                let mut probe = Vec::with_capacity(chars.len() + 1);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('্');
                probe.push('য');
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
            // Probe রেফ ('র্') when 'র' precedes a bare consonant (e.g. করম -> কর্ম).
            if ch == 'র' && idx + 1 < chars.len() && is_bengali_consonant(chars[idx + 1]) {
                let mut probe = Vec::with_capacity(chars.len() + 1);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('্');
                probe.extend_from_slice(&chars[idx + 1..]);
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
            // Probe র-ফলা ('্র') when a consonant precedes 'র' (e.g. পরথম -> প্রথম).
            if is_bengali_consonant(ch)
                && ch != 'র'
                && idx + 1 < chars.len()
                && chars[idx + 1] == 'র'
            {
                let mut probe = Vec::with_capacity(chars.len() + 1);
                probe.extend_from_slice(&chars[..=idx]);
                probe.push('্');
                probe.extend_from_slice(&chars[idx + 1..]);
                record_ortho_probe(
                    probe.iter().collect(),
                    db,
                    candidates,
                    &mut hits,
                    Some(&mut one_flip_seeds),
                );
            }
        }
    }

    // Inflected-word stem recovery when Slot 0 is not already a dictionary match (e.g. বাপারটা -> ব্যাপারটা).
    let top_is_dict_now = candidates.first().is_some_and(|c| {
        !c.is_ascii() && (db.is_exact_dictionary_word(c) || db.trie.contains_exact(c))
    });
    if !top_is_dict_now {
        const SUFFIXES: &[&str] = &[
            "গুলো",
            "গুলা",
            "দের",
            "টার",
            "টির",
            "টায়",
            "টিতে",
            "তে",
            "কে",
            "ের",
            "টা",
            "টি",
            "রা",
            "য়",
            "ে",
        ];
        let bases: Vec<String> = candidates
            .iter()
            .filter(|b| !b.is_ascii())
            .take(8)
            .cloned()
            .collect();
        for base in bases {
            for &suf in SUFFIXES {
                if let Some(stem) = base.strip_suffix(suf) {
                    if stem.chars().count() < 3 {
                        continue;
                    }
                    let stem_chars: Vec<char> = stem.chars().collect();
                    let mut check_stem = |probe_stem: String| {
                        if db.is_exact_dictionary_word(&probe_stem)
                            || db.trie.contains_exact(&probe_stem)
                        {
                            let inflected = format!("{probe_stem}{suf}");
                            if !candidates.contains(&inflected)
                                && !inflected_hits.iter().any(|(w, _)| w == &inflected)
                            {
                                inflected_hits.push((inflected, db.get_frequency(&probe_stem)));
                            }
                        }
                    };
                    if stem.contains('খ') {
                        check_stem(stem.replacen('খ', "ক্ষ", 1));
                    }
                    for (idx, &ch) in stem_chars.iter().enumerate() {
                        for &alt in lps_ortho_alts(ch) {
                            let mut probe = stem_chars.clone();
                            probe[idx] = alt;
                            check_stem(probe.iter().collect());
                        }
                        if is_bengali_consonant(ch)
                            && idx + 1 < stem_chars.len()
                            && (matches!(stem_chars[idx + 1], 'া' | 'ে')
                                || is_bengali_consonant(stem_chars[idx + 1]))
                        {
                            let mut probe = Vec::with_capacity(stem_chars.len() + 2);
                            probe.extend_from_slice(&stem_chars[..=idx]);
                            probe.push('্');
                            probe.push('য');
                            probe.extend_from_slice(&stem_chars[idx + 1..]);
                            check_stem(probe.iter().collect());
                        }
                        if is_bengali_consonant(ch)
                            && idx + 1 < stem_chars.len()
                            && is_bengali_consonant(stem_chars[idx + 1])
                        {
                            let mut probe = Vec::with_capacity(stem_chars.len() + 1);
                            probe.extend_from_slice(&stem_chars[..=idx]);
                            probe.push('ো');
                            probe.extend_from_slice(&stem_chars[idx + 1..]);
                            check_stem(probe.iter().collect());
                        }
                    }
                    if !inflected_hits.is_empty() {
                        break;
                    }
                }
            }
        }
    }

    // Bounded 2-flip pass when 1-flip found nothing (e.g. অংশগ্রহণ + কারী, অখণ্ডমণ্ডল).
    if allow_two_flip && hits.is_empty() {
        let max_seeds = if candidates.first().is_some_and(|c| c.chars().count() > 8) {
            6
        } else {
            8
        };
        for seed in one_flip_seeds.iter().take(max_seeds) {
            for (idx, &ch) in seed.iter().enumerate().rev().take(12) {
                for &alt in lps_ortho_alts(ch) {
                    let mut probe = seed.clone();
                    probe[idx] = alt;
                    record_ortho_probe(probe.iter().collect(), db, candidates, &mut hits, None);
                }
            }
        }
    }

    hits.sort_by_key(|a| std::cmp::Reverse(a.1));
    for (w, _) in hits.into_iter().take(3) {
        candidates.push(w);
    }
    let mut recovered_inflected: Vec<String> = Vec::with_capacity(2);
    if !inflected_hits.is_empty() {
        inflected_hits.sort_by_key(|a| std::cmp::Reverse(a.1));
        let top_is_dict = candidates
            .first()
            .is_some_and(|c| db.is_exact_dictionary_word(c) || db.trie.contains_exact(c));
        let insert_idx = if !is_classic && !top_is_dict {
            0
        } else {
            candidates.len().min(1)
        };
        for (offset, (w, _)) in inflected_hits.into_iter().take(2).enumerate() {
            recovered_inflected.push(w.clone());
            candidates.insert((insert_idx + offset).min(candidates.len()), w);
        }
    }
    recovered_inflected
}

/// Zero-parse trie-guided backtracking DFS for orthographic recovery.
/// Unlike fixed 1-flip/2-flip loops, pruning against `db.trie.has_prefix` finds
/// valid dictionary words with 3-6 simultaneous ambiguous characters (`ি/ী`, `ু/ূ`,
/// `ন/ণ`, `ত/ট/ৎ`, `থ/ঠ`, `দ/ড`, `ধ/ঢ`, `শ/ষ/স`, `র/ড়`, `জ/য`, `হ/ঃ`, `ৃ/্রি`,
/// `উ/ৌ`, `ঙ্গ/ংগ`, and missing `ো`-kar) in microseconds.
fn recover_lps_trie_ortho_hits(
    input_lower: &str,
    db: &lekhani_core::PhoneticDatabase,
    candidates: &mut Vec<String>,
) -> bool {
    let allow_okar = input_lower.contains('o');
    let allow_ou_kar = input_lower.contains("ou");
    const MAX_NODES: usize = 192;
    const MAX_FLIPS: u8 = 6;
    const MAX_HITS: usize = 4;

    struct DfsCtx<'a> {
        db: &'a lekhani_core::PhoneticDatabase,
        existing: &'a [String],
        hits: Vec<(String, u32, u8)>,
        nodes: usize,
        allow_okar: bool,
        allow_ou_kar: bool,
    }

    fn dfs(ctx: &mut DfsCtx<'_>, chars: &[char], idx: usize, flips: u8, buf: &mut String) {
        if ctx.nodes >= MAX_NODES || ctx.hits.len() >= MAX_HITS {
            return;
        }
        ctx.nodes += 1;
        if !buf.is_empty() && !ctx.db.trie.has_prefix(buf) {
            return;
        }
        if idx == chars.len() {
            if flips > 0
                && (ctx.db.is_exact_dictionary_word(buf) || ctx.db.trie.contains_exact(buf))
            {
                let norm = crate::probaho::nfc_normalize(buf);
                if !ctx.existing.contains(&norm) && !ctx.hits.iter().any(|(w, _, _)| w == &norm) {
                    let freq = ctx.db.get_frequency(&norm);
                    ctx.hits.push((norm, freq, flips));
                }
            }
            return;
        }

        let ch = chars[idx];
        let next = chars.get(idx + 1).copied();
        let after = chars.get(idx + 2).copied();
        let saved = buf.len();

        // 1. Original character (0 flip cost) — try first for lowest-cost matches.
        buf.push(ch);
        dfs(ctx, chars, idx + 1, flips, buf);
        // Optional 'ো' insertion after a bare consonant when input contains 'o'.
        if flips < MAX_FLIPS
            && ctx.allow_okar
            && is_bengali_consonant(ch)
            && !matches!(
                next,
                Some('া' | 'ি' | 'ী' | 'ু' | 'ূ' | 'ৃ' | 'ে' | 'ৈ' | 'ো' | 'ৌ' | '্')
            )
        {
            buf.push('ো');
            dfs(ctx, chars, idx + 1, flips + 1, buf);
        }
        buf.truncate(saved);

        if flips >= MAX_FLIPS || ctx.nodes >= MAX_NODES || ctx.hits.len() >= MAX_HITS {
            return;
        }

        // 2. Single-char orthographic siblings (ি/ী, ু/ূ, ন/ণ, ত/ট/ৎ, থ/ঠ, দ/ড, ধ/ঢ, শ/ষ/স, র/ড়, জ/য, ং/ঙ).
        for &alt in lps_ortho_alts(ch) {
            buf.push(alt);
            dfs(ctx, chars, idx + 1, flips + 1, buf);
            if flips + 1 < MAX_FLIPS
                && ctx.allow_okar
                && is_bengali_consonant(alt)
                && !matches!(
                    next,
                    Some('া' | 'ি' | 'ী' | 'ু' | 'ূ' | 'ৃ' | 'ে' | 'ৈ' | 'ো' | 'ৌ' | '্')
                )
            {
                buf.push('ো');
                dfs(ctx, chars, idx + 1, flips + 2, buf);
            }
            buf.truncate(saved);
        }

        // 3. Visarga 'ঃ' when 'হ' precedes a consonant (e.g. অতহপর -> অতঃপর, অন্তহগ্রথিত -> অন্তঃগ্রথিত) or ends a word (অধহ -> অধঃ).
        if ch == 'হ'
            && (next.is_none()
                || matches!(
                    next,
                    Some(
                        'প' | 'ক'
                            | 'ত'
                            | 'স'
                            | 'শ'
                            | 'ছ'
                            | 'গ'
                            | 'ন'
                            | 'ব'
                            | 'অ'
                            | 'ম'
                            | 'য'
                            | 'র'
                            | 'ল'
                            | '্'
                    )
                ))
        {
            // When 'হ' + '্' precedes 'ন'/'ব'/'গ' (e.g. অন্তহ্‌নাসারন্ধ্র -> অন্তঃনাসারন্ধ্র), skip the spurious hasanta.
            if next == Some('্') {
                buf.push('ঃ');
                dfs(ctx, chars, idx + 2, flips + 1, buf);
                buf.truncate(saved);
            } else {
                buf.push('ঃ');
                dfs(ctx, chars, idx + 1, flips + 1, buf);
                buf.truncate(saved);
            }
        }

        // 3b. Retroflex/geminate/cluster conjuncts missed in bare parses:
        // অদৃশত -> অদৃষ্ট, অতিসুক্‌ষম -> অতিসূক্ষ্ম, অনুচচ -> অনুচ্চ, অনুদঘাত -> অনুদ্ঘাত, অততরোল -> অট্টরোল.
        if matches!(ch, 'শ' | 'ষ' | 'স') && next == Some('ত') {
            buf.push_str("ষ্ট");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
            buf.push_str("স্ত");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if matches!(ch, 'শ' | 'ষ' | 'স') && next == Some('থ') {
            buf.push_str("ষ্ঠ");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'ষ' && next == Some('ম') {
            buf.push_str("ষ্ম");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'ষ' && next == Some('্') && after == Some('ম') {
            buf.push_str("ষ্ম");
            dfs(ctx, chars, idx + 3, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'চ' && next == Some('চ') {
            buf.push_str("চ্চ");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'দ' && next == Some('ঘ') {
            buf.push_str("দ্ঘ");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if matches!(ch, 'ত' | 'ট') && matches!(next, Some('ত' | 'ট')) {
            buf.push_str("ট্ট");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'ং' && next == Some('ক') {
            buf.push_str("ঙ্ক");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'ঙ' && next == Some('্') && after == Some('ক') {
            buf.push_str("ংক");
            dfs(ctx, chars, idx + 3, flips + 1, buf);
            buf.truncate(saved);
        }

        // 3c. '্য' + '্য' -> "্যয়" (e.g. অধ্য্যন -> অধ্যয়ন, অত্য্য -> অত্যয়).
        if ch == '্' && next == Some('য') && after == Some('্') && chars.get(idx + 3) == Some(&'য')
        {
            buf.push_str("্যয়");
            dfs(ctx, chars, idx + 4, flips + 1, buf);
            buf.truncate(saved);
        }

        // 3d. Word-initial 'অরি' -> 'অঋ' (e.g. অরিনি -> অঋণী, অরিনাত্মক -> অঋণাত্মক).
        if idx == 1 && ch == 'র' && next == Some('ি') && chars[0] == 'অ' {
            buf.push('ঋ');
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        }

        // 3e. 'কখ' / 'খহ' -> 'ক্ষ' (e.g. অকখরকে -> অক্ষরকে, অখহুন্ন -> অক্ষুণ্ণ).
        if (ch == 'ক' && next == Some('খ')) || (ch == 'খ' && next == Some('হ')) {
            buf.push_str("ক্ষ");
            dfs(ctx, chars, idx + 2, flips + 1, buf);
            buf.truncate(saved);
        }

        // 4. 'ৃ' -> "্রি" (e.g. অকৃতৃমরূপ -> অকৃত্রিমরূপ, অগ্নিহতৃ -> অগ্নিহোত্রী).
        if ch == 'ৃ' {
            buf.push_str("্রি");
            dfs(ctx, chars, idx + 1, flips + 1, buf);
            buf.truncate(saved);
            buf.push_str("্রী");
            dfs(ctx, chars, idx + 1, flips + 1, buf);
            buf.truncate(saved);
        }

        // 5. 'উ'/'ু' -> 'ৌ' when input contains "ou" (e.g. অক্ষউহিনি -> অক্ষৌহিণী, অগউরবর্ন -> অগৌরবর্ণ).
        if ctx.allow_ou_kar && matches!(ch, 'উ' | 'ু') {
            buf.push('ৌ');
            dfs(ctx, chars, idx + 1, flips + 1, buf);
            buf.truncate(saved);
        }

        // 6. 'ঙ্গ' -> 'ংগ' (e.g. অঙ্গসঙ্গথন -> অঙ্গসংগঠন).
        if ch == 'ঙ' && next == Some('্') && after == Some('গ') {
            buf.push_str("ংগ");
            dfs(ctx, chars, idx + 3, flips + 1, buf);
            buf.truncate(saved);
        }

        // 7. 'খ' -> 'ক্ষ' / 'ক্ষ' -> 'খ'.
        if ch == 'খ' {
            buf.push_str("ক্ষ");
            dfs(ctx, chars, idx + 1, flips + 1, buf);
            buf.truncate(saved);
        } else if ch == 'ক' && next == Some('্') && after == Some('ষ') {
            buf.push('খ');
            dfs(ctx, chars, idx + 3, flips + 1, buf);
            buf.truncate(saved);
        }
    }

    let mut ctx = DfsCtx {
        db,
        existing: candidates,
        hits: Vec::with_capacity(MAX_HITS),
        nodes: 0,
        allow_okar,
        allow_ou_kar,
    };

    for base in candidates.iter().take(2) {
        if base.is_ascii() {
            continue;
        }
        let chars: Vec<char> = base.chars().collect();
        if chars.len() < 3 || chars.len() > 24 {
            continue;
        }
        let mut buf = String::with_capacity(base.len() + 8);
        dfs(&mut ctx, &chars, 0, 0, &mut buf);
        if ctx.hits.len() >= MAX_HITS || ctx.nodes >= MAX_NODES {
            break;
        }
    }

    if ctx.hits.is_empty() {
        return false;
    }
    ctx.hits
        .sort_by(|a, b| b.1.cmp(&a.1).then_with(|| a.2.cmp(&b.2)));
    for (w, _, _) in ctx.hits.into_iter().take(3) {
        candidates.push(w);
    }
    true
}

/// Computes an 80-byte stack-allocated `RankFeatures` vector for an LPS candidate so LPS
/// shares the pretrained `rank_weights_v2.json` weights and online perceptron updates with Avro.
#[inline]
#[allow(clippy::too_many_arguments)]
pub(crate) fn compute_lps_rank_features(
    cand: &str,
    primary_text: &str,
    rule_cost: u32,
    is_dict: bool,
    freq: u32,
    lm_logp: f32,
    is_user_favored: bool,
    is_colloquial: bool,
    sentence_initial: bool,
) -> lekhani_core::phonetic::ranking::RankFeatures {
    let norm_freq = if freq > 0 {
        ((freq as f32).log2() / 16.0).clamp(0.0, 1.0)
    } else {
        0.0
    };
    let lm_norm = ((lm_logp + 6.0) / 6.0).clamp(0.0, 1.0);
    let dist = lekhani_core::phonetic::ranking::grapheme_edit_distance(primary_text, cand) as f32;
    let max_g = primary_text
        .chars()
        .count()
        .max(cand.chars().count())
        .max(1) as f32;
    let sim = (1.0 - dist / max_g).clamp(0.0, 1.0);
    let len_pen =
        -((cand.chars().count() as f32 - primary_text.chars().count() as f32).abs() / max_g);
    let is_exact = if is_dict && cand == primary_text && rule_cost == 0 {
        1.0
    } else {
        0.0
    };
    let source_w = if is_dict {
        0.85
    } else {
        (0.5 - (rule_cost as f32 * 0.1)).clamp(0.1, 0.5)
    };
    lekhani_core::phonetic::ranking::RankFeatures {
        is_in_dict: if is_dict { 1.0 } else { 0.0 },
        normalized_freq: norm_freq,
        is_high_freq: if freq >= 8000 { 1.0 } else { 0.0 },
        lm_score: lm_norm,
        is_exact_phonetic: is_exact,
        phonetic_similarity: sim,
        avro_native_anchor: if is_dict && rule_cost == 0 { 0.5 } else { 0.0 },
        length_penalty: len_pen,
        source_weight: source_w,
        user_favored: if is_user_favored { 1.0 } else { 0.0 },
        context_lm_score: lm_norm,
        is_colloquial: if is_colloquial { 1.0 } else { 0.0 },
        sentence_initial: if sentence_initial { 1.0 } else { 0.0 },
        ..lekhani_core::phonetic::ranking::RankFeatures::default()
    }
}

fn recover_lps_typo_candidates(
    input: &str,
    db: &lekhani_core::PhoneticDatabase,
    candidates: &mut Vec<String>,
) {
    let len = input.chars().count();
    if !(3..=10).contains(&len) || !input.is_ascii() {
        return;
    }
    let primary_has_hasanta = candidates.first().is_some_and(|c| c.contains('্'));
    let engine = get_lps_engine();
    let chars: Vec<char> = input.chars().collect();
    let mut recovered: Vec<(String, u32)> = Vec::with_capacity(4);
    let mut probes = 0usize;

    for idx in (0..len).rev().take(4) {
        for &nb in lps_qwerty_neighbors(chars[idx]) {
            if probes >= 12 || recovered.len() >= 3 {
                break;
            }
            probes += 1;
            let mut alt = chars.clone();
            alt[idx] = nb;
            let alt_str: String = alt.into_iter().collect();
            let (parsed, _) = engine.parse(&alt_str);
            for cand in parsed.into_iter().take(2) {
                let norm = crate::probaho::nfc_normalize(&cand.text);
                // Preserve user's explicit vowel separation ('o' between consonants):
                // never collapse an uncombined parse into a conjunct via typo recovery.
                if !primary_has_hasanta && norm.contains('্') {
                    continue;
                }
                if (db.is_exact_dictionary_word(&norm) || db.trie.contains_exact(&norm))
                    && !candidates.contains(&norm)
                    && !recovered.iter().any(|(w, _)| w == &norm)
                {
                    let freq = db.get_frequency(&norm);
                    recovered.push((norm, freq));
                }
            }
        }
    }

    recovered.sort_by_key(|a| std::cmp::Reverse(a.1));
    for (word, _) in recovered.into_iter().take(3) {
        candidates.push(word);
    }
}

fn append_lps_prefix_completions(
    input: &str,
    db: &lekhani_core::PhoneticDatabase,
    candidates: &mut Vec<String>,
    is_classic: bool,
) {
    if input.chars().count() < 4 || candidates.is_empty() {
        return;
    }
    let (stem_limit, entry_limit) = if is_classic { (2, 5) } else { (10, 10) };
    let mut completions: Vec<(String, u32)> = Vec::with_capacity(6);
    for stem in candidates.iter().take(stem_limit) {
        if stem.is_ascii() {
            continue;
        }
        for (word, freq) in crate::avro_helpers::cached_prefix_entries(db, stem, entry_limit) {
            let norm = crate::probaho::nfc_normalize_cow(&word);
            if !norm.is_empty()
                && !candidates.iter().any(|c| c == norm.as_ref())
                && !completions.iter().any(|(w, _)| w == norm.as_ref())
            {
                completions.push((norm.into_owned(), freq));
            }
        }
    }
    if completions.is_empty() {
        return;
    }
    completions.sort_by_key(|a| std::cmp::Reverse(a.1));
    // Insert dictionary prefix completions after the top phonetic candidate so exact-length
    // parses like "akram" -> "আকরাম" stay at Slot 0 while completions appear in Slots 1..3.
    let insert_idx = candidates
        .iter()
        .position(|c| !(db.is_exact_dictionary_word(c) || db.trie.contains_exact(c)))
        .unwrap_or(candidates.len())
        .clamp(1, 4)
        .min(candidates.len());
    for (offset, (word, _)) in completions.into_iter().take(3).enumerate() {
        candidates.insert(insert_idx + offset, word);
    }
}

/// Surfaces a `ো`-kar alternative in Slots 1..5 when the user typed `o` in LPS
/// (e.g. `koro` -> `কর` at Slot 0 + `করো` in Slots 1..5), preserving `o = অ` at Slot 0.
fn append_lps_okar_fallback(input: &str, candidates: &mut Vec<String>) {
    if !input.bytes().any(|b| b == b'o' || b == b'O') {
        return;
    }
    let Some(primary) = candidates.first().cloned() else {
        return;
    };
    if primary.is_empty() || primary.is_ascii() {
        return;
    }
    let chars: Vec<char> = primary.chars().collect();
    if input.ends_with('o') || input.ends_with('O') {
        if let Some(&last) = chars.last() {
            if is_bengali_consonant(last) {
                push_unique_nfc(candidates, &format!("{primary}ো"));
            }
        }
    } else if !candidates.iter().any(|c| c.contains('ো')) {
        for (idx, &ch) in chars.iter().enumerate() {
            let next_is_bare = idx + 1 < chars.len() && is_bengali_consonant(chars[idx + 1]);
            if is_bengali_consonant(ch) && next_is_bare {
                let mut out = String::with_capacity(primary.len() + 4);
                for (i, &c) in chars.iter().enumerate() {
                    out.push(c);
                    if i == idx {
                        out.push('ো');
                    }
                }
                push_unique_nfc(candidates, &out);
                break;
            }
        }
    }
}

pub(crate) use lekhani_parser::lps::expand_lps_shift_shortcuts;

pub(crate) fn resolve_lps_candidates(state: &SessionState, input: &str) -> Vec<String> {
    resolve_lps_candidates_detailed(state, input).0
}

/// Single-parse LPS resolver returning `(ranked_candidates, raw_lps_candidates)` so
/// `LpsStrategy::process_key()` populates `SessionState.lps_cache` without parsing twice.
pub(crate) fn resolve_lps_candidates_detailed(
    state: &SessionState,
    input: &str,
) -> (Vec<String>, Vec<lekhani_parser::lps::LpsCandidate>) {
    let is_classic = state.phonetic_mode == crate::session_types::PhoneticEngineMode::Classic;
    let has_explicit_operator = input.contains('-')
        || input.contains('`')
        || input.contains('\'')
        || input.contains('+')
        || input.contains('^')
        || input.contains('\\');
    let db = crate::session::get_core_database();
    let lower = crate::avro_helpers::ascii_lower_cow(input);

    // Shared Phonetic Pre-Stages (user autocorrect, @/# mentions, URLs/emails, digit units/numbers, bilingual clitics, repeated vowels).
    // Skip hyphenated bilingual clitics when the user explicitly escaped with '\\' or typed a short non-numeric split like "a-i".
    let is_digit_hyphen = input.contains('-')
        && input
            .chars()
            .any(|c| c.is_ascii_digit() || ('\u{09E6}'..='\u{09EF}').contains(&c));
    let skip_shared_for_split = input.contains('\\')
        || (!is_digit_hyphen
            && input.contains('-')
            && input.split('-').next().is_some_and(|s| s.len() < 3));
    if !skip_shared_for_split {
        if let Some((_primary, mut pre_cands)) =
            crate::avro::try_shared_phonetic_prestages(input, &lower, &db)
        {
            if state.is_private_field {
                pre_cands.retain(|c| c != input);
            }
            dedup_nfc_in_place(&mut pre_cands);
            return (pre_cands, Vec::new());
        }
    }

    let expanded_input = expand_lps_shift_shortcuts(input);
    let parse_input = expanded_input.as_ref();
    let has_shift_shortcut = matches!(expanded_input, std::borrow::Cow::Owned(_));
    let engine = get_lps_engine();
    let is_long_or_mash = !has_explicit_operator
        && input.is_ascii()
        && crate::avro::is_likely_gibberish_or_too_long(input);
    // Keep LPS parsing strictly O(N) on long gibberish/code buffers using the single-pass
    // deterministic rule converter (~0.04 ms/key in release vs ~3 ms for chunked beam parsing).
    if is_long_or_mash {
        let converted = crate::avro::get_avro_parser().convert(parse_input);
        let norm = crate::probaho::nfc_normalize(&converted);
        let mut cands = Vec::with_capacity(2);
        if !norm.is_empty() {
            cands.push(norm);
        }
        if !state.is_private_field && !input.is_empty() && !cands.iter().any(|c| c == input) {
            cands.push(input.to_string());
        }
        return (cands, Vec::new());
    }
    let (lps_cands, _) = engine.parse(parse_input);
    let mut candidates: Vec<String> = Vec::with_capacity(lps_cands.len().min(24) + 4);
    let mut rule_costs: Vec<(String, u32)> = Vec::with_capacity(lps_cands.len().min(24));
    for c in &lps_cands {
        let norm = crate::probaho::nfc_normalize(&c.text);
        if !norm.is_empty() && !candidates.contains(&norm) {
            candidates.push(norm.clone());
            rule_costs.push((norm, c.rule_cost));
        }
    }

    // Honor explicit LPS operators ('-', '`', '\'', '+', '^', '\\'), active chip-built buffers
    // (`lps_buffer_from_chip`), or Classic Shift shortcuts: lock Slot 0 to the deterministic parse
    // so AI/dictionary/fuzzy stages never revert a letter the user explicitly picked via chip.
    if has_explicit_operator || state.lps_buffer_from_chip || (is_classic && has_shift_shortcut) {
        if candidates.len() > 6 {
            candidates.truncate(6);
        }
        let hide_synthetic_exact = state.lps_buffer_from_chip;
        if !hide_synthetic_exact
            && !state.is_private_field
            && !candidates.iter().any(|c| c == input)
        {
            let insert_idx = candidates.len().min(1);
            candidates.insert(insert_idx, input.to_string());
        }
        // In Smart mode, keep Slot 0 strictly locked to the deterministic parse while still
        // surfacing helpful dictionary prefix completions (e.g. কাণ -> কাণ্ড) in trailing slots.
        if !is_classic && !state.is_private_field {
            if let Some(primary) = candidates.first().cloned() {
                if !primary.is_empty() && !primary.is_ascii() {
                    let mut completions: Vec<(String, u32)> = Vec::with_capacity(8);
                    for (word, freq) in db.trie.find_prefix_entries(&primary, 4) {
                        let norm = crate::probaho::nfc_normalize(word);
                        if !norm.is_empty()
                            && !candidates.iter().any(|c| c == &norm)
                            && !completions.iter().any(|(w, _)| w == &norm)
                        {
                            completions.push((norm, freq));
                        }
                    }
                    if primary.chars().last().is_some_and(is_bengali_consonant) {
                        let conj_prefix = format!("{primary}্");
                        for (word, freq) in db.trie.find_prefix_entries(&conj_prefix, 4) {
                            let norm = crate::probaho::nfc_normalize(word);
                            if !norm.is_empty()
                                && !candidates.iter().any(|c| c == &norm)
                                && !completions.iter().any(|(w, _)| w == &norm)
                            {
                                completions.push((norm, freq));
                            }
                        }
                    }
                    completions.sort_by_key(|a| std::cmp::Reverse(a.1));
                    for (word, _) in completions.into_iter().take(4) {
                        candidates.push(word);
                    }
                }
            }
        }
        return (candidates, lps_cands);
    }

    if let Some(aliases) =
        lekhani_core::phonetic::PhoneticDatabase::lookup_common_phonetic_override(&lower)
    {
        for &alias in aliases.iter().rev() {
            promote_unique_nfc(&mut candidates, alias);
        }
    }
    let autocorrect_hit = db
        .autocorrect
        .get(input)
        .or_else(|| db.autocorrect.get(lower.as_ref()))
        .map(|s| crate::probaho::nfc_normalize(s));
    if let Some(ref ac) = autocorrect_hit {
        promote_unique_nfc(&mut candidates, ac);
    }
    let mut override_top: Option<String> = None;
    let mut record_ov = |w: &str| {
        let norm = crate::probaho::nfc_normalize(w);
        if override_top.is_none() && !norm.is_empty() {
            override_top = Some(norm.clone());
        }
        push_unique_nfc(&mut candidates, &norm);
    };
    if let Some(ov) = db
        .lookup_override(input)
        .or_else(|| db.lookup_override(&lower))
    {
        for (w, _) in ov.iter() {
            record_ov(w);
        }
    }
    if let Some(ov) = db
        .lookup_override_inflected(input)
        .or_else(|| db.lookup_override_inflected(&lower))
    {
        for (w, _) in ov {
            record_ov(&w);
        }
    }

    // Curated texting skeletons (e.g. "kmn" -> "কেমন", "tmi" -> "তুমি") run unconditionally
    // so rare homographs like "তমি" never block "তুমি".
    if let Some(shorthands) = lps_skeleton_shorthand(&lower) {
        for &w in shorthands.iter().rev() {
            promote_unique_nfc(&mut candidates, w);
        }
    }

    // O(1) Phonetic Skeleton Dictionary Lookup (from lekhani-core PhoneticDatabase)
    let mut has_dict_hit = candidates
        .iter()
        .any(|c| db.is_exact_dictionary_word(c) || db.trie.contains_exact(c));
    let top_dict_freq = candidates
        .first()
        .filter(|c| db.is_exact_dictionary_word(c) || db.trie.contains_exact(c))
        .map(|c| db.get_frequency(c))
        .unwrap_or(0);
    let has_strong_dict_hit = has_dict_hit && top_dict_freq >= 500;
    let skip_heavy_recovery =
        input.is_ascii() && crate::avro::is_likely_gibberish_or_too_long(input);
    let skip_heavy_or_dead = skip_heavy_recovery;
    if !has_dict_hit && !skip_heavy_or_dead && input.len() >= 4 && input.is_ascii() {
        if let Some(primary) = candidates.first().cloned() {
            let primary_g =
                unicode_segmentation::UnicodeSegmentation::graphemes(primary.as_str(), true)
                    .count();
            let max_ed = if primary_g >= 5 { 2 } else { 1 };
            for skel_w in db.lookup_skeleton(input).take(6) {
                if lekhani_core::phonetic::ranking::grapheme_edit_distance(&primary, skel_w)
                    <= max_ed
                {
                    push_unique_nfc(&mut candidates, skel_w);
                    has_dict_hit = true;
                }
            }
        }
    }
    let mut recovered_inflected: Vec<String> = Vec::new();
    let mut pragyan_scores: Vec<(String, f64)> = Vec::new();
    let mut pragyan_top_score: f64 = f64::NEG_INFINITY;
    let is_english_word_fast = !is_classic
        && !has_dict_hit
        && override_top.is_none()
        && input.len() >= 5
        && input.is_ascii()
        && input.bytes().all(|b| b.is_ascii_alphabetic())
        && crate::english::is_recognized_english_word(input);
    if crate::avro::common_phonetic_override(&lower).is_none()
        && !skip_heavy_or_dead
        && !is_english_word_fast
    {
        let char_len = input.chars().count();
        // Fast path: match Avro's skip_pragyan_fastpath when Slot 0 is already a very common
        // exact dictionary word (freq >= 2000), saving ortho probes on ~80% of daily words.
        if char_len <= 16 && top_dict_freq < 2000 {
            recovered_inflected = recover_lps_orthographic_dict_hits(
                &db,
                &mut candidates,
                !is_classic && !has_strong_dict_hit,
                is_classic,
            );
        }
        if !is_classic {
            let mut has_ortho_hit = candidates
                .iter()
                .any(|c| db.is_exact_dictionary_word(c) || db.trie.contains_exact(c));
            // Bounded trie-guided multi-flip DFS when 1/2-flip ortho recovery missed (handles
            // 3-6 simultaneous ambiguous chars in long Bengali compounds in microseconds).
            if !has_dict_hit
                && !has_ortho_hit
                && char_len <= 16
                && recover_lps_trie_ortho_hits(&lower, &db, &mut candidates)
            {
                has_ortho_hit = true;
            }
            // Pragyan Order-4 Joint Unit LM beam decoder (shared with Avro, zero duplicate RAM):
            // recovers real-world Banglish/human spellings that deterministic + ortho DFS miss.
            if !has_strong_dict_hit && (3..=16).contains(&input.len()) && input.is_ascii() {
                let sugg_opt = if crate::session::is_phonetic_warming() {
                    crate::session::try_get_phonetic_suggestion()
                } else {
                    Some(crate::session::get_phonetic_suggestion())
                };
                if let Some(Ok(sugg)) = sugg_opt.map(|m| m.try_lock()) {
                    let p_cands = sugg.predict_pragyan_candidates(&lower, 6);
                    for (pw, ps) in p_cands {
                        let norm = crate::probaho::nfc_normalize(&pw);
                        if norm.is_empty()
                            || matches!(
                                norm.chars().next(),
                                Some('\u{09BE}'..='\u{09CC}' | '\u{09CD}' | '\u{09D7}')
                            )
                        {
                            continue;
                        }
                        let pw_in_dict =
                            db.is_exact_dictionary_word(&norm) || db.trie.contains_exact(&norm);
                        if pw_in_dict || (!has_dict_hit && !has_ortho_hit) {
                            if ps > pragyan_top_score {
                                pragyan_top_score = ps;
                            }
                            pragyan_scores.push((norm.clone(), ps));
                            push_unique_nfc(&mut candidates, &norm);
                            if pw_in_dict {
                                has_ortho_hit = true;
                            }
                        }
                    }
                }
            }
            if !has_dict_hit && !has_ortho_hit {
                let char_len = input.chars().count();
                let has_prefix = char_len >= 4
                    && candidates
                        .iter()
                        .take(4)
                        .any(|s| !s.is_ascii() && !db.trie.find_prefix_entries(s, 1).is_empty());
                if !has_prefix {
                    // Reuse the already-loaded INT8 Seq2Seq transducer for OOV/colloquial fallback.
                    if (3..=10).contains(&char_len) && input.is_ascii() {
                        let ref_primary = candidates.first().cloned().unwrap_or_default();
                        let sugg_opt = if crate::session::is_phonetic_warming() {
                            crate::session::try_get_phonetic_suggestion()
                        } else {
                            Some(crate::session::get_phonetic_suggestion())
                        };
                        if let Some(Ok(mut sugg)) = sugg_opt.map(|m| m.try_lock()) {
                            for s2s_w in sugg.predict_seq2seq_oov(&lower, &ref_primary, 2) {
                                if !matches!(
                                    s2s_w.chars().next(),
                                    Some('\u{09BE}'..='\u{09CC}' | '\u{09CD}' | '\u{09D7}')
                                ) {
                                    push_unique_nfc(&mut candidates, &s2s_w);
                                }
                            }
                        }
                    }
                    if (5..=11).contains(&char_len) {
                        let primary_has_hasanta =
                            candidates.first().is_some_and(|c| c.contains('্'));
                        if let Some((_morph_top, morph_cands)) =
                            crate::avro::resolve_generative_morphology(input)
                        {
                            for mc in morph_cands.into_iter().take(3) {
                                let norm = crate::probaho::nfc_normalize(&mc);
                                if !norm.is_empty()
                                    && !norm.is_ascii()
                                    && (primary_has_hasanta || !norm.contains('্'))
                                    && !candidates.contains(&norm)
                                {
                                    candidates.push(norm);
                                }
                            }
                        }
                    }
                    recover_lps_skeleton_candidates(input, &db, &mut candidates);
                    recover_lps_typo_candidates(input, &db, &mut candidates);
                    // Merged casual phrase segmentation fallback (e.g. "thikase" / "thikache" -> "ঠিক আছে"),
                    // gated behind !has_prefix so in-flight dictionary prefixes never pay segmentation cost.
                    if input.len() >= 6
                        && !candidates.iter().any(|c| db.is_exact_dictionary_word(c))
                    {
                        let segmented =
                            lekhani_core::phonetic::segmenter::segment_concatenated_token(
                                &lower,
                                &db,
                                |s| {
                                    engine
                                        .convert_to_strings(s)
                                        .into_iter()
                                        .next()
                                        .unwrap_or_default()
                                },
                            );
                        for seg in segmented.into_iter().take(2) {
                            push_unique_nfc(&mut candidates, &seg.text);
                        }
                    }
                }
            }
        }
    }

    // Banglish colloquial s -> ছ verb endings (e.g. "bolsi" -> "বলছি", "parsi" -> "পারছি")
    // Run even when formal/homograph dict hits exist (e.g. বলসি/পার্সি).
    let mut colloquial_ch_verb: Option<String> = None;
    if !skip_heavy_or_dead && !is_english_word_fast {
        for (suf, bn_suf) in [("si", "ছি"), ("so", "ছো"), ("se", "ছে")] {
            if let Some(stem) = lower.strip_suffix(suf) {
                if lekhani_parser::lps::is_colloquial_ch_verb_stem(stem) {
                    for sc in engine.convert_to_strings(stem).into_iter().take(2) {
                        let probe = format!("{}{}", crate::probaho::nfc_normalize(&sc), bn_suf);
                        if db.is_exact_dictionary_word(&probe) || db.trie.contains_exact(&probe) {
                            colloquial_ch_verb = Some(probe.clone());
                            promote_unique_nfc(&mut candidates, &probe);
                            break;
                        }
                    }
                }
            }
        }
    }

    // 2..=4 letter vowelless English acronym initialisms (e.g. "tvc" -> "টিভিসি")
    if (2..=4).contains(&lower.len())
        && lower
            .bytes()
            .all(|b| b.is_ascii_alphabetic() && !matches!(b, b'a' | b'e' | b'i' | b'o' | b'u'))
        && lps_skeleton_shorthand(&lower).is_none()
    {
        let mut acronym = String::with_capacity(lower.len() * 6);
        let mut ok = true;
        for b in lower.bytes() {
            let syl = match b {
                b'b' => "বি",
                b'c' => "সি",
                b'd' => "ডি",
                b'f' => "এফ",
                b'g' => "জি",
                b'h' => "এইচ",
                b'j' => "জে",
                b'k' => "কে",
                b'l' => "এল",
                b'm' => "এম",
                b'n' => "এন",
                b'p' => "পি",
                b'q' => "কিউ",
                b'r' => "আর",
                b's' => "এস",
                b't' => "টি",
                b'v' => "ভি",
                b'w' => "ডব্লিউ",
                b'x' => "এক্স",
                b'y' => "ওয়াই",
                b'z' => "জেড",
                _ => {
                    ok = false;
                    break;
                }
            };
            acronym.push_str(syl);
        }
        if ok && !acronym.is_empty() {
            push_unique_nfc(&mut candidates, &acronym);
        }
    }

    // Trailing '-o' clitic/colloquial -bo expansion (e.g. "khelaro" -> "খেলারও", "jabo" -> "যাবো")
    if !skip_heavy_or_dead && lower.len() >= 4 && lower.ends_with('o') && !lower.ends_with("oo") {
        let stem = &lower[..lower.len() - 1];
        for sc in engine.convert_to_strings(stem).into_iter().take(2) {
            let norm_stem = crate::probaho::nfc_normalize(&sc);
            if db.is_exact_dictionary_word(&norm_stem) || db.trie.contains_exact(&norm_stem) {
                if lower.ends_with("bo") && norm_stem.ends_with('ব') {
                    let bo_form = format!("{}ো", norm_stem);
                    push_unique_nfc(&mut candidates, &bo_form);
                } else if norm_stem.ends_with('র') {
                    let o_clitic = format!("{}ও", norm_stem);
                    push_unique_nfc(&mut candidates, &o_clitic);
                }
                break;
            }
        }
    }

    if candidates.len() > 1 {
        let alias_match = crate::avro::common_phonetic_override(&lower);
        let shorthand_top = lps_skeleton_shorthand(&lower)
            .and_then(|s| s.first().copied())
            .map(crate::probaho::nfc_normalize);
        let prefers_trailing_bo =
            lower.len() >= 4 && lower.ends_with("bo") && !lower.ends_with("boo");
        let has_geminate_pair = lower.as_bytes().windows(2).any(|w| {
            w[0] == w[1]
                && matches!(
                    w[0],
                    b'k' | b'g'
                        | b'c'
                        | b'j'
                        | b't'
                        | b'd'
                        | b'n'
                        | b'p'
                        | b'b'
                        | b'm'
                        | b'r'
                        | b'l'
                        | b's'
                )
        });
        let has_split_geminate_o = |cand: &str| -> bool {
            if !has_geminate_pair {
                return false;
            }
            let chars: Vec<char> = cand.chars().collect();
            chars.windows(3).any(|w| w[1] == 'ো' && w[0] == w[2])
        };
        let rule_cost_of = |cand: &str| -> i64 {
            rule_costs
                .iter()
                .find(|(t, _)| t == cand)
                .map(|(_, c)| *c as i64)
                .unwrap_or(2)
        };
        let weights = db
            .learner
            .read()
            .map(|l| l.rank_weights)
            .unwrap_or_default();
        let primary_ref = candidates.first().cloned().unwrap_or_default();
        let mut words_buf_rank = [""; 16];
        let ctx_count_rank = state.fill_context_words(&mut words_buf_rank);
        let prev1_rank = if ctx_count_rank > 0 {
            Some(words_buf_rank[ctx_count_rank - 1])
        } else {
            None
        };
        let prev2_rank = if ctx_count_rank >= 2 {
            Some(words_buf_rank[ctx_count_rank - 2])
        } else {
            None
        };
        let sentence_initial = ctx_count_rank == 0
            || prev1_rank.is_some_and(|w| w.ends_with('।') || w.ends_with('?') || w.ends_with('!'));
        let scorer_ref = if !is_classic && ctx_count_rank > 0 {
            Some(crate::session::get_context_scorer())
        } else {
            None
        };
        // Precompute sort keys once per candidate (zero redundant DB/LM/edit-distance calls inside sort_by).
        let start_idx = if is_classic { 1 } else { 0 };
        type LpsSortKey = (bool, bool, bool, i64, bool);
        let mut keyed: Vec<(String, LpsSortKey)> =
            Vec::with_capacity(candidates.len().saturating_sub(start_idx));
        for cand in candidates.drain(start_idx..) {
            let is_alias = alias_match == Some(cand.as_str())
                || autocorrect_hit.as_deref() == Some(cand.as_str())
                || override_top.as_deref() == Some(cand.as_str())
                || colloquial_ch_verb.as_deref() == Some(cand.as_str())
                || shorthand_top.as_deref() == Some(cand.as_str());
            let is_dict = db.is_exact_dictionary_word(&cand)
                || db.trie.contains_exact(&cand)
                || recovered_inflected.iter().any(|r| r == &cand);
            let is_bo = prefers_trailing_bo
                && cand.ends_with("বো")
                && (is_dict
                    || cand.strip_suffix('ো').is_some_and(|st| {
                        db.is_exact_dictionary_word(st) || db.trie.contains_exact(st)
                    }));
            let is_spurious_o = !is_dict && has_split_geminate_o(&cand);
            let cost = rule_cost_of(&cand).max(0) as u32;
            let freq = if is_dict { db.get_frequency(&cand) } else { 0 };
            let lm_logp = scorer_ref
                .as_ref()
                .map(|s| s.lm().score_candidate(prev2_rank, prev1_rank, &cand))
                .unwrap_or(0.0);
            let pragyan_bonus = if pragyan_top_score.is_finite() {
                pragyan_scores
                    .iter()
                    .find(|(w, _)| w == &cand)
                    .map(|(_, ps)| {
                        let delta = (*ps - pragyan_top_score).clamp(-6.0, 0.0);
                        // Give strong preference to the top Pragyan Order-4 beam hypothesis
                        // while letting exact dict frequency break near-ties.
                        (1200.0 + delta * 200.0).max(0.0) as i64
                    })
                    .unwrap_or(0)
            } else {
                0
            };
            let bogus_cb_penalty =
                if cand.contains('ঁ') && !input.contains('^') && !db.trie.contains_exact(&cand) {
                    160i64
                } else {
                    0i64
                };
            let score = if is_dict {
                let is_colloq = colloquial_ch_verb.as_deref() == Some(cand.as_str());
                let feat = compute_lps_rank_features(
                    &cand,
                    &primary_ref,
                    cost,
                    true,
                    freq,
                    lm_logp,
                    false,
                    is_colloq,
                    sentence_initial,
                );
                // Base dict frequency + Pragyan beam score dominate; RankWeights + LM break ties.
                (freq as i64) * 2 + pragyan_bonus * 4 + (weights.compute_score(&feat) as i64 / 4)
                    - (cost as i64 * 40)
                    - bogus_cb_penalty
            } else {
                pragyan_bonus - (cost as i64 * 40) - bogus_cb_penalty
            };
            keyed.push((cand, (is_alias, is_bo, is_dict, score, !is_spurious_o)));
        }
        keyed.sort_by(|(_, ka), (_, kb)| {
            kb.0.cmp(&ka.0)
                .then_with(|| kb.1.cmp(&ka.1))
                .then_with(|| kb.2.cmp(&ka.2))
                .then_with(|| kb.3.cmp(&ka.3))
                .then_with(|| kb.4.cmp(&ka.4))
        });
        for (cand, _) in keyed {
            candidates.push(cand);
        }
    }

    // Contextual homophone rules + Anvaya honorific concordance + Bidirectional Pragyan AI
    // Run on exact-length candidates BEFORE prefix completions so longer completions
    // never outrank shorter exact-length homophones (e.g. ভাসা vs ভাষাবিদ).
    if !is_classic && !candidates.is_empty() {
        let mut words_buf = [""; 16];
        let count = state.fill_context_words(&mut words_buf);
        let context_words = &words_buf[..count];
        let right_word = state.right_context.split_whitespace().next();

        // Anvaya honorific verb concordance parity with Avro (e.g. আপনি + koren/koro -> করবেন/করুন).
        if count > 0 {
            let anvaya_state = lekhani_ai::AnvayaAgreementEngine::extract_state(context_words);
            if let Some(concordant) = lekhani_ai::AnvayaAgreementEngine::synthesize_concordant_verb(
                &lower,
                anvaya_state.honorific_tier,
            ) {
                let norm_conc = crate::probaho::nfc_normalize(concordant);
                let introduced_untyped_continuous = (norm_conc.ends_with("রছো")
                    || norm_conc.ends_with("রছেন"))
                    && !lower.contains("ch");
                if !introduced_untyped_continuous
                    && (db.is_exact_dictionary_word(&norm_conc)
                        || db.trie.contains_exact(&norm_conc))
                {
                    promote_unique_nfc(&mut candidates, &norm_conc);
                }
            }
        }

        if count > 0 || right_word.is_some() {
            crate::avro_helpers::apply_shared_contextual_homophone_winner_with_right(
                input,
                context_words,
                right_word,
                false,
                &mut candidates,
            );
        }

        crate::phonetic_postprocess::apply_bidirectional_context_ranking(
            context_words,
            right_word,
            &mut candidates,
        );
    }

    // Prefix completions append after exact-length parses & homophones.
    if !state.is_private_field {
        append_lps_okar_fallback(input, &mut candidates);
        append_lps_prefix_completions(input, &db, &mut candidates, is_classic);
    }

    // Apply user learner memory (unless private/incognito field)
    // Prefer context-scoped bigram memory `(prev_word, input)` before global fallback.
    if !state.is_private_field {
        let prev_word = state.surrounding_context.split_whitespace().last();
        if let Some(choice) =
            crate::phonetic_postprocess::lookup_preferred_candidate(&db, prev_word, input, &lower)
        {
            if is_classic {
                push_unique_nfc(&mut candidates, &choice);
            } else {
                promote_unique_nfc(&mut candidates, &choice);
            }
        }
    }

    dedup_nfc_in_place(&mut candidates);
    crate::avro_helpers::prune_unreduced_duplicate_noise(&db, &mut candidates);
    // Generalized hygiene: when a verified trie word is already present (e.g. দিচ্ছি, যাচ্ছি,
    // সত্য, ছোট্ট, চিত্ত, কুত্তা, বৃত্ত, আব্বা, ডাব্বা), drop non-trie stemmer/beam artifacts
    // containing unjoined doubled consonant pairs (e.g. দিছছি, যাচছি, সততো, চোটতো, অববা, দাববা).
    if candidates.len() > 1 && candidates.iter().any(|c| db.trie.contains_exact(c)) {
        let first = candidates[0].clone();
        candidates.retain(|c| {
            c == &first
                || c.is_ascii()
                || db.trie.contains_exact(c)
                || !lekhani_parser::lps::has_unjoined_double_consonant(c)
        });
    }
    // Canonical Unicode guard (AGENTS.md): drop any candidate starting with a dependent
    // Bengali vowel sign (kar) or hasanta (e.g. broken dotted-circle `◌ালামৈন` from neural/OOV).
    candidates.retain(|c| {
        !matches!(
            c.chars().next(),
            Some('\u{09BE}'..='\u{09CC}' | '\u{09CD}' | '\u{09D7}')
        )
    });
    // Keep the literal deterministic parse reachable in Slot 1 whenever Smart mode
    // rewrites the word into a shorter vowel-dropped form (e.g. `kalamai` -> `কলমায়` vs `কালামাই`).
    if !is_classic && !has_explicit_operator && !state.lps_buffer_from_chip {
        let classic_raw = crate::avro::get_avro_parser().convert(parse_input);
        let classic_norm = crate::probaho::nfc_normalize(&classic_raw);
        let top_kars = candidates
            .first()
            .map(|t| {
                t.chars()
                    .filter(|c| matches!(c, '\u{09BE}'..='\u{09CC}'))
                    .count()
            })
            .unwrap_or(0);
        let classic_kars = classic_norm
            .chars()
            .filter(|c| matches!(c, '\u{09BE}'..='\u{09CC}'))
            .count();
        if !classic_norm.is_empty()
            && !classic_norm.is_ascii()
            && classic_kars > top_kars
            && !lekhani_parser::lps::has_unjoined_double_consonant(&classic_norm)
            && !matches!(
                classic_norm.chars().next(),
                Some('\u{09BE}'..='\u{09CC}' | '\u{09CD}' | '\u{09D7}')
            )
            && !candidates.iter().any(|c| c == &classic_norm)
        {
            let insert_at = candidates.len().min(1);
            candidates.insert(insert_at, classic_norm);
        }
    }
    // Cap Bengali candidates to top 6 and place verbatim Latin input at Slot 0 for acronyms /
    // OOV recognized English words (matching Avro), or Slot 1 otherwise.
    if candidates.len() > 6 {
        candidates.truncate(6);
    }
    if !state.is_private_field {
        let is_acronym = input.len() >= 2
            && input
                .chars()
                .all(|c| c.is_ascii_uppercase() || c.is_ascii_digit())
            && input.chars().any(|c| c.is_ascii_uppercase());
        let top_is_dict = candidates
            .first()
            .is_some_and(|t| db.is_exact_dictionary_word(t) || db.trie.contains_exact(t));
        let is_english_oov_codeswitch = !is_classic
            && input.len() >= 4
            && input.is_ascii()
            && input.bytes().all(|b| b.is_ascii_alphabetic())
            && override_top.is_none()
            && !top_is_dict
            && lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(&lower).is_none()
            && crate::english::is_recognized_english_word(input);

        if is_acronym || is_english_oov_codeswitch {
            candidates.retain(|c| c != input);
            candidates.insert(0, input.to_string());
        } else if !candidates.iter().any(|c| c == input) {
            let insert_idx = candidates.len().min(1);
            candidates.insert(insert_idx, input.to_string());
        }
    }
    crate::avro_helpers::apply_emoji_hint_hygiene(
        &db,
        is_classic,
        state.is_private_field,
        &mut candidates,
    );
    (candidates, lps_cands)
}

impl LayoutStrategy for LpsStrategy {
    fn process_key(
        &self,
        key: &str,
        state: &mut SessionState,
    ) -> Result<TypingResult, LekhaniError> {
        state.composing_buffer.push_str(key);
        let input = state.composing_buffer.clone();
        // Single-parse path: resolves candidates and retains raw LpsCandidates for chip reuse.
        let (candidates, raw_cands) = resolve_lps_candidates_detailed(state, &input);
        let db = crate::session::get_core_database();
        let primary_ref = candidates.first().cloned().unwrap_or_default();
        let mut features = Vec::with_capacity(candidates.len());
        let mut words_buf = [""; 16];
        let ctx_count = state.fill_context_words(&mut words_buf);
        let prev1 = if ctx_count > 0 {
            Some(words_buf[ctx_count - 1])
        } else {
            None
        };
        let prev2 = if ctx_count >= 2 {
            Some(words_buf[ctx_count - 2])
        } else {
            None
        };
        let sentence_initial = ctx_count == 0
            || prev1.is_some_and(|w| w.ends_with('।') || w.ends_with('?') || w.ends_with('!'));
        let scorer = if state.phonetic_mode != crate::session_types::PhoneticEngineMode::Classic
            && ctx_count > 0
        {
            Some(crate::session::get_context_scorer())
        } else {
            None
        };
        for cand in &candidates {
            let is_dict = !cand.is_ascii()
                && (db.is_exact_dictionary_word(cand) || db.trie.contains_exact(cand));
            let freq = if is_dict { db.get_frequency(cand) } else { 0 };
            let lm_logp = if is_dict {
                scorer
                    .as_ref()
                    .map(|s| s.lm().score_candidate(prev2, prev1, cand))
                    .unwrap_or(0.0)
            } else {
                0.0
            };
            let cost = raw_cands
                .iter()
                .find(|rc| crate::probaho::nfc_normalize(&rc.text) == *cand)
                .map(|rc| rc.rule_cost)
                .unwrap_or(2);
            features.push(compute_lps_rank_features(
                cand,
                &primary_ref,
                cost,
                is_dict,
                freq,
                lm_logp,
                false,
                false,
                sentence_initial,
            ));
        }
        state.lps_cache = Some(crate::session::LpsParseCache {
            input,
            mode: state.phonetic_mode,
            is_private: state.is_private_field,
            last_candidates: candidates.clone(),
            last_raw_cands: raw_cands,
            last_features: features,
        });
        let preedit = candidates
            .first()
            .cloned()
            .unwrap_or_else(|| state.composing_buffer.clone());
        let len = unicode_segmentation::UnicodeSegmentation::graphemes(preedit.as_str(), true)
            .count() as u32;
        Ok(TypingResult {
            preedit,
            commit_text: None,
            candidates,
            cursor_position: len,
        })
    }

    fn resolve_space_commit(
        &self,
        raw: &str,
        state: &mut SessionState,
        chosen_candidate: Option<&str>,
    ) -> String {
        if let Some(cand) = chosen_candidate {
            crate::probaho::nfc_normalize(cand)
        } else {
            let candidates = state
                .lps_cache
                .as_ref()
                .filter(|c| {
                    c.input == raw
                        && c.mode == state.phonetic_mode
                        && c.is_private == state.is_private_field
                })
                .map(|c| c.last_candidates.clone())
                .unwrap_or_else(|| self.regenerate_candidates(state, raw));
            let top = candidates
                .first()
                .cloned()
                .unwrap_or_else(|| raw.to_string());
            let db = crate::session::get_core_database();
            let top_in_dict = db.is_exact_dictionary_word(&top) || db.trie.contains_exact(&top);
            if state.phonetic_mode != crate::session_types::PhoneticEngineMode::Classic
                && !top_in_dict
                && raw.len() >= 4
                && raw.is_ascii()
                && !raw.contains(['-', '`', '\'', '+', '^', '\\'])
            {
                let mut words_buf = [""; 16];
                let count = state.fill_context_words(&mut words_buf);
                let (avro_top, _) =
                    crate::avro::transliterate_avro_with_context(raw, &words_buf[..count]);
                if !avro_top.is_ascii()
                    && (db.is_exact_dictionary_word(&avro_top) || db.trie.contains_exact(&avro_top))
                {
                    return avro_top;
                }
            }
            top
        }
    }

    fn regenerate_candidates(&self, state: &SessionState, input: &str) -> Vec<String> {
        resolve_lps_candidates(state, input)
    }
}

/// Dispatches the active layout type to its concrete Strategy instance.
pub(crate) fn get_layout_strategy(layout: LekhaniLayoutType) -> &'static dyn LayoutStrategy {
    match layout {
        LekhaniLayoutType::Avro => &crate::avro::AvroStrategy,
        LekhaniLayoutType::LpsPhonetic => &LpsStrategy,
        LekhaniLayoutType::English => &crate::english::EnglishStrategy,
        LekhaniLayoutType::Probaho => &crate::probaho::ProbahoStrategy,
        LekhaniLayoutType::National => &crate::probaho::NationalStrategy,
        LekhaniLayoutType::Probhat => &crate::probaho::ProbhatStrategy,
        LekhaniLayoutType::Gboard => &crate::probaho::GboardStrategy,
    }
}

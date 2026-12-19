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

fn lps_skeleton_shorthand(lower: &str) -> Option<&'static [&'static str]> {
    match lower {
        "kmn" => Some(&["কেমন"]),
        "tmi" => Some(&["তুমি"]),
        "tmr" => Some(&["তোমার"]),
        "tmk" => Some(&["তোমাকে"]),
        "tmdr" => Some(&["তোমাদের"]),
        "amr" => Some(&["আমার"]),
        "amk" => Some(&["আমাকে"]),
        "amdr" => Some(&["আমাদের"]),
        "apn" => Some(&["আপনি", "আপনার"]),
        "bgl" | "bngl" => Some(&["বাংলা", "বাংলাদেশ"]),
        "bngldesh" => Some(&["বাংলাদেশ"]),
        "ekhno" => Some(&["এখনো"]),
        "ekhono" => Some(&["এখনো"]),
        "aro" => Some(&["আরও", "আরো"]),
        "kn" => Some(&["কেন"]),
        "akhon" => Some(&["এখন"]),
        "dhk" => Some(&["ঢাকা"]),
        "smoy" | "smy" => Some(&["সময়"]),
        "ktha" | "kth" => Some(&["কথা"]),
        "bhl" | "bhlo" => Some(&["ভালো"]),
        "thk" => Some(&["ঠিক", "থাকা"]),
        "kchu" => Some(&["কিছু"]),
        "kno" => Some(&["কেন", "কোনো"]),
        "jdi" => Some(&["যদি"]),
        "jkhn" => Some(&["যখন"]),
        "tkhn" => Some(&["তখন"]),
        "ekhn" => Some(&["এখন"]),
        "kthay" | "ktay" => Some(&["কোথায়"]),
        "shb" | "sb" => Some(&["সব"]),
        "bndhu" => Some(&["বন্ধু"]),
        "mnush" => Some(&["মানুষ"]),
        "ajk" => Some(&["আজকে"]),
        "klk" => Some(&["কালকে"]),
        "prsn" => Some(&["প্রশ্ন"]),
        "utr" => Some(&["উত্তর"]),
        "parchhi" => Some(&["পারছি"]),
        _ => None,
    }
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

pub(crate) fn lps_ortho_alts(ch: char) -> &'static [char] {
    match ch {
        'ি' => &['ী'],
        'ী' => &['ি'],
        'ু' => &['ূ'],
        'ূ' => &['ু'],
        'ন' => &['ণ'],
        'ণ' => &['ন'],
        'ত' => &['ট', 'ৎ'],
        'ট' => &['ত'],
        'ৎ' => &['ত'],
        'থ' => &['ঠ'],
        'ঠ' => &['থ'],
        'দ' => &['ড'],
        'ড' => &['দ'],
        'ধ' => &['ঢ'],
        'ঢ' => &['ধ'],
        'র' => &['ড়'],
        'ড়' => &['র'],
        'শ' => &['ষ', 'স'],
        'ষ' => &['শ', 'স'],
        'স' => &['শ', 'ষ'],
        'জ' => &['য'],
        'য' => &['জ'],
        'ং' => &['ঙ'],
        'ঙ' => &['ং'],
        _ => &[],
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
    if db.is_exact_dictionary_word(&s) || db.trie.contains_exact(&s) {
        if !candidates.contains(&s) && !hits.iter().any(|(w, _)| w == &s) {
            let freq = db.get_frequency(&s);
            hits.push((s, freq));
        }
    } else if let Some(seeds) = one_flip_seeds {
        if seeds.len() < 24 {
            seeds.push(s.chars().collect());
        }
    }
}

#[inline]
fn is_bengali_consonant(ch: char) -> bool {
    matches!(ch, '\u{0995}'..='\u{09B9}' | 'ড়' | 'ঢ়' | 'য়')
}

/// Fast zero-parse orthographic disambiguation against `db.trie`:
/// resolves `ি/ী`, `ু/ূ`, `ন/ণ`, `ত/ট/ৎ`, `থ/ঠ`, `দ/ড`, `শ/ষ/স`, `র/ড়`, `ৃ/্রি`, `ন্দ/ণ্ড`, and `ো` in microseconds.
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
            record_ortho_probe(
                base.replace('ৃ', "্রি"),
                db,
                candidates,
                &mut hits,
                Some(&mut one_flip_seeds),
            );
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
            "টায়",
            "টিতে",
            "তে",
            "কে",
            "ের",
            "টা",
            "টি",
            "রা",
            "য়",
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
        for (word, freq) in db.trie.find_prefix_entries(stem, entry_limit) {
            let norm = crate::probaho::nfc_normalize_cow(word);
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

pub(crate) fn expand_lps_shift_shortcuts(input: &str) -> std::borrow::Cow<'_, str> {
    let has_shortcut = input.bytes().any(|b| {
        matches!(
            b,
            b'T' | b'D' | b'N' | b'S' | b'R' | b'J' | b'Y' | b'I' | b'U'
        )
    });
    if !has_shortcut
        || (input.len() >= 2
            && input
                .bytes()
                .all(|b| b.is_ascii_uppercase() || b.is_ascii_digit()))
    {
        return std::borrow::Cow::Borrowed(input);
    }

    let bytes = input.as_bytes();
    let mut out = String::with_capacity(input.len() + 4);
    let mut i = 0;
    while i < bytes.len() {
        let b = bytes[i];
        let next = bytes.get(i + 1).copied();
        match b {
            b'T' if matches!(next, Some(b'h' | b'H')) => {
                out.push_str("th'");
                i += 2;
            }
            b'D' if matches!(next, Some(b'h' | b'H')) => {
                out.push_str("dh'");
                i += 2;
            }
            b'T' => {
                out.push_str("t'");
                i += 1;
            }
            b'D' => {
                out.push_str("d'");
                i += 1;
            }
            b'N' => {
                out.push_str("n'");
                i += 1;
            }
            b'S' => {
                out.push_str("s'");
                i += 1;
            }
            b'R' => {
                out.push_str("r'");
                i += 1;
            }
            b'J' => {
                out.push_str("j'");
                i += 1;
            }
            b'Y' => {
                out.push_str("y'");
                i += 1;
            }
            b'I' => {
                out.push_str("ii");
                i += 1;
            }
            b'U' => {
                out.push_str("uu");
                i += 1;
            }
            _ => {
                // Non-ASCII UTF-8 bytes are copied intact via char iteration if encountered
                if b.is_ascii() {
                    out.push(b as char);
                    i += 1;
                } else {
                    let rest = &input[i..];
                    if let Some(ch) = rest.chars().next() {
                        out.push(ch);
                        i += ch.len_utf8();
                    } else {
                        break;
                    }
                }
            }
        }
    }
    std::borrow::Cow::Owned(out)
}

pub(crate) fn resolve_lps_candidates(state: &SessionState, input: &str) -> Vec<String> {
    let is_classic = state.phonetic_mode == crate::session_types::PhoneticEngineMode::Classic;
    let has_explicit_operator = input.contains('-')
        || input.contains('`')
        || input.contains('\'')
        || input.contains('+')
        || input.contains('^')
        || input.contains('\\');
    let db = crate::session::get_core_database();
    let lower = input.to_lowercase();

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
            return pre_cands;
        }
    }

    let expanded_input = expand_lps_shift_shortcuts(input);
    let parse_input = expanded_input.as_ref();
    let has_shift_shortcut = matches!(expanded_input, std::borrow::Cow::Owned(_));
    let engine = get_lps_engine();
    let (lps_cands, _) = engine.parse(parse_input);
    let mut candidates: Vec<String> = Vec::with_capacity(lps_cands.len().min(24) + 4);
    let mut rule_costs: Vec<(String, u32)> = Vec::with_capacity(lps_cands.len().min(24));
    for c in lps_cands {
        let norm = crate::probaho::nfc_normalize(&c.text);
        if !norm.is_empty() && !candidates.contains(&norm) {
            candidates.push(norm.clone());
            rule_costs.push((norm, c.rule_cost));
        }
    }

    // Honor explicit LPS operators ('-', '`', '\'', '+', '^', '\\') or Classic Shift shortcuts:
    // lock Slot 0 to the deterministic parse so dictionary/fuzzy stages never override it.
    if has_explicit_operator || (is_classic && has_shift_shortcut) {
        if candidates.len() > 6 {
            candidates.truncate(6);
        }
        if !state.is_private_field && !candidates.iter().any(|c| c == input) {
            let insert_idx = candidates.len().min(1);
            candidates.insert(insert_idx, input.to_string());
        }
        return candidates;
    }

    if let Some(alias) = crate::avro::common_phonetic_override(&lower) {
        promote_unique_nfc(&mut candidates, alias);
    }
    let autocorrect_hit = db
        .autocorrect
        .get(input)
        .or_else(|| db.autocorrect.get(&lower))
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
    if !has_dict_hit && input.len() >= 4 && input.is_ascii() {
        if let Some(primary) = candidates.first().cloned() {
            let primary_g =
                unicode_segmentation::UnicodeSegmentation::graphemes(primary.as_str(), true)
                    .count();
            let max_ed = if primary_g >= 5 { 2 } else { 1 };
            for skel_w in db.lookup_skeleton(input).iter().take(6) {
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
    if crate::avro::common_phonetic_override(&lower).is_none() {
        let char_len = input.chars().count();
        if !has_dict_hit || char_len <= 10 {
            recovered_inflected = recover_lps_orthographic_dict_hits(
                &db,
                &mut candidates,
                !is_classic && !has_dict_hit,
                is_classic,
            );
        }
        if !is_classic {
            let has_ortho_hit = candidates
                .iter()
                .any(|c| db.is_exact_dictionary_word(c) || db.trie.contains_exact(c));
            if !has_dict_hit && !has_ortho_hit {
                let char_len = input.chars().count();
                let has_prefix = char_len >= 4
                    && candidates
                        .iter()
                        .take(4)
                        .any(|s| !s.is_ascii() && !db.trie.find_prefix_entries(s, 1).is_empty());
                if !has_prefix {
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
    for (suf, bn_suf) in [("si", "ছি"), ("so", "ছো"), ("se", "ছে")] {
        if let Some(stem) = lower.strip_suffix(suf) {
            if stem.len() >= 3 {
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
                b'y' => "ওয়াই",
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
    if lower.len() >= 4 && lower.ends_with('o') && !lower.ends_with("oo") {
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
        let lps_score = |cand: &str, is_dict: bool| -> i64 {
            let freq = db.get_frequency(cand) as i64;
            let cost_pen = rule_cost_of(cand) * 40;
            let base = if is_dict { 10_000 + freq } else { 0 };
            base - cost_pen
        };
        // In Classic mode, keep Slot 0 strictly deterministic and sort only Slots 1..N.
        let sort_slice = if is_classic {
            &mut candidates[1..]
        } else {
            &mut candidates[..]
        };
        sort_slice.sort_by(|a, b| {
            let a_alias = alias_match == Some(a.as_str())
                || autocorrect_hit.as_deref() == Some(a.as_str())
                || override_top.as_deref() == Some(a.as_str())
                || colloquial_ch_verb.as_deref() == Some(a.as_str())
                || shorthand_top.as_deref() == Some(a.as_str());
            let b_alias = alias_match == Some(b.as_str())
                || autocorrect_hit.as_deref() == Some(b.as_str())
                || override_top.as_deref() == Some(b.as_str())
                || colloquial_ch_verb.as_deref() == Some(b.as_str())
                || shorthand_top.as_deref() == Some(b.as_str());
            let a_dict = db.is_exact_dictionary_word(a)
                || db.trie.contains_exact(a)
                || recovered_inflected.iter().any(|r| r == a);
            let b_dict = db.is_exact_dictionary_word(b)
                || db.trie.contains_exact(b)
                || recovered_inflected.iter().any(|r| r == b);
            let a_bo = prefers_trailing_bo
                && a.ends_with("বো")
                && (a_dict
                    || a.strip_suffix('ো').is_some_and(|st| {
                        db.is_exact_dictionary_word(st) || db.trie.contains_exact(st)
                    }));
            let b_bo = prefers_trailing_bo
                && b.ends_with("বো")
                && (b_dict
                    || b.strip_suffix('ো').is_some_and(|st| {
                        db.is_exact_dictionary_word(st) || db.trie.contains_exact(st)
                    }));
            let a_spurious_o = !a_dict && has_split_geminate_o(a);
            let b_spurious_o = !b_dict && has_split_geminate_o(b);
            b_alias
                .cmp(&a_alias)
                .then_with(|| b_bo.cmp(&a_bo))
                .then_with(|| lps_score(b, b_dict).cmp(&lps_score(a, a_dict)))
                .then_with(|| a_spurious_o.cmp(&b_spurious_o))
        });
    }

    // Contextual homophone rules + Bidirectional Pragyan AI / OOV neural scoring
    // Run on exact-length candidates BEFORE prefix completions so longer completions
    // never outrank shorter exact-length homophones (e.g. ভাসা vs ভাষাবিদ).
    if !is_classic && candidates.len() > 1 {
        let mut words_buf = [""; 16];
        let count = state.fill_context_words(&mut words_buf);
        let context_words = &words_buf[..count];
        let right_word = state.right_context.split_whitespace().next();

        if count > 0 {
            let mut ctx_probe = Vec::with_capacity(1);
            lekhani_core::phonetic::contextual_rules::apply_contextual_homophone_rules(
                input,
                context_words,
                "",
                "",
                false,
                false,
                &mut ctx_probe,
            );
            if let Some(ctx_winner) = ctx_probe.first() {
                promote_unique_nfc(&mut candidates, ctx_winner);
            }
        }

        if count > 0 || right_word.is_some() {
            let scorer = crate::session::get_context_scorer();
            scorer.rank_candidates_in_place_bidirectional(
                context_words,
                right_word,
                &mut candidates,
            );
        }
    }

    // Prefix completions append after exact-length parses & homophones.
    if !state.is_private_field {
        append_lps_okar_fallback(input, &mut candidates);
        append_lps_prefix_completions(input, &db, &mut candidates, is_classic);
    }

    // Apply user learner memory (unless private/incognito field)
    if !state.is_private_field {
        if let Ok(learner) = db.learner.read() {
            let remembered = learner
                .lookup_input_error(input)
                .or_else(|| learner.lookup_input_error(&lower))
                .map(str::to_string)
                .or_else(|| {
                    learner
                        .candidate_memory
                        .get(input)
                        .or_else(|| learner.candidate_memory.get(&lower))
                        .cloned()
                });
            if let Some(choice) = remembered {
                if is_classic {
                    push_unique_nfc(&mut candidates, &choice);
                } else {
                    promote_unique_nfc(&mut candidates, &choice);
                }
            }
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
    candidates
}

impl LayoutStrategy for LpsStrategy {
    fn process_key(
        &self,
        key: &str,
        state: &mut SessionState,
    ) -> Result<TypingResult, LekhaniError> {
        state.composing_buffer.push_str(key);
        let candidates = resolve_lps_candidates(state, &state.composing_buffer);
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
            let candidates = self.regenerate_candidates(state, raw);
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

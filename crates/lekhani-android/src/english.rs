//! 100% Offline English Typing, Suggestion, and QWERTY Proximity Autocorrect Engine
//!
//! Features:
//! - Sub-millisecond prefix completions from compact binary PrefixTrie (~60k words)
//! - QWERTY adjacency-aware typo auto-correction (fat-finger distance 1)
//! - Casing preservation (lowercase, Titlecase, UPPERCASE)
//! - Conversational next-word predictive bigrams

use lekhani_core::trie::PrefixTrie;
use std::sync::{Arc, RwLock};

static ENGLISH_TRIE: RwLock<Option<Arc<PrefixTrie>>> = RwLock::new(None);
static ENGLISH_LM: RwLock<Option<Arc<lekhani_ai::LanguageModel>>> = RwLock::new(None);

/// Explicitly loads (or reloads) an English PrefixTrie from a binary dictionary file path.
pub fn load_english_dictionary_from_path(path: &str) -> bool {
    if let Some(trie) = load_trie_prefer_mmap(std::path::Path::new(path)) {
        let mut guard = ENGLISH_TRIE.write().unwrap_or_else(|e| e.into_inner());
        *guard = Some(Arc::new(trie));
        return true;
    }
    false
}

/// Explicitly loads (or reloads) an English Language Model from a binary file path.
pub fn load_english_lm_from_path(path: &str) -> bool {
    if let Ok(lm) = lekhani_ai::LanguageModel::from_binary_file(std::path::Path::new(path)) {
        let mut guard = ENGLISH_LM.write().unwrap_or_else(|e| e.into_inner());
        *guard = Some(Arc::new(lm));
        return true;
    }
    false
}

/// Returns a handle to the global memory-resident English Language Model, if loaded.
pub fn get_english_lm() -> Option<Arc<lekhani_ai::LanguageModel>> {
    if let Ok(guard) = ENGLISH_LM.read() {
        if let Some(lm) = guard.as_ref() {
            return Some(Arc::clone(lm));
        }
    }
    // Load off-lock so concurrent readers are not blocked during cold LM load.
    let mut loaded: Option<lekhani_ai::LanguageModel> = None;
    if let Some(custom_dir) = crate::session::get_custom_dict_dir() {
        let bin_path = std::path::Path::new(&custom_dir).join("english_lm.bin");
        if bin_path.exists() {
            if let Ok(lm) = lekhani_ai::LanguageModel::from_binary_file(&bin_path) {
                loaded = Some(lm);
            }
        }
    }
    if loaded.is_none() {
        let candidate_dirs = [
            std::path::Path::new("/data/user_de/0/com.lekhani.android/files/dictionaries"),
            std::path::Path::new("/data/user_de/0/com.lekhani.android.debug/files/dictionaries"),
            std::path::Path::new("/data/user/0/com.lekhani.android/files/dictionaries"),
            std::path::Path::new("/data/user/0/com.lekhani.android.debug/files/dictionaries"),
            std::path::Path::new("/data/data/com.lekhani.android/files/dictionaries"),
            std::path::Path::new("/data/data/com.lekhani.android.debug/files/dictionaries"),
            std::path::Path::new("./data/dictionaries"),
            std::path::Path::new("../data/dictionaries"),
            std::path::Path::new("../../data/dictionaries"),
        ];
        for dir in candidate_dirs {
            let bin_path = dir.join("english_lm.bin");
            if bin_path.exists() {
                if let Ok(lm) = lekhani_ai::LanguageModel::from_binary_file(&bin_path) {
                    loaded = Some(lm);
                    break;
                }
            }
        }
    }
    let arc_lm = Arc::new(loaded?);
    let mut guard = ENGLISH_LM.write().unwrap_or_else(|e| e.into_inner());
    if let Some(existing) = guard.as_ref() {
        return Some(Arc::clone(existing));
    }
    *guard = Some(Arc::clone(&arc_lm));
    Some(arc_lm)
}

fn load_trie_prefer_mmap(path: &std::path::Path) -> Option<PrefixTrie> {
    if let Ok(trie) = PrefixTrie::load_mmap(path) {
        return Some(trie);
    }
    let bytes = std::fs::read(path).ok()?;
    PrefixTrie::from_binary(&bytes).ok()
}

/// Returns a handle to the global memory-resident English PrefixTrie, if loaded.
/// Prefers zero-copy `mmap` backing to stay within the Android Private Dirty RAM budget.
pub fn get_english_trie() -> Option<Arc<PrefixTrie>> {
    if let Ok(guard) = ENGLISH_TRIE.read() {
        if let Some(trie) = guard.as_ref() {
            return Some(Arc::clone(trie));
        }
    }
    // Load off-lock so concurrent readers are not blocked during cold trie mmap/load.
    let mut loaded: Option<PrefixTrie> = None;
    if let Some(custom_dir) = crate::session::get_custom_dict_dir() {
        let bin_path = std::path::Path::new(&custom_dir).join("english_dict.bin");
        if bin_path.exists() {
            loaded = load_trie_prefer_mmap(&bin_path);
        }
    }
    if loaded.is_none() {
        let candidate_dirs = [
            std::path::Path::new("/data/user_de/0/com.lekhani.android/files/dictionaries"),
            std::path::Path::new("/data/user/0/com.lekhani.android/files/dictionaries"),
            std::path::Path::new("/data/data/com.lekhani.android/files/dictionaries"),
            std::path::Path::new("./data/dictionaries"),
            std::path::Path::new("../data/dictionaries"),
            std::path::Path::new("../../data/dictionaries"),
        ];
        for dir in candidate_dirs {
            let candidate = dir.join("english_dict.bin");
            if candidate.exists() {
                if let Some(trie) = load_trie_prefer_mmap(&candidate) {
                    loaded = Some(trie);
                    break;
                }
            }
        }
    }
    // Also check relative to CARGO_MANIFEST_DIR during testing
    if loaded.is_none() {
        if let Ok(manifest_dir) = std::env::var("CARGO_MANIFEST_DIR") {
            let manifest_path = std::path::PathBuf::from(manifest_dir);
            let candidates = [
                manifest_path.join("data/dictionaries/english_dict.bin"),
                manifest_path.join("../data/dictionaries/english_dict.bin"),
                manifest_path.join("../../data/dictionaries/english_dict.bin"),
            ];
            for candidate in candidates {
                if candidate.exists() {
                    if let Some(trie) = load_trie_prefer_mmap(&candidate) {
                        loaded = Some(trie);
                        break;
                    }
                }
            }
        }
    }
    let arc_trie = Arc::new(loaded?);
    let mut guard = ENGLISH_TRIE.write().unwrap_or_else(|e| e.into_inner());
    if let Some(existing) = guard.as_ref() {
        return Some(Arc::clone(existing));
    }
    *guard = Some(Arc::clone(&arc_trie));
    Some(arc_trie)
}

/// Allows injecting an English trie instance (e.g. for isolated testing).
#[cfg(test)]
pub fn set_test_english_trie(trie: PrefixTrie) {
    let mut guard = ENGLISH_TRIE.write().unwrap_or_else(|e| e.into_inner());
    *guard = Some(Arc::new(trie));
}

pub const STATIC_SHORT_ENGLISH_WORDS: &[&str] = &[
    "a", "i", "ok", "hi", "to", "no", "go", "in", "on", "at", "is", "am", "he", "me", "we", "fb",
    "id", "ai", "pc", "tv", "so", "my", "by", "up", "it", "as", "or", "if", "do", "an", "us", "ex",
    "vs", "app", "web", "api", "otp", "dev", "doc", "ui", "ux", "os", "ip",
];

/// Returns true if the given token is a recognized word in the English dictionary or common short words whitelist.
pub fn is_recognized_english_word(token: &str) -> bool {
    if token.is_empty() || !token.is_ascii() {
        return false;
    }
    let lower = token.to_lowercase();
    if token.chars().count() < 3 {
        return STATIC_SHORT_ENGLISH_WORDS.contains(&lower.as_str());
    }
    if STATIC_SHORT_ENGLISH_WORDS.contains(&lower.as_str()) {
        return true;
    }
    get_english_trie()
        .map(|trie| trie.contains_exact(&lower))
        .unwrap_or(false)
}

/// Adjacent keys on standard QWERTY layout for fast proximity distance calculation.
pub fn get_qwerty_adjacent_keys(c: char) -> &'static [char] {
    match c.to_ascii_lowercase() {
        'q' => &['w', 'a', 's'],
        'w' => &['q', 'e', 'a', 's', 'd'],
        'e' => &['w', 'r', 's', 'd', 'f'],
        'r' => &['e', 't', 'd', 'f', 'g'],
        't' => &['r', 'y', 'f', 'g', 'h'],
        'y' => &['t', 'u', 'g', 'h', 'j'],
        'u' => &['y', 'i', 'h', 'j', 'k'],
        'i' => &['u', 'o', 'j', 'k', 'l'],
        'o' => &['i', 'p', 'k', 'l'],
        'p' => &['o', 'l'],
        'a' => &['q', 'w', 's', 'z'],
        's' => &['w', 'e', 'a', 'd', 'z', 'x'],
        'd' => &['e', 'r', 's', 'f', 'x', 'c'],
        'f' => &['r', 't', 'd', 'g', 'c', 'v'],
        'g' => &['t', 'y', 'f', 'h', 'v', 'b'],
        'h' => &['y', 'u', 'g', 'j', 'b', 'n'],
        'j' => &['u', 'i', 'h', 'k', 'n', 'm'],
        'k' => &['i', 'o', 'j', 'l', 'm'],
        'l' => &['o', 'p', 'k'],
        'z' => &['a', 's', 'x'],
        'x' => &['z', 's', 'd', 'c'],
        'c' => &['x', 'd', 'f', 'v'],
        'v' => &['c', 'f', 'g', 'b'],
        'b' => &['v', 'g', 'h', 'n'],
        'n' => &['b', 'h', 'j', 'm'],
        'm' => &['n', 'j', 'k'],
        _ => &[],
    }
}

/// Matches the casing pattern of `source` and applies it to `target`.
pub fn match_casing(source: &str, target: &str) -> String {
    if source.is_empty() || target.is_empty() {
        return target.to_string();
    }
    let is_all_upper = source
        .chars()
        .all(|c| !c.is_alphabetic() || c.is_uppercase());
    if is_all_upper && source.len() > 1 {
        return target.to_uppercase();
    }
    // For English first-person pronoun/contractions ("I", "I'm", "I've", "I'll", "I'd"),
    // always preserve the capitalized "I" pronoun even if typed as lowercase.
    if target == "I" || target.starts_with("I'") {
        return target.to_string();
    }
    let starts_upper = source.chars().next().is_some_and(|c| c.is_uppercase());
    if starts_upper {
        let mut chars = target.chars();
        match chars.next() {
            None => String::new(),
            Some(first) => first.to_uppercase().collect::<String>() + chars.as_str(),
        }
    } else {
        target.to_lowercase()
    }
}

pub const FALLBACK_ENGLISH_WORDS: &[&str] = &[
    "the",
    "be",
    "to",
    "of",
    "and",
    "a",
    "in",
    "that",
    "have",
    "i",
    "it",
    "for",
    "not",
    "on",
    "with",
    "he",
    "as",
    "you",
    "do",
    "at",
    "this",
    "but",
    "his",
    "by",
    "from",
    "they",
    "we",
    "say",
    "her",
    "she",
    "or",
    "an",
    "will",
    "my",
    "one",
    "all",
    "would",
    "there",
    "their",
    "what",
    "so",
    "up",
    "out",
    "if",
    "about",
    "who",
    "get",
    "which",
    "go",
    "me",
    "when",
    "make",
    "can",
    "like",
    "time",
    "no",
    "just",
    "him",
    "know",
    "take",
    "people",
    "into",
    "year",
    "your",
    "good",
    "some",
    "could",
    "them",
    "see",
    "other",
    "than",
    "then",
    "now",
    "look",
    "only",
    "come",
    "its",
    "over",
    "think",
    "also",
    "back",
    "after",
    "use",
    "two",
    "how",
    "our",
    "work",
    "first",
    "well",
    "way",
    "even",
    "new",
    "want",
    "because",
    "any",
    "these",
    "give",
    "day",
    "most",
    "us",
    "hello",
    "help",
    "here",
    "home",
    "house",
    "hand",
    "high",
    "hold",
    "hope",
    "hard",
    "head",
    "hear",
    "heart",
    "happy",
    "great",
    "world",
    "where",
    "while",
    "water",
    "word",
    "write",
    "without",
    "before",
    "right",
    "still",
    "small",
    "should",
    "number",
    "system",
    "tell",
    "same",
    "place",
    "point",
    "program",
    "play",
    "please",
    "part",
    "problem",
    "question",
    "power",
    "person",
    "phone",
    "post",
    "page",
    "put",
    "public",
    "present",
    "read",
    "really",
    "reason",
    "run",
    "remember",
    "result",
    "school",
    "state",
    "study",
    "student",
    "something",
    "start",
    "set",
    "show",
    "side",
    "seem",
    "service",
    "stand",
    "story",
    "sure",
    "talk",
    "today",
    "together",
    "try",
    "thing",
    "think",
    "turn",
    "under",
    "understand",
    "until",
    "value",
    "very",
    "view",
    "voice",
    "wait",
    "walk",
    "watch",
    "week",
    "woman",
    "work",
    "yes",
    "young",
];

pub const ENGLISH_CONTRACTIONS: &[(&str, &str)] = &[
    ("dont", "don't"),
    ("cant", "can't"),
    ("wont", "won't"),
    ("i", "I"),
    ("i'm", "I'm"),
    ("im", "I'm"),
    ("ive", "I've"),
    ("id", "I'd"),
    ("ill", "I'll"),
    ("youre", "you're"),
    ("theyre", "they're"),
    ("weve", "we've"),
    ("didnt", "didn't"),
    ("isnt", "isn't"),
    ("arent", "aren't"),
    ("wasnt", "wasn't"),
    ("werent", "weren't"),
    ("hasnt", "hasn't"),
    ("havent", "haven't"),
    ("hadnt", "hadn't"),
    ("couldnt", "couldn't"),
    ("shouldnt", "shouldn't"),
    ("wouldnt", "wouldn't"),
    ("thats", "that's"),
    ("whats", "what's"),
    ("lets", "let's"),
    ("heres", "here's"),
    ("theres", "there's"),
    ("youll", "you'll"),
    ("hell", "he'll"),
    ("shell", "she'll"),
    ("itll", "it'll"),
    ("theyd", "they'd"),
    ("youd", "you'd"),
    ("hed", "he'd"),
    ("shed", "she'd"),
    ("wed", "we'd"),
    ("teh", "the"),
    ("hte", "the"),
    ("yuo", "you"),
    ("fom", "from"),
    ("cna", "can"),
    ("nad", "and"),
    ("adn", "and"),
    ("waht", "what"),
    ("wnat", "want"),
    ("recieve", "receive"),
    ("seperate", "separate"),
    ("definately", "definitely"),
];

/// Returns the formatted contraction or typo replacement for `lower_word`, if known.
pub fn lookup_english_contraction(lower_word: &str) -> Option<&'static str> {
    for &(input, target) in ENGLISH_CONTRACTIONS {
        if input == lower_word {
            return Some(target);
        }
    }
    None
}

/// Generates candidate words for the typed English buffer:
/// Returns candidate words for an active English composing buffer.
/// Ranking strategy:
/// 1. Verbatim buffer (at index 0)
/// 2. Direct contraction/typo correction (at index 1 if matched)
/// 3. Prefix completions from PrefixTrie
/// 4. Typo auto-corrections via QWERTY proximity if buffer has few completions
pub fn get_english_candidates(buffer: &str, limit: usize) -> Vec<String> {
    get_english_candidates_with_context(buffer, &[], limit)
}

/// Generates candidate words for the typed English buffer with optional surrounding context words.
pub fn get_english_candidates_with_context(
    buffer: &str,
    context_words: &[&str],
    limit: usize,
) -> Vec<String> {
    let trie = get_english_trie();
    get_english_candidates_with_trie_and_context(buffer, trie.as_deref(), context_words, limit)
}

/// Returns true if `lower` is a common Banglish (Romanized Bengali) word or maps
/// cleanly to a high-frequency Bengali dictionary word, so English Spacebar autocorrect
/// never overwrites Banglish chat words (e.g. "tumi" -> "tummy", "bhalo" -> "halo").
fn is_likely_banglish_word(lower: &str) -> bool {
    if matches!(
        lower,
        "ami"
            | "tumi"
            | "amar"
            | "tomar"
            | "tumar"
            | "amra"
            | "tomra"
            | "apni"
            | "apnar"
            | "bhalo"
            | "valo"
            | "kemon"
            | "kmn"
            | "korbo"
            | "kori"
            | "koro"
            | "khabo"
            | "khai"
            | "jabo"
            | "ashbo"
            | "ashi"
            | "achen"
            | "acho"
            | "achis"
            | "keno"
            | "kotha"
            | "kothay"
            | "shomoy"
            | "somoy"
            | "ekhon"
            | "tokhon"
            | "jokhon"
            | "ekta"
            | "ektu"
            | "onek"
            | "shob"
            | "kichu"
            | "kisu"
            | "bari"
            | "basha"
            | "bhai"
            | "bondhu"
            | "dost"
            | "accha"
            | "acha"
            | "thik"
            | "thako"
            | "bolo"
            | "bolen"
            | "bolchi"
            | "dekho"
            | "dekhi"
            | "shuno"
            | "paro"
            | "pari"
            | "hobe"
            | "hoye"
            | "hoyeche"
            | "hoise"
            | "geche"
            | "parbo"
            | "jani"
            | "jano"
            | "chai"
            | "korte"
            | "korchi"
            | "jacchi"
            | "ashchi"
            | "khacchi"
            | "bolte"
            | "bangla"
            | "dhaka"
            | "dhonnobad"
            | "khushi"
            | "dukkho"
            | "beshi"
            | "choto"
            | "sundor"
            | "shundor"
            | "khub"
            | "tobe"
            | "kintu"
            | "jodi"
            | "tahole"
            | "tarpor"
            | "ekdom"
            | "hoyto"
            | "bujhi"
            | "bujhlam"
            | "cholo"
            | "thikache"
            | "ajke"
            | "kalke"
            | "kokhon"
            | "koto"
            | "shokal"
            | "dupur"
            | "bikal"
            | "shondha"
            | "amdr"
            | "tmdr"
            | "kthay"
            | "thikase"
            | "valoasi"
            | "korsi"
            | "bolsi"
            | "gese"
            | "disi"
            | "nisi"
            | "khaisi"
            | "paisi"
            | "jaisi"
            | "parbona"
            | "korbona"
            | "ashbona"
            | "asbo"
            | "khaisos"
            | "boltesi"
            | "kortesi"
            | "inshallah"
            | "alhamdulillah"
            | "assalamu"
            | "alaikum"
            | "mashallah"
            | "subhanallah"
    ) {
        return true;
    }

    // Distinctly Bengali colloquial verb/plural suffixes (zero false positives on English typos)
    if lower.len() >= 5
        && [
            "tesi", "teso", "tesen", "silam", "silen", "bona", "chhi", "chho", "gulo", "gula",
            "sis", "sos",
        ]
        .iter()
        .any(|suf| lower.ends_with(suf))
    {
        return true;
    }

    let db = crate::session::get_core_database();
    let engine = crate::layout::get_lps_engine();
    let (parsed, _) = engine.parse(lower);
    for cand in parsed.into_iter().take(2) {
        let norm = crate::probaho::nfc_normalize(&cand.text);
        if (db.is_exact_dictionary_word(&norm) || db.trie.contains_exact(&norm))
            && db.get_frequency(&norm) >= 100
        {
            return true;
        }
    }
    false
}

/// Computes candidates using an explicitly provided PrefixTrie reference.
pub fn get_english_candidates_with_trie(
    buffer: &str,
    trie: Option<&PrefixTrie>,
    limit: usize,
) -> Vec<String> {
    get_english_candidates_with_trie_and_context(buffer, trie, &[], limit)
}

/// Returns true if the ASCII string contains 3 or more identical consecutive characters (e.g. "hiiii", "naaa").
#[inline]
fn has_triple_repeat(s: &str) -> bool {
    let bytes = s.as_bytes();
    bytes.windows(3).any(|w| w[0] == w[1] && w[1] == w[2])
}

fn get_english_candidates_with_trie_and_context(
    buffer: &str,
    trie: Option<&PrefixTrie>,
    context_words: &[&str],
    limit: usize,
) -> Vec<String> {
    if buffer.is_empty() {
        return Vec::new();
    }

    let mut results: Vec<String> = Vec::with_capacity(limit + 2);
    let lower_buffer = buffer.to_lowercase();
    let is_exact_in_trie = trie
        .map(|t| t.contains_exact(&lower_buffer))
        .unwrap_or(false);

    // 1. High-priority contraction or typo match
    let contraction_match =
        lookup_english_contraction(&lower_buffer).map(|t| match_casing(buffer, t));

    if !is_exact_in_trie {
        if let Some(ref formatted) = contraction_match {
            // Promote contractions/typos (e.g. "teh" -> "the", "dont" -> "don't") to Slot 0
            // when the raw input is not itself a valid dictionary word (so "hell" stays "hell").
            results.push(formatted.clone());
        }
    }

    // Add verbatim buffer (Slot 0 if valid word or no contraction, Slot 1 if contraction promoted)
    if !results.iter().any(|r| r.eq_ignore_ascii_case(buffer)) {
        results.push(buffer.to_string());
    }

    if is_exact_in_trie {
        if let Some(ref formatted) = contraction_match {
            if !results.iter().any(|r| r.eq_ignore_ascii_case(formatted)) {
                results.push(formatted.clone());
            }
        }
    }

    if let Some(trie) = trie {
        // 2. Prefix completions
        let prefix_entries = trie.find_prefix_entries(&lower_buffer, limit + 2);
        for (cand, _) in prefix_entries {
            let formatted = match_casing(buffer, cand);
            if !results.iter().any(|r| r.eq_ignore_ascii_case(&formatted)) {
                results.push(formatted);
            }
            if results.len() >= limit {
                break;
            }
        }

        // 3. Proximity auto-correction if buffer is not an exact dictionary word (or few completions)
        if (!is_exact_in_trie || results.len() <= 2) && lower_buffer.len() >= 3 {
            let corrections =
                generate_qwerty_corrections_with_context(&lower_buffer, trie, context_words);
            // Promote top correction to Slot 0 only when the input is lowercase OOV,
            // has no contraction match, is not Banglish, and is not an expressive elongation.
            // 3-letter words require a stricter frequency threshold to avoid false overrides.
            let min_promote_freq = if lower_buffer.len() >= 4 {
                5_000
            } else {
                15_000
            };
            if !is_exact_in_trie
                && contraction_match.is_none()
                && lower_buffer.len() >= 3
                && lower_buffer.chars().all(|c| c.is_ascii_lowercase())
                && !is_likely_banglish_word(&lower_buffer)
                && !has_triple_repeat(&lower_buffer)
            {
                if let Some(top_corr) = corrections.first() {
                    let top_freq = trie.get_exact(top_corr).map(|(_, f)| f).unwrap_or(0);
                    if top_freq >= min_promote_freq {
                        let formatted_top = match_casing(buffer, top_corr);
                        if !results
                            .iter()
                            .any(|r| r.eq_ignore_ascii_case(&formatted_top))
                        {
                            results.insert(0, formatted_top);
                        }
                    }
                }
            }
            for corr in corrections {
                let formatted = match_casing(buffer, &corr);
                if !results.iter().any(|r| r.eq_ignore_ascii_case(&formatted)) {
                    results.push(formatted);
                }
                if results.len() >= limit {
                    break;
                }
            }
        }
    } else {
        // Instant static fallback if trie is still loading into memory
        for &word in FALLBACK_ENGLISH_WORDS {
            if word.starts_with(&lower_buffer) {
                let formatted = match_casing(buffer, word);
                if !results.iter().any(|r| r.eq_ignore_ascii_case(&formatted)) {
                    results.push(formatted);
                }
                if results.len() >= limit {
                    break;
                }
            }
        }
    }

    results.into_iter().take(limit).collect()
}

/// Generates single-edit distance corrections using keyboard adjacency and optional LM rescoring.
fn generate_qwerty_corrections_with_context(
    word: &str,
    trie: &PrefixTrie,
    context_words: &[&str],
) -> Vec<String> {
    let chars: Vec<char> = word.chars().collect();
    let len = chars.len();
    let mut candidates: Vec<(String, u32)> = Vec::new();

    // 1. Transposition of adjacent characters (e.g. "thgat" -> "tgat", "taht" -> "that")
    for i in 0..len.saturating_sub(1) {
        let mut swapped = chars.clone();
        swapped.swap(i, i + 1);
        let cand: String = swapped.into_iter().collect();
        if let Some((_, freq)) = trie.get_exact(&cand) {
            candidates.push((cand, freq));
        }
    }

    // 2. Single-letter deletion (e.g. "thgat" with accidental 'g' -> "that")
    if len >= 4 {
        for i in 0..len {
            let mut del = chars.clone();
            del.remove(i);
            let cand: String = del.into_iter().collect();
            if let Some((_, freq)) = trie.get_exact(&cand) {
                candidates.push((cand, freq));
            }
        }
    }

    // 3. Substitution of QWERTY adjacent characters (e.g. "hellp" with 'p' next to 'o' -> "hello")
    for (i, &ch) in chars.iter().enumerate() {
        for &adj in get_qwerty_adjacent_keys(ch) {
            let mut sub = chars.clone();
            sub[i] = adj;
            let cand: String = sub.into_iter().collect();
            if let Some((_, freq)) = trie.get_exact(&cand) {
                candidates.push((cand, freq));
            }
        }
    }

    // 4. Single missing-letter insertion (e.g. "helo" -> "hello", "wrk" -> "work")
    // Skip expensive len*26 trie scan for likely Banglish words in English mode.
    if (3..=12).contains(&len) && word.is_ascii() && !is_likely_banglish_word(word) {
        let mut buf = String::with_capacity(len + 1);
        for i in 0..=len {
            let (prefix, suffix) = word.split_at(i);
            for ch in 'a'..='z' {
                buf.clear();
                buf.push_str(prefix);
                buf.push(ch);
                buf.push_str(suffix);
                if let Some((_, freq)) = trie.get_exact(&buf) {
                    // Slight discount vs direct substitution so exact-length matches win ties
                    candidates.push((buf.clone(), freq / 2));
                }
            }
        }
    }

    // Deduplicate by word keeping the highest frequency before LM/frequency scoring so
    // duplicate hits from multiple edit operations cannot occupy multiple top-4 slots.
    candidates.sort_unstable_by(|a, b| a.0.cmp(&b.0).then_with(|| b.1.cmp(&a.1)));
    candidates.dedup_by(|a, b| a.0 == b.0);

    // Rescore by frequency + English N-gram context LM (when context is available)
    if let Some(lm) = (!context_words.is_empty()).then(get_english_lm).flatten() {
        let prev1 = context_words.last().map(|s| s.to_lowercase());
        let prev2 = if context_words.len() >= 2 {
            Some(context_words[context_words.len() - 2].to_lowercase())
        } else {
            None
        };
        let mut scored: Vec<(String, i32)> = candidates
            .into_iter()
            .map(|(w, freq)| {
                let base = ((freq.max(1) as f32).ln() * 100.0) as i32;
                let lm_lp =
                    lm.score_candidate_fourgram(None, prev2.as_deref(), prev1.as_deref(), &w);
                let bonus = (lm_lp * 150.0) as i32;
                (w, base + bonus)
            })
            .collect();
        scored.sort_unstable_by_key(|a| std::cmp::Reverse(a.1));
        return scored.into_iter().map(|(w, _)| w).take(4).collect();
    }

    // Sort by frequency descending
    candidates.sort_unstable_by_key(|a| std::cmp::Reverse(a.1));
    candidates.into_iter().map(|(w, _)| w).take(4).collect()
}

/// Curated conversational English bigram phrases for immediate next-word suggestions.
pub const ENGLISH_PREDICTIVE_PAIRS: &[(&[&str], &[&str])] = &[
    (&["how"], &["are", "is", "about", "can", "do"]),
    (&["how", "are"], &["you", "things", "you doing"]),
    (&["thank"], &["you", "you so much"]),
    (&["thanks"], &["for", "a lot", "everyone"]),
    (&["what"], &["is", "are", "do", "about", "happened"]),
    (&["what", "is"], &["your", "the", "that", "this"]),
    (
        &["i"],
        &["am", "will", "have", "would", "think", "can", "want"],
    ),
    (
        &["i", "am"],
        &["fine", "doing", "working", "happy", "sorry"],
    ),
    (&["i", "have"], &["been", "a", "no", "to", "done"]),
    (&["you"], &["are", "can", "have", "will", "know", "need"]),
    (&["let"], &["me", "us", "it", "them"]),
    (&["nice"], &["to", "meeting", "day", "work"]),
    (
        &["good"],
        &["morning", "afternoon", "evening", "night", "luck", "job"],
    ),
    (&["see"], &["you", "later", "soon"]),
    (&["take"], &["care", "time", "your time"]),
    (&["looking"], &["forward", "for", "at"]),
    (
        &["please"],
        &["let", "find", "check", "help", "let me know"],
    ),
    (&["have"], &["a", "been", "to", "you"]),
    (&["do"], &["not", "you", "it"]),
    (&["it"], &["is", "was", "will", "would"]),
    (&["there"], &["is", "are", "was", "were"]),
    (&["where"], &["are", "is", "were"]),
    (&["who"], &["is", "are", "was"]),
    (&["why"], &["is", "are", "did", "not"]),
    (&["can"], &["you", "i", "we", "be"]),
    (&["could"], &["you", "we", "be", "not"]),
    (&["would"], &["you", "be", "like", "not"]),
    (&["will"], &["be", "you", "not", "do"]),
    (&["want"], &["to", "a", "some", "you"]),
    (&["need"], &["to", "a", "some", "help"]),
    (&["going"], &["to", "be", "on", "out"]),
    (&["i", "will"], &["be", "let", "check", "send"]),
    (&["i", "want"], &["to", "it", "you", "a"]),
    (&["i", "need"], &["to", "help", "some", "a"]),
    (&["let", "me"], &["know", "check", "see", "help"]),
    (&["thank", "you"], &["so much", "very much", "for"]),
    (&["happy"], &["birthday", "new year", "to"]),
    (&["on", "my"], &["way", "phone", "side"]),
    (&["in", "the"], &["morning", "evening", "same", "next"]),
    (&["for", "the"], &["first", "next", "help", "update"]),
];

/// Returns next-word predictions given preceding sentence tokens.
pub fn get_english_next_words(context: &[&str], limit: usize) -> Vec<String> {
    // Filter context to only ASCII words so preceding Bengali words don't confuse the English LM
    let ascii_context: Vec<&str> = context
        .iter()
        .copied()
        .filter(|w| w.is_ascii() && !w.trim().is_empty())
        .collect();

    if ascii_context.is_empty() {
        return vec!["I", "The", "How", "Thank", "What"]
            .into_iter()
            .take(limit)
            .map(|s| s.to_string())
            .collect();
    }

    let mut matches: Vec<String> = Vec::with_capacity(limit);

    // Normalize context to lowercase for pattern matching
    let lower_context: Vec<String> = ascii_context.iter().map(|s| s.to_lowercase()).collect();
    let lower_slices: Vec<&str> = lower_context.iter().map(|s| s.as_str()).collect();

    // 1. High-confidence conversational idioms/pairs
    for &(pattern, continuations) in ENGLISH_PREDICTIVE_PAIRS {
        if lower_slices.len() >= pattern.len() {
            let tail = &lower_slices[lower_slices.len() - pattern.len()..];
            if tail == pattern {
                for &cont in continuations {
                    if !matches.iter().any(|m| m.eq_ignore_ascii_case(cont)) {
                        matches.push(cont.to_string());
                    }
                }
            }
        }
    }

    // 2. Query English Language Model (LLM3 N-gram)
    if let Some(lm) = get_english_lm() {
        if lower_slices.len() >= 2 {
            let prev2 = lower_slices[lower_slices.len() - 2];
            let prev1 = lower_slices[lower_slices.len() - 1];
            for w in lm.get_next_words_trigram(prev2, prev1, limit) {
                if !matches.iter().any(|m| m.eq_ignore_ascii_case(&w)) {
                    matches.push(w);
                }
            }
            for w in lm.get_next_words(prev1, limit) {
                if !matches.iter().any(|m| m.eq_ignore_ascii_case(&w)) {
                    matches.push(w);
                }
            }
        } else if !lower_slices.is_empty() {
            let prev1 = lower_slices[lower_slices.len() - 1];
            for w in lm.get_next_words(prev1, limit) {
                if !matches.iter().any(|m| m.eq_ignore_ascii_case(&w)) {
                    matches.push(w);
                }
            }
        }
    }

    if matches.is_empty() {
        matches = vec!["the", "and", "to", "of", "a"]
            .into_iter()
            .map(|s| s.to_string())
            .collect();
    }

    matches.into_iter().take(limit).collect()
}

/// Decodes a swipe gesture (sequence of visited keys) into high-probability English dictionary words.
/// Uses start/end key bounding, QWERTY proximity tolerance, in-order subsequence verification,
/// and trie frequency weighting.
pub fn decode_english_glide(keys: &[String], limit: usize) -> Vec<String> {
    let trie = get_english_trie();
    decode_english_glide_with_trie(keys, trie.as_deref(), limit)
}

pub fn decode_english_glide_with_trie(
    keys: &[String],
    trie: Option<&PrefixTrie>,
    limit: usize,
) -> Vec<String> {
    if keys.len() < 2 {
        return Vec::new();
    }

    let path_chars: Vec<char> = keys
        .iter()
        .filter_map(|k| k.chars().next().map(|c| c.to_ascii_lowercase()))
        .collect();

    if path_chars.len() < 2 {
        return Vec::new();
    }

    let Some(&start_char) = path_chars.first() else {
        return Vec::new();
    };
    let Some(&end_char) = path_chars.last() else {
        return Vec::new();
    };

    let mut start_keys = vec![start_char];
    for &adj in get_qwerty_adjacent_keys(start_char) {
        if !start_keys.contains(&adj) {
            start_keys.push(adj);
        }
    }

    let mut end_keys = vec![end_char];
    for &adj in get_qwerty_adjacent_keys(end_char) {
        if !end_keys.contains(&adj) {
            end_keys.push(adj);
        }
    }

    let mut scored_candidates: Vec<(String, i64)> = Vec::new();

    if let Some(trie) = trie {
        for &sk in &start_keys {
            let prefix = sk.to_string();
            let entries = trie.find_prefix_entries(&prefix, 400);
            for (word, freq) in entries {
                if word.len() < 2 || word.len() > path_chars.len() + 3 {
                    continue;
                }
                let last_c = match word.chars().last() {
                    Some(c) => c.to_ascii_lowercase(),
                    None => continue,
                };
                if !end_keys.contains(&last_c) {
                    continue;
                }
                if matches_glide_subsequence(word, &path_chars) {
                    let mut score = freq as i64;
                    if word.starts_with(start_char) {
                        score += 5000;
                    }
                    if last_c == end_char {
                        score += 5000;
                    }
                    let len_diff = (word.len() as isize - path_chars.len() as isize).abs();
                    score -= (len_diff as i64) * 40;

                    if !scored_candidates.iter().any(|(w, _)| w == word) {
                        scored_candidates.push((word.to_string(), score));
                    }
                }
            }
        }
    }

    scored_candidates.sort_unstable_by_key(|a| std::cmp::Reverse(a.1));
    scored_candidates
        .into_iter()
        .take(limit)
        .map(|(w, _)| w)
        .collect()
}

/// Checks whether `word` can be traced as an in-order subsequence along `path_chars`,
/// accommodating consecutive repeated characters (e.g., 'll' in "hello").
fn matches_glide_subsequence(word: &str, path_chars: &[char]) -> bool {
    let mut path_idx = 0;
    let mut prev_char = '\0';
    for ch in word.chars() {
        let lower = ch.to_ascii_lowercase();
        if lower == prev_char {
            continue;
        }
        prev_char = lower;
        let mut matched = false;
        while path_idx < path_chars.len() {
            if path_chars[path_idx] == lower {
                path_idx += 1;
                matched = true;
                break;
            }
            path_idx += 1;
        }
        if !matched {
            return false;
        }
    }
    true
}

pub(crate) struct EnglishStrategy;

impl crate::layout::LayoutStrategy for EnglishStrategy {
    fn process_key(
        &self,
        key: &str,
        state: &mut crate::session::SessionState,
    ) -> Result<crate::session::TypingResult, crate::error::LekhaniError> {
        if state.is_private_field {
            return Ok(crate::session::TypingResult {
                preedit: String::new(),
                commit_text: Some(crate::probaho::nfc_normalize(key)),
                candidates: Vec::new(),
                cursor_position: 0,
            });
        }

        // If key is a word character (letters, apostrophe, hyphen)
        let is_word_char = key
            .chars()
            .all(|c| c.is_alphabetic() || c == '\'' || c == '-');
        if is_word_char {
            state.composing_buffer.push_str(key);
            let mut words_buf = [""; 16];
            let count =
                crate::session::get_context_words(&state.surrounding_context, &mut words_buf);
            let candidates = get_english_candidates_with_context(
                &state.composing_buffer,
                &words_buf[..count],
                5,
            );
            let len = state.composing_buffer.len() as u32;
            Ok(crate::session::TypingResult {
                preedit: state.composing_buffer.clone(),
                commit_text: None,
                candidates,
                cursor_position: len,
            })
        } else {
            // Punctuation, digits, or symbols: commit buffer + key
            if !state.composing_buffer.is_empty() {
                let mut committed = std::mem::take(&mut state.composing_buffer);
                state.composing_buffer = String::with_capacity(64);
                committed.push_str(key);
                state.append_to_context(&committed);

                let mut words_buf = [""; 16];
                let count =
                    crate::session::get_context_words(&state.surrounding_context, &mut words_buf);
                let words = &words_buf[..count];
                let next_words = get_english_next_words(words, 5);

                Ok(crate::session::TypingResult {
                    preedit: String::new(),
                    commit_text: Some(crate::probaho::nfc_normalize(&committed)),
                    candidates: next_words,
                    cursor_position: 0,
                })
            } else {
                Ok(crate::session::TypingResult {
                    preedit: String::new(),
                    commit_text: Some(crate::probaho::nfc_normalize(key)),
                    candidates: Vec::new(),
                    cursor_position: 0,
                })
            }
        }
    }

    fn resolve_space_commit(
        &self,
        raw: &str,
        _state: &mut crate::session::SessionState,
        chosen_candidate: Option<&str>,
    ) -> String {
        if let Some(cand) = chosen_candidate {
            crate::probaho::nfc_normalize(cand)
        } else {
            crate::probaho::nfc_normalize(raw)
        }
    }

    fn regenerate_candidates(
        &self,
        state: &crate::session::SessionState,
        input: &str,
    ) -> Vec<String> {
        let mut words_buf = [""; 16];
        let count = crate::session::get_context_words(&state.surrounding_context, &mut words_buf);
        get_english_candidates_with_context(input, &words_buf[..count], 5)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_trie() -> PrefixTrie {
        let mut trie = PrefixTrie::new();
        trie.insert_bulk_weighted(vec![
            ("the".to_string(), 100000),
            ("that".to_string(), 90000),
            ("than".to_string(), 85000),
            ("thanks".to_string(), 80000),
            ("thank".to_string(), 75000),
            ("hello".to_string(), 70000),
            ("help".to_string(), 65000),
            ("held".to_string(), 60000),
            ("world".to_string(), 55000),
            ("word".to_string(), 50000),
        ]);
        trie.ensure_sorted();
        trie
    }

    #[test]
    fn test_casing_preservation() {
        assert_eq!(match_casing("hello", "world"), "world");
        assert_eq!(match_casing("Hello", "world"), "World");
        assert_eq!(match_casing("HELLO", "world"), "WORLD");
    }

    #[test]
    fn test_prefix_candidates() {
        let trie = sample_trie();
        let cands = get_english_candidates_with_trie("th", Some(&trie), 5);
        assert_eq!(cands[0], "th"); // verbatim buffer
        assert!(cands.contains(&"the".to_string()));
        assert!(cands.contains(&"that".to_string()));
    }

    #[test]
    fn test_qwerty_proximity_autocorrect() {
        let trie = sample_trie();
        // Typo: "hellp" instead of "hello" ('p' adjacent to 'o')
        let cands = get_english_candidates_with_trie("hellp", Some(&trie), 5);
        assert_eq!(cands[0], "hello"); // auto-corrected to Slot 0!
        assert_eq!(cands[1], "hellp"); // verbatim retained as fallback

        // Short 3-letter OOV tokens/slang must stay verbatim at Slot 0
        let short_cands = get_english_candidates_with_trie("thf", Some(&trie), 5);
        assert_eq!(short_cands[0], "thf");
    }

    #[test]
    fn test_transposition_autocorrect() {
        let trie = sample_trie();
        // Typo: "taht" instead of "that"
        let cands = get_english_candidates_with_trie("taht", Some(&trie), 5);
        assert_eq!(cands[0], "that"); // auto-corrected to Slot 0!
        assert_eq!(cands[1], "taht"); // verbatim retained as fallback
    }

    #[test]
    fn test_next_word_predictions() {
        let next1 = get_english_next_words(&["how", "are"], 3);
        assert!(next1.contains(&"you".to_string()));

        let next2 = get_english_next_words(&["thank"], 3);
        assert!(next2.contains(&"you".to_string()));
    }

    #[test]
    fn test_glide_decoding_subsequence() {
        let trie = sample_trie();
        // User swiped across: h -> j -> u -> i -> e -> r -> l -> o (for "hello")
        let gesture = vec![
            "h".to_string(),
            "j".to_string(),
            "e".to_string(),
            "r".to_string(),
            "l".to_string(),
            "o".to_string(),
        ];
        let cands = decode_english_glide_with_trie(&gesture, Some(&trie), 5);
        assert!(!cands.is_empty());
        assert_eq!(cands[0], "hello");

        // Gesture: w -> e -> r -> t -> y -> u -> i -> o -> r -> l -> d (for "world")
        let gesture_world = vec![
            "w".to_string(),
            "e".to_string(),
            "o".to_string(),
            "r".to_string(),
            "l".to_string(),
            "d".to_string(),
        ];
        let cands_world = decode_english_glide_with_trie(&gesture_world, Some(&trie), 5);
        assert!(!cands_world.is_empty());
        assert_eq!(cands_world[0], "world");
    }

    #[test]
    fn test_english_lm_predictions() {
        if let Some(lm) = get_english_lm() {
            println!(
                "Loaded English LM unigrams: {}, bigrams: {}, trigrams: {}",
                lm.unigram_count(),
                lm.bigram_count(),
                lm.trigram_count()
            );
            let next = get_english_next_words(&["how", "are"], 5);
            println!("ENGLISH LM 'how are' -> {:?}", next);
            assert!(next.contains(&"you".to_string()));
        }
    }

    #[test]
    fn test_banglish_not_overwritten_by_english_autocorrect() {
        let mut trie = PrefixTrie::new();
        trie.insert_bulk_weighted(vec![
            ("tummy".to_string(), 8000),
            ("halo".to_string(), 8000),
            ("time".to_string(), 10000),
            ("world".to_string(), 10000),
        ]);
        trie.ensure_sorted();

        for banglish in [
            "tumi", "bhalo", "korbo", "accha", "korsi", "kortesi", "korbona", "amdr", "thikase",
        ] {
            let cands = get_english_candidates_with_trie(banglish, Some(&trie), 5);
            assert_eq!(
                cands.first().map(String::as_str),
                Some(banglish),
                "Banglish '{banglish}' must stay at Slot 0, got {:?}",
                cands
            );
        }

        // Real English typo still promotes to Slot 0
        let typo_cands = get_english_candidates_with_trie("wrold", Some(&trie), 5);
        assert_eq!(typo_cands.first().map(String::as_str), Some("world"));

        // Expressive elongations must stay at Slot 0
        for elong in ["hiiii", "naaa", "plzzz"] {
            let cands = get_english_candidates_with_trie(elong, Some(&trie), 5);
            assert_eq!(
                cands.first().map(String::as_str),
                Some(elong),
                "Elongation '{elong}' must stay at Slot 0, got {:?}",
                cands
            );
        }
    }
}

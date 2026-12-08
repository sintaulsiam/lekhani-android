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

fn resolve_lps_candidates(state: &SessionState, input: &str) -> Vec<String> {
    if let Some((_primary, mut clitic_cands)) = crate::avro::stage_bilingual_clitics(input) {
        if state.is_private_field {
            clitic_cands.retain(|c| c != input);
        }
        return clitic_cands;
    }

    let engine = get_lps_engine();
    let (lps_cands, _) = engine.parse(input);
    let mut candidates: Vec<String> = Vec::with_capacity(lps_cands.len().min(24) + 4);
    for c in lps_cands {
        let norm = crate::probaho::nfc_normalize(&c.text);
        if !norm.is_empty() && !candidates.contains(&norm) {
            candidates.push(norm);
        }
    }

    let db = crate::session::get_core_database();
    let lower = input.to_lowercase();

    if let Some(alias) = crate::avro::common_phonetic_override(&lower) {
        let alias_norm = crate::probaho::nfc_normalize(alias);
        if !candidates.contains(&alias_norm) {
            candidates.insert(0, alias_norm);
        }
    }
    if let Some(ov) = db
        .lookup_override_inflected(input)
        .or_else(|| db.lookup_override_inflected(&lower))
    {
        for (w, _) in ov {
            let w_norm = crate::probaho::nfc_normalize(&w);
            if !w_norm.is_empty() && !candidates.contains(&w_norm) {
                candidates.push(w_norm);
            }
        }
    }

    // Zero-context dictionary & corpus frequency ranking (so "bari" -> "বাড়ি", "shomoy" -> "সময়")
    if candidates.len() > 1 {
        let alias_match = crate::avro::common_phonetic_override(&lower);
        candidates.sort_by(|a, b| {
            let a_alias = alias_match == Some(a.as_str());
            let b_alias = alias_match == Some(b.as_str());
            let a_dict = db.is_exact_dictionary_word(a) || db.trie.contains_exact(a);
            let b_dict = db.is_exact_dictionary_word(b) || db.trie.contains_exact(b);
            let a_freq = db.get_frequency(a);
            let b_freq = db.get_frequency(b);
            b_alias
                .cmp(&a_alias)
                .then_with(|| b_dict.cmp(&a_dict))
                .then_with(|| b_freq.cmp(&a_freq))
        });
    }

    // Bidirectional Pragyan AI context-aware ranking when surrounding text is available
    if candidates.len() > 1
        && (!state.surrounding_context.is_empty() || !state.right_context.is_empty())
    {
        let mut words_buf = [""; 16];
        let count = crate::session::get_context_words(&state.surrounding_context, &mut words_buf);
        let context_words = &words_buf[..count];
        let right_word = state.right_context.split_whitespace().next();
        if count > 0 || right_word.is_some() {
            let scorer = crate::session::get_context_scorer();
            scorer.rank_candidates_in_place_bidirectional(
                context_words,
                right_word,
                &mut candidates,
            );
        }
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
                let norm = crate::probaho::nfc_normalize(&choice);
                if let Some(pos) = candidates.iter().position(|c| c == &norm) {
                    candidates.remove(pos);
                }
                candidates.insert(0, norm);
            }
        }
    }

    // Cap combinatorial noise to top 7 Bengali candidates + optional verbatim input
    if candidates.len() > 7 {
        candidates.truncate(7);
    }
    if !state.is_private_field && !candidates.iter().any(|c| c == input) {
        candidates.push(input.to_string());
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
            candidates
                .first()
                .cloned()
                .unwrap_or_else(|| raw.to_string())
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

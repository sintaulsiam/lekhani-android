//! Shared post-processing pipeline for phonetic layouts (Avro & LPS).
//!
//! Converging context ranking, duplicate/twin noise pruning, and emoji hint hygiene into
//! one module prevents drift between layouts while preserving layout-specific invariants
//! (such as LPS Slot 1 raw Latin and Classic deterministic Slot 0).

use crate::avro_helpers::{
    apply_emoji_hint_hygiene, lookup_bigram_memory, prune_unreduced_duplicate_noise,
};

/// Resolves a learned preference for `raw`, preferring `(prev_word, input)` bigram memory
/// before falling back to the global `candidate_memory` / `input_error` store.
pub(crate) fn lookup_preferred_candidate(
    db: &lekhani_core::PhoneticDatabase,
    prev_word: Option<&str>,
    raw: &str,
    lower: &str,
) -> Option<String> {
    if raw.chars().count() <= 2 {
        return None;
    }
    lookup_bigram_memory(prev_word, raw, lower).or_else(|| {
        db.learner.read().ok().and_then(|learner| {
            learner
                .lookup_input_error(raw)
                .or_else(|| learner.lookup_input_error(lower))
                .map(str::to_string)
                .or_else(|| {
                    learner
                        .candidate_memory
                        .get(raw)
                        .or_else(|| learner.candidate_memory.get(lower))
                        .cloned()
                })
        })
    })
}

/// Runs bidirectional LM rescoring whenever either left OR right context is present.
pub(crate) fn apply_bidirectional_context_ranking(
    context_words: &[&str],
    right_word: Option<&str>,
    candidates: &mut [String],
) {
    if (context_words.is_empty() && right_word.is_none()) || candidates.len() <= 1 {
        return;
    }
    let scorer = crate::session::get_context_scorer();
    scorer.rank_candidates_in_place_bidirectional(context_words, right_word, candidates);
}

/// Applies the shared candidate hygiene passes (non-dictionary duplicate/twin noise pruning
/// and trailing emoji hint policy) uniformly across Avro Smart and LPS Smart.
pub(crate) fn finalize_smart_candidates(
    db: &lekhani_core::PhoneticDatabase,
    is_classic: bool,
    is_private: bool,
    candidates: &mut Vec<String>,
) {
    prune_unreduced_duplicate_noise(db, candidates);
    apply_emoji_hint_hygiene(db, is_classic, is_private, candidates);
}

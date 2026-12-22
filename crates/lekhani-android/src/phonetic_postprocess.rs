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

/// Lightweight incremental prefix cursor ("phone-book bookmark") for active composing words.
///
/// When a new prefix extends the previous one (`new.starts_with(prev)`), and the previous
/// trie query returned fewer than `limit` entries (meaning it was exhaustive), we narrow the
/// previous result set directly in RAM instead of re-traversing the trie from root.
/// On Backspace, we step straight back to the matching saved frame in O(1).
type PrefixFrame = (String, usize, bool, Vec<(String, u32)>);

#[derive(Default)]
pub(crate) struct IncrementalPrefixCursor {
    frames: Vec<PrefixFrame>,
}

impl IncrementalPrefixCursor {
    const MAX_FRAMES: usize = 24;

    pub(crate) fn lookup_or_query(
        &mut self,
        db: &lekhani_core::PhoneticDatabase,
        stem: &str,
        limit: usize,
    ) -> Vec<(String, u32)> {
        // 1. Exact frame hit (e.g. Backspace stepped back onto a previously queried stem).
        if let Some(pos) = self
            .frames
            .iter()
            .rposition(|(k, l, _, _)| k == stem && *l == limit)
        {
            self.frames.truncate(pos + 1);
            return self.frames[pos].3.clone();
        }

        // 2. Incremental narrowing: if previous frame was exhaustive (`!truncated`) and `stem`
        //    extends it, filter its hits directly in RAM without touching the trie root.
        if let Some((prev_stem, prev_limit, truncated, prev_hits)) = self.frames.last() {
            if !*truncated && *prev_limit >= limit && stem.starts_with(prev_stem.as_str()) {
                let narrowed: Vec<(String, u32)> = prev_hits
                    .iter()
                    .filter(|(w, _)| w.starts_with(stem))
                    .take(limit)
                    .cloned()
                    .collect();
                if self.frames.len() >= Self::MAX_FRAMES {
                    self.frames.remove(0);
                }
                self.frames
                    .push((stem.to_string(), limit, false, narrowed.clone()));
                return narrowed;
            }
        }

        // 3. Different word / jump / paste: start a fresh bookmark frame.
        if !self
            .frames
            .last()
            .is_some_and(|(prev, _, _, _)| stem.starts_with(prev.as_str()))
        {
            self.frames.clear();
        }
        let fresh: Vec<(String, u32)> = db
            .trie
            .find_prefix_entries(stem, limit)
            .into_iter()
            .map(|(w, f)| (w.to_string(), f))
            .collect();
        let truncated = fresh.len() >= limit;
        if self.frames.len() >= Self::MAX_FRAMES {
            self.frames.remove(0);
        }
        self.frames
            .push((stem.to_string(), limit, truncated, fresh.clone()));
        fresh
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_incremental_prefix_cursor_append_backspace_and_reset() {
        let db = crate::session::get_core_database();
        let mut cursor = IncrementalPrefixCursor::default();
        let h1 = cursor.lookup_or_query(&db, "বিদ্যু", 10);
        assert!(h1.iter().any(|(w, _)| w == "বিদ্যুৎ"));
        let h2 = cursor.lookup_or_query(&db, "বিদ্যুৎ", 10);
        assert!(h2.iter().all(|(w, _)| w.starts_with("বিদ্যুৎ")));
        // Backspace pops straight back to cached frame
        let h_back = cursor.lookup_or_query(&db, "বিদ্যু", 10);
        assert_eq!(h_back, h1);
        // Unrelated word resets bookmark stack cleanly
        let h_new = cursor.lookup_or_query(&db, "আম", 5);
        assert!(!h_new.is_empty());
        assert_eq!(cursor.frames.len(), 1);
    }
}

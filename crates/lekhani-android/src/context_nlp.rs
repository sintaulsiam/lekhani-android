use crate::session::{
    get_context_scorer, is_honorific_shift_internal, CandidateTopicAnnotation,
    TopicDisambiguationResult,
};

pub(crate) fn is_honorific_shift(typed: &str, candidate: &str) -> bool {
    is_honorific_shift_internal(typed, candidate)
}

pub(crate) fn get_verb_honorific_paradigm(verb: &str) -> Vec<String> {
    let clean = crate::probaho::nfc_normalize(verb.trim());
    let mut results = Vec::new();
    if let Some(formal) = lekhani_ai::AnvayaAgreementEngine::synthesize_concordant_verb(
        &clean,
        lekhani_ai::HonorificRegister::FormalHonorific,
    ) {
        results.push(formal.to_string());
    }
    if let Some(familiar) = lekhani_ai::AnvayaAgreementEngine::synthesize_concordant_verb(
        &clean,
        lekhani_ai::HonorificRegister::Familiar,
    ) {
        let s = familiar.to_string();
        if !results.contains(&s) {
            results.push(s);
        }
    }
    if let Some(intimate) = lekhani_ai::AnvayaAgreementEngine::synthesize_concordant_verb(
        &clean,
        lekhani_ai::HonorificRegister::Intimate,
    ) {
        let s = intimate.to_string();
        if !results.contains(&s) {
            results.push(s);
        }
    }
    results
}

pub(crate) fn disambiguate_homophone(
    surrounding_context: &str,
    cand_a: String,
    cand_b: String,
) -> Option<TopicDisambiguationResult> {
    let tokens: Vec<&str> = if surrounding_context.is_empty() {
        Vec::new()
    } else {
        surrounding_context.split_whitespace().collect()
    };
    if tokens.is_empty() {
        return None;
    }

    let scorer = get_context_scorer();
    let (winner, delta, domain_hint) =
        scorer.disambiguate_homophone_with_domain_by_topic(&tokens, &cand_a, &cand_b)?;

    let winner_str = winner.to_string();
    let domain_hint_str = domain_hint.map(|s| s.to_string());
    let runner_up = if winner_str == cand_a { cand_b } else { cand_a };
    Some(TopicDisambiguationResult {
        winner: winner_str,
        runner_up,
        confidence: delta,
        domain_hint: domain_hint_str,
    })
}

pub(crate) fn annotate_candidate_topics(
    surrounding_context: &str,
    candidates: Vec<String>,
) -> Vec<CandidateTopicAnnotation> {
    if candidates.is_empty() {
        return Vec::new();
    }

    let scorer = get_context_scorer();
    let tokens: Vec<&str> = if surrounding_context.is_empty() {
        Vec::new()
    } else {
        surrounding_context.split_whitespace().collect()
    };

    let topic_vec = if !tokens.is_empty() {
        Some(scorer.compute_topic_vector(&tokens))
    } else {
        None
    };

    candidates
        .into_iter()
        .map(|cand| {
            let info = lekhani_ai::lookup_homophone_info(&cand);
            let (homophone_partner, domain_hint) = match info {
                Some((partner, hint)) => (Some(partner.to_string()), Some(hint.to_string())),
                None => (None, None),
            };

            let is_topic_winner =
                if let (Some(ref topic), Some(ref partner)) = (&topic_vec, &homophone_partner) {
                    topic
                        .disambiguate(&cand, partner, scorer.embeddings())
                        .map(|(winner, _)| winner == cand)
                        .unwrap_or(false)
                } else {
                    false
                };

            CandidateTopicAnnotation {
                candidate: cand,
                homophone_partner,
                domain_hint,
                is_topic_winner,
            }
        })
        .collect()
}

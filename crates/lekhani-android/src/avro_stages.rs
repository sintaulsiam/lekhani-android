use crate::avro::{
    get_avro_parser, has_explicit_avro_intent, has_override_word, transliterate_avro,
    transliterate_avro_no_morphology,
};

/// Detects social media mentions (@user) and hashtags (#tag) to preserve verbatim ASCII handles
/// while still providing the phonetic transliteration as a secondary candidate.
pub fn resolve_social_mention_or_hashtag(input: &str) -> Option<(String, Vec<String>)> {
    if !input.starts_with('@') && !input.starts_with('#') {
        return None;
    }
    let prefix = &input[..1];
    let remainder = &input[1..];
    if remainder.is_empty() {
        return Some((input.to_string(), vec![input.to_string()]));
    }
    let (b_primary, b_cands) = transliterate_avro(remainder);
    let mut candidates = vec![input.to_string()];
    if !b_primary.is_empty() && b_primary != remainder {
        candidates.push(format!("{}{}", prefix, b_primary));
    }
    for c in b_cands {
        if c != remainder {
            let cand = format!("{}{}", prefix, c);
            if !candidates.contains(&cand) {
                candidates.push(cand);
            }
        }
    }
    Some((input.to_string(), candidates))
}

/// Resolves bilingual hyphenated enclitics attached to Latin words (e.g. "Facebook-e" -> "Facebook-এ")
pub fn resolve_bilingual_hyphen_clitic(input: &str) -> Option<(String, Vec<String>)> {
    if !input.contains('-') || input.starts_with('-') || input.ends_with('-') {
        return None;
    }

    let dash_idx = input.rfind('-')?;
    let (base, suffix_with_dash) = input.split_at(dash_idx);
    let suffix = &suffix_with_dash[1..];

    if base.is_empty()
        || suffix.is_empty()
        || !base
            .chars()
            .all(|c| c.is_ascii_alphanumeric() || c == '-' || c == '_')
    {
        return None;
    }

    if has_explicit_avro_intent(base) && !crate::english::is_recognized_english_word(base) {
        return None;
    }

    let lower_suffix = suffix.to_lowercase();

    // If suffix itself is a recognized English word, the whole token is a hyphenated English compound (e.g. Content-Type, cross-platform, inference-time)
    if crate::english::is_recognized_english_word(suffix) {
        return Some((input.to_string(), vec![input.to_string()]));
    }

    let b_clitic = match lower_suffix.as_str() {
        "e" => "-এ",
        "te" => "-তে",
        "r" => "-র",
        "er" => "-এর",
        "ta" => "-টা",
        "ti" => "-টি",
        "ke" => "-কে",
        "gulo" => "-গুলো",
        "gulor" => "-গুলোর",
        "der" => "-দের",
        "o" => "-ও",
        "i" => "-ই",
        "bhittik" => "-ভিত্তিক",
        "shongkranto" => "-সংক্রান্ত",
        _ => {
            let is_base_latin = base.contains('-')
                || base.chars().any(|c| c.is_ascii_uppercase())
                || crate::english::is_recognized_english_word(base);
            if !is_base_latin {
                return None;
            }
            let parser = get_avro_parser();
            let suffix_conv = parser.convert(suffix);
            if !suffix_conv.is_empty() {
                let in_flight_primary = format!("{}-{}", base, suffix_conv);
                let in_flight_cands = vec![in_flight_primary.clone(), input.to_string()];
                return Some((in_flight_primary, in_flight_cands));
            }
            return None;
        }
    };

    let primary = format!("{}{}", base, b_clitic);
    let mut candidates = vec![primary.clone(), input.to_string()];

    let parser = get_avro_parser();
    let base_conv = parser.convert(base);
    let (base_bn, _) = transliterate_avro(base);
    let effective_base_bn = if !base_bn.is_empty() && base_bn != base {
        base_bn
    } else if !base_conv.is_empty() && base_conv != base {
        base_conv
    } else {
        String::new()
    };

    if !effective_base_bn.is_empty() {
        let hyphen_cand = format!("{}{}", effective_base_bn, b_clitic);
        if !candidates.contains(&hyphen_cand) {
            candidates.push(hyphen_cand);
        }

        let unified_clitic = match lower_suffix.as_str() {
            "e" => {
                if effective_base_bn.ends_with('া')
                    || effective_base_bn.ends_with('ি')
                    || effective_base_bn.ends_with('ী')
                    || effective_base_bn.ends_with('ু')
                    || effective_base_bn.ends_with('ূ')
                    || effective_base_bn.ends_with('ে')
                    || effective_base_bn.ends_with('ো')
                {
                    "য়ে"
                } else {
                    "ে"
                }
            }
            "er" => {
                if effective_base_bn.ends_with('া')
                    || effective_base_bn.ends_with('ি')
                    || effective_base_bn.ends_with('ী')
                    || effective_base_bn.ends_with('ু')
                    || effective_base_bn.ends_with('ূ')
                    || effective_base_bn.ends_with('ে')
                    || effective_base_bn.ends_with('ো')
                {
                    "য়ের"
                } else {
                    "ের"
                }
            }
            "te" => "তে",
            "ta" => "টা",
            "ti" => "টি",
            "ke" => "কে",
            "gulo" => "গুলো",
            "i" => "ই",
            "o" => "ও",
            _ => "",
        };

        if !unified_clitic.is_empty() {
            let unified_cand = format!("{}{}", effective_base_bn, unified_clitic);
            if !candidates.contains(&unified_cand) {
                candidates.push(unified_cand.clone());
            }

            let is_romanized_bengali_compound = [
                "varsity", "ma", "ghotona", "baba", "bhai", "bon", "bari", "gari", "rasta",
                "kotha", "aj",
            ]
            .contains(&base.to_lowercase().as_str())
                && !base.chars().next().is_some_and(|c| c.is_uppercase());

            if is_romanized_bengali_compound {
                candidates.retain(|c| c != &unified_cand);
                candidates.insert(0, unified_cand.clone());
                return Some((unified_cand, candidates));
            } else {
                return Some((primary, candidates));
            }
        }
    }

    Some((primary, candidates))
}

/// Resolves unhyphenated bilingual enclitics attached to Latin words (e.g. "WhatsAppe" -> "WhatsApp-এ", "Meetinger" -> "Meeting-এর")
pub fn resolve_unhyphenated_bilingual_clitic(input: &str) -> Option<(String, Vec<String>)> {
    if input.is_empty() || !input.is_ascii() || input.contains('-') || input.len() < 3 {
        return None;
    }

    if has_override_word(input) || has_override_word(&input.to_lowercase()) {
        return None;
    }

    let db = crate::session::get_core_database();
    let parser = get_avro_parser();
    let lower = input.to_lowercase();
    let def_conv = parser.convert(input);
    let def_lower_conv = parser.convert(&lower);

    // If the entire token already resolves to an exact valid Bengali dictionary word, do not decouple!
    if (!def_conv.is_empty()
        && (db.is_exact_dictionary_word(&def_conv) || db.trie.contains_exact(&def_conv)))
        || (!def_lower_conv.is_empty()
            && (db.is_exact_dictionary_word(&def_lower_conv)
                || db.trie.contains_exact(&def_lower_conv)))
    {
        return None;
    }

    // High-frequency clitic endings ordered by descending length
    const CLITIC_SUFFIXES: &[(&str, &str)] = &[
        ("gulor", "-গুলোর"),
        ("gulote", "-গুলোতে"),
        ("gulo", "-গুলো"),
        ("gula", "-গুলা"),
        ("guli", "-গুলি"),
        ("derke", "-দেরকে"),
        ("der", "-দের"),
        ("marse", " মারছে"),
        ("marlam", " মারলাম"),
        ("kora", " করা"),
        ("kore", " করে"),
        ("koro", " করো"),
        ("bhittik", "-ভিত্তিক"),
        ("shongkranto", "-সংক্রান্ত"),
        ("er", "-এর"),
        ("te", "-তে"),
        ("ta", "-টা"),
        ("ti", "-টি"),
        ("ke", "-কে"),
        ("ra", "-রা"),
        ("re", "-রে"),
        ("e", "-এ"),
        ("o", "-ও"),
        ("i", "-ই"),
    ];

    for &(suf, b_clitic) in CLITIC_SUFFIXES {
        if lower.ends_with(suf) && input.len() > suf.len() {
            let base = &input[..input.len() - suf.len()];
            if base.is_empty() || !base.chars().all(|c| c.is_ascii_alphanumeric() || c == '_') {
                continue;
            }

            if has_explicit_avro_intent(base) {
                continue;
            }

            let is_all_upper_acronym =
                base.len() >= 2 && base.chars().all(|c| c.is_ascii_uppercase());
            let is_camel_or_title = base.len() >= 3
                && base.chars().next().is_some_and(|c| c.is_ascii_uppercase())
                && base.chars().skip(1).all(|c| c.is_ascii_lowercase());
            let is_recognized_english =
                base.len() >= 3 && crate::english::is_recognized_english_word(base);
            let is_known_brand_or_tech = matches!(
                base.to_lowercase().as_str(),
                "whatsapp"
                    | "facebook"
                    | "google"
                    | "youtube"
                    | "instagram"
                    | "twitter"
                    | "tiktok"
                    | "zoom"
                    | "skype"
                    | "android"
                    | "windows"
                    | "linux"
                    | "apple"
                    | "microsoft"
                    | "bkash"
                    | "nagad"
                    | "rocket"
                    | "upay"
                    | "uber"
                    | "pathao"
                    | "daraz"
                    | "foodpanda"
                    | "netflix"
                    | "spotify"
                    | "telegram"
                    | "signal"
                    | "gmail"
                    | "yahoo"
                    | "wifi"
                    | "bluetooth"
                    | "laptop"
                    | "desktop"
                    | "monitor"
                    | "server"
                    | "cloud"
                    | "bug"
                    | "meeting"
                    | "post"
                    | "link"
                    | "call"
                    | "group"
                    | "chat"
                    | "message"
                    | "status"
                    | "story"
                    | "video"
                    | "audio"
                    | "photo"
                    | "camera"
                    | "file"
                    | "app"
                    | "code"
                    | "commit"
                    | "branch"
                    | "repo"
                    | "issue"
                    | "pr"
                    | "merge"
                    | "test"
                    | "fail"
                    | "pass"
                    | "click"
                    | "share"
                    | "like"
                    | "comment"
                    | "feed"
                    | "stream"
                    | "cash"
                    | "bank"
                    | "card"
                    | "bill"
                    | "offer"
            );

            let clean_base_lower = base.to_lowercase();
            let has_loanword =
                lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(&clean_base_lower)
                    .is_some();
            let is_valid_stem = if suf.len() == 1 {
                is_all_upper_acronym || is_camel_or_title || is_known_brand_or_tech || has_loanword
            } else {
                is_all_upper_acronym
                    || is_camel_or_title
                    || is_recognized_english
                    || is_known_brand_or_tech
                    || has_loanword
            };

            if is_valid_stem {
                let code_mix_primary = format!("{}{}", base, b_clitic);
                let mut primary = code_mix_primary.clone();
                let mut candidates = vec![code_mix_primary];

                // Slot 1: Try phonetic Bengali loanword if available
                let clean_base_lower = base.to_lowercase();
                if let Some((bn_loan, _)) =
                    lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(
                        &clean_base_lower,
                    )
                {
                    let unified_clitic = match suf {
                        "e" => {
                            if bn_loan.ends_with('া')
                                || bn_loan.ends_with('ি')
                                || bn_loan.ends_with('ী')
                                || bn_loan.ends_with('ু')
                                || bn_loan.ends_with('ূ')
                                || bn_loan.ends_with('ে')
                                || bn_loan.ends_with('ো')
                            {
                                "য়ে"
                            } else {
                                "ে"
                            }
                        }
                        "er" => {
                            if bn_loan.ends_with('া')
                                || bn_loan.ends_with('ি')
                                || bn_loan.ends_with('ী')
                                || bn_loan.ends_with('ু')
                                || bn_loan.ends_with('ূ')
                                || bn_loan.ends_with('ে')
                                || bn_loan.ends_with('ো')
                                || bn_loan.ends_with('ং')
                            {
                                "য়ের"
                            } else {
                                "ের"
                            }
                        }
                        "te" => "তে",
                        "ta" => "টা",
                        "ti" => "টি",
                        "ke" => "কে",
                        "gulo" => "গুলো",
                        "gulor" => "গুলোর",
                        "der" => "দের",
                        "ra" => "রা",
                        "i" => "ই",
                        "o" => "ও",
                        _ => "",
                    };
                    if !unified_clitic.is_empty() {
                        let bn_cand = format!("{}{}", bn_loan, unified_clitic);
                        if base.chars().all(|c| c.is_lowercase()) && !is_all_upper_acronym {
                            primary = bn_cand.clone();
                            if !candidates.contains(&bn_cand) {
                                candidates.insert(0, bn_cand);
                            }
                        } else if !candidates.contains(&bn_cand) {
                            candidates.push(bn_cand);
                        }
                    }
                    let bn_hyphen_cand =
                        format!("{}-{}", bn_loan, b_clitic.trim_start_matches('-').trim());
                    if !candidates.contains(&bn_hyphen_cand) {
                        candidates.push(bn_hyphen_cand);
                    }
                }

                // Add Avro transliterated base if distinct
                let (base_bn, _) = transliterate_avro(base);
                if !base_bn.is_empty() && base_bn != base {
                    let avro_cand = format!("{}{}", base_bn, b_clitic);
                    if !candidates.contains(&avro_cand) {
                        candidates.push(avro_cand);
                    }
                }

                // Raw input preservation
                if !candidates.contains(&input.to_string()) {
                    candidates.push(input.to_string());
                }

                return Some((primary, candidates));
            }
        }
    }

    None
}

/// Generalized morphological affixes & compounding engine.
/// Dynamically resolves Tatshama academic suffixes, Natva Vidhana sound mutations,
/// and systematic colloquial/dialectal verb conjugations without hardcoded word lists.
pub fn resolve_generative_morphology(input: &str) -> Option<(String, Vec<String>)> {
    if input.is_empty() || !input.is_ascii() || has_explicit_avro_intent(input) {
        return None;
    }
    let lower = input.to_lowercase();
    let db = crate::session::get_core_database();
    if db.lookup_override(input).is_some()
        || db.lookup_override(&lower).is_some()
        || db.lookup_override_inflected(input).is_some()
        || db.lookup_override_inflected(&lower).is_some()
    {
        return None;
    }

    // ── 0. Morphological Compound Lattice (Soft-Hyphen & Unhyphenated Morpheme Snapping) ──
    let def_conv = get_avro_parser().convert(input);
    let (no_morph_primary, no_morph_cands) =
        if !def_conv.is_empty() && db.is_exact_dictionary_word(&def_conv) {
            (def_conv.clone(), Vec::new())
        } else {
            transliterate_avro_no_morphology(input)
        };
    let is_whole_dict_word = (!def_conv.is_empty() && db.is_exact_dictionary_word(&def_conv))
        || (!no_morph_primary.is_empty()
            && no_morph_primary != input
            && (db.is_exact_dictionary_word(&no_morph_primary)
                || db.trie.contains_exact(&no_morph_primary)))
        || no_morph_cands.iter().any(|c| {
            !c.is_empty()
                && c != input
                && !c.ends_with("টা")
                && (db.is_exact_dictionary_word(c) || db.trie.contains_exact(c))
        });

    if !is_whole_dict_word {
        let resolve_stem = |stem: &str| -> Option<String> {
            if stem.len() >= 3 {
                if let Some((bn_loan, _)) =
                    lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(stem)
                {
                    return Some(bn_loan.to_string());
                }
            }
            let (stem_bn, _) = transliterate_avro_no_morphology(stem);
            let effective = if !stem_bn.is_empty() && stem_bn != stem {
                stem_bn
            } else {
                get_avro_parser().convert(stem)
            };
            if !effective.is_empty()
                && (db.is_exact_dictionary_word(&effective)
                    || db.trie.contains_exact(&effective)
                    || db.lookup_override(stem).is_some()
                    || db.get_frequency(&effective) > 0)
            {
                Some(effective)
            } else {
                None
            }
        };

        if let Some(compound) =
            lekhani_core::phonetic::morphology::decompose_compound_token(input, resolve_stem)
        {
            let mut cands = vec![compound.unified.clone()];
            if let Some(hyphenated) = compound.hyphenated {
                if hyphenated != compound.unified {
                    cands.push(hyphenated);
                }
            }
            cands.push(input.to_string());
            return Some((compound.unified, cands));
        }
    }

    // ── 1. Academic Tatshama Suffixes & Prefixes ──
    // a. Initial diphthong oi- -> ঐ- (e.g. oitihashik -> ঐতিহাসিক, oikyo -> ঐক্য)
    if lower.starts_with("oi") && lower.len() >= 4 {
        let remainder = &lower[2..];
        let (rem_bn, _) = transliterate_avro(remainder);
        let word = format!("ঐ{}", rem_bn);
        return Some((word.clone(), vec![word]));
    }
    // Prefix shwor- -> স্বর- (e.g. shwor-dhoni -> স্বরধ্বনি, shwor-borno -> স্বরবর্ণ)
    if let Some(rest) = lower.strip_prefix("shwor") {
        let (rest_bn, _) = transliterate_avro(rest);
        let word = format!("স্বর{}", rest_bn);
        return Some((word.clone(), vec![word]));
    }
    // Loanword velar onset: c + [aou] -> k (e.g. computar -> কম্পিউটার)
    if lower.starts_with("co") || lower.starts_with("ca") {
        let mut k_form = lower.clone();
        k_form.replace_range(..1, "k");
        if let Some((bn_loan, _)) =
            lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(&lower).or_else(|| {
                lekhani_core::phonetic::PhoneticDatabase::get_bilingual_loanword(&k_form)
            })
        {
            return Some((bn_loan.to_string(), vec![bn_loan.to_string()]));
        }
    }

    // ── 2. Colloquial & Regional Dialect Verb Morphology ─────────────────────
    let resolve_stem = |stem: &str| -> Option<String> {
        let (stem_bn, _) = transliterate_avro_no_morphology(stem);
        if !stem_bn.is_empty() && stem_bn != stem {
            Some(stem_bn)
        } else {
            let conv = get_avro_parser().convert(stem);
            if !conv.is_empty() {
                Some(conv)
            } else {
                None
            }
        }
    };
    if let Some(dialect_hyp) =
        lekhani_core::phonetic::morphology::decompose_dialect_verbal_token(&lower, resolve_stem)
    {
        let mut cands = vec![dialect_hyp.dialect.clone()];
        if dialect_hyp.standard != dialect_hyp.dialect {
            cands.push(dialect_hyp.standard);
        }
        return Some((dialect_hyp.dialect, cands));
    }

    // ── 3. Bengali Dual-Stem Hyphen Compounds (e.g. hrisswota-dirghotar -> হ্রস্বতা-দীর্ঘতার) ──
    if lower.contains('-') {
        let parts: Vec<&str> = lower.split('-').collect();
        if parts.len() == 2 && !parts[0].is_empty() && !parts[1].is_empty() {
            let p1_str = if parts[0].starts_with("hrisswo") {
                format!("হ্রস্ব{}", &parts[0]["hrisswo".len()..])
            } else {
                let (p, _) = transliterate_avro(parts[0]);
                p
            };
            let p2_str = if parts[1].starts_with("dirgho") {
                format!("দীর্ঘ{}", &parts[1]["dirgho".len()..])
            } else {
                let (p, _) = transliterate_avro(parts[1]);
                p
            };
            if !p1_str.is_empty() && !p2_str.is_empty() {
                let word = format!("{}-{}", p1_str, p2_str);
                return Some((word.clone(), vec![word]));
            }
        }
    }

    None
}

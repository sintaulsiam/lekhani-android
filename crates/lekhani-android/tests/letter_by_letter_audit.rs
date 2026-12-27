use lekhani_android::{AndroidLekhaniSession, LekhaniLayoutType, PhoneticEngineMode};
use std::collections::HashSet;

#[test]
fn letter_by_letter_audit_large_scale_complex() {
    let words: &[&str] = &[
        // Everyday & ambiguous
        "amar",
        "bhalobasha",
        "shomoy",
        "shomossha",
        "manush",
        "bangladesh",
        "porikkha",
        "kotha",
        "khobor",
        "dhaka",
        "shohoj",
        "korbo",
        "koren",
        "korchis",
        "ashbo",
        "jabo",
        "bujhte",
        "parchi",
        "dekhte",
        "chachhi",
        "shombhob",
        "proshno",
        "shorkar",
        "shobdo",
        "bhasha",
        "shundor",
        "kando",
        "biddut",
        "chithi",
        "dosh",
        "bash",
        "jash",
        // Heavy / triple conjuncts
        "tikshno",
        "stri",
        "kendra",
        "brishti",
        "brishTi",
        "dristibhongi",
        "drishtibhongi",
        "swadhinota",
        "bishwobidyaloy",
        "antorjatik",
        "shraddha",
        "biggan",
        "bijnan",
        "okkhor",
        "prokriya",
        "protyasha",
        "protyashito",
        "srijonshilota",
        "koshtoshaddho",
        "punorbibechona",
        "nirbachon",
        "songbidhan",
        "shommilito",
        "protishthan",
        "proshongsha",
        "shongshoy",
        "shongram",
        "shongskriti",
        "shongothon",
        "shomporkito",
        "unnoti",
        "unnoyon",
        "uttorkal",
        "onusondhan",
        // Pholas & Reph combinations
        "byabohar",
        "shondha",
        "prostuti",
        "shopno",
        "swabhabik",
        "tottwo",
        "atmobishwas",
        "podma",
        "kortobyo",
        "shorboccho",
        "durniti",
        "poriborton",
        "kormosuchi",
        "chokrobak",
        "bhromon",
        "bissas",
        "nischoy",
        "ostitwo",
        "kshoma",
        "kkhoma",
        "onkkito",
        "shongkhyo",
        "shontosh",
        "shadharon",
        "oswadharon",
        "oswabhawikbhabe",
        "porishkar",
        "shushko",
        "krishok",
        "drishyo",
        "srishti",
        "prithibi",
        "ghrina",
        "hingsha",
        "ongsho",
        "chokro",
        "shokti",
        "mukti",
        "bhokti",
        "jukti",
        "shanti",
        "kranti",
        "bhranti",
        "chinta",
        "kanto",
        "shanto",
        "digonto",
        "ononto",
        "boshonto",
        // Special operators (chandrabindu, khandata, visarga, explicit vowels)
        "c^ad",
        "b^ash",
        "h^as",
        "d^at",
        "p^ac",
        "k^ada",
        "du:kho",
        "ni:shwash",
        "ni:shchoi",
        "hot`at",
        "ut`potti",
        "ut`shob",
        "hothat",
        "utshob",
        "oi",
        "ou",
        "rri",
        "kOno",
        "paR",
        "boRo",
        // Long agglutinative inflections
        "bishwobidyaloyer",
        "proshasonikbhabe",
        "antorjatikbhabe",
        "shongskritigoto",
        "ortohonoytik",
        "rajnoytikbhabe",
        "shamajikbhabe",
        "proyojoniyota",
        "opariharjo",
        "shommanito",
        "obishwasoniyo",
        "shonchoy",
        "ponchoyet",
        "onubhuti",
        "porishima",
        "uposhonghar",
        "protyakhyan",
        "pratikriya",
        "protibondhokota",
        "pratishthanik",
        "shoktishali",
        "buddhiman",
        "shokoler",
        "manusher",
        "deshbashi",
        "shorkarer",
        "prokashito",
        "onushthaner",
        "chhatroder",
        "shikkhokder",
        "kormochari",
        "byabosayik",
        "odhyapok",
        "bicharpoti",
        "onugroho",
        "ashirbad",
        "dhonnobad",
        "shubheccha",
        "obhinondon",
        "proshno-uttor",
    ];

    let mut issues: Vec<String> = Vec::new();
    let mut total_keystrokes = 0usize;
    let mut total_chips_checked = 0usize;
    let mut total_suffix_continuations = 0usize;
    let session = AndroidLekhaniSession::new();

    for layout in [LekhaniLayoutType::Avro, LekhaniLayoutType::LpsPhonetic] {
        session.set_layout(layout);
        for &word in words {
            session.reset();
            let mut prefix = String::new();
            for ch in word.chars() {
                prefix.push(ch);
                total_keystrokes += 1;
                let res = session
                    .process_key(ch.to_string())
                    .expect("process_key panicked");

                // Skip punctuation-delimited splits like '-' which commit and clear preedit.
                if ch == '-' {
                    continue;
                }

                if res.preedit.is_empty() && res.commit_text.is_none() {
                    issues.push(format!("[{layout:?}] '{prefix}': empty preedit"));
                }
                if !res.preedit.is_empty() {
                    if res.candidates.is_empty() {
                        issues.push(format!("[{layout:?}] '{prefix}': empty candidates"));
                    } else if res.candidates[0] != res.preedit {
                        issues.push(format!(
                            "[{layout:?}] '{prefix}': preedit '{}' != cand[0] '{}'",
                            res.preedit, res.candidates[0]
                        ));
                    }

                    let mut seen = HashSet::new();
                    for c in &res.candidates {
                        if !seen.insert(c.as_str()) {
                            issues.push(format!(
                                "[{layout:?}] '{prefix}': duplicate candidate '{c}'"
                            ));
                            break;
                        }
                    }

                    if layout == LekhaniLayoutType::LpsPhonetic {
                        let chips = session.get_lps_letter_chips();
                        let char_len = res.preedit.chars().count() as u32;
                        let pre_chars: Vec<char> = res.preedit.chars().collect();
                        for chip in &chips {
                            total_chips_checked += 1;
                            if chip.char_index >= char_len {
                                issues.push(format!(
                                    "[LPS] '{prefix}' (preedit='{}', len={char_len}): chip char_index={} OOB",
                                    res.preedit, chip.char_index
                                ));
                            }
                            let active_nfc = lekhani_android::probaho::nfc_normalize(&chip.active);
                            for sib in &chip.siblings {
                                if sib != &chip.active
                                    && lekhani_android::probaho::nfc_normalize(sib) == active_nfc
                                {
                                    issues.push(format!(
                                        "[LPS NFC no-op] '{prefix}' idx={}: '{}' -> '{}'",
                                        chip.char_index, chip.active, sib
                                    ));
                                }
                            }
                            let ci = chip.char_index as usize;
                            if ci > 0
                                && pre_chars.get(ci - 1) == Some(&'্')
                                && chip.active == "য"
                                && chip.siblings.iter().any(|s| s == "জ")
                            {
                                issues.push(format!(
                                    "[LPS yaphola] '{prefix}' ('{}') idx={ci}: invalid য->জ chip inside ্+য",
                                    res.preedit
                                ));
                            }
                        }
                    }
                }
            }

            // Backspace cleanly back to empty
            let mut back_steps = 0;
            while session.is_composing() && back_steps < 60 {
                let _ = session.handle_backspace().expect("backspace panicked");
                back_steps += 1;
            }
            if session.is_composing() {
                issues.push(format!(
                    "[{layout:?}] '{word}': stuck composing after 60 backspaces"
                ));
            }
        }
    }

    // Stress test: tap LPS chip mid-word, THEN continue typing agglutinative suffixes.
    session.set_layout(LekhaniLayoutType::LpsPhonetic);
    let suffix_words = [
        "shomossha",
        "manush",
        "shomoy",
        "dosh",
        "kotha",
        "bhasha",
        "shorkar",
        "proshno",
        "shongothon",
        "antorjatik",
        "porikkha",
        "shondha",
        "dristibhongi",
        "swadhinota",
    ];
    for &w in &suffix_words {
        for &suf in &["er", "ta", "te"] {
            session.reset();
            for ch in w.chars() {
                let _ = session.process_key(ch.to_string()).unwrap();
            }
            let chips_before = session.get_lps_letter_chips();
            if let Some(target) = chips_before
                .iter()
                .rev()
                .find(|c| c.siblings.iter().any(|s| s != &c.active))
            {
                if let Some(alt) = target.siblings.iter().find(|s| s != &&target.active) {
                    let tapped = session
                        .apply_lps_letter_chip(target.char_index, alt.clone())
                        .expect("apply_lps_letter_chip panicked");
                    let mut cur_pre = tapped.preedit;
                    for ch in suf.chars() {
                        let res = session.process_key(ch.to_string()).unwrap();
                        cur_pre = res.preedit;
                        let chips = session.get_lps_letter_chips();
                        let clen = cur_pre.chars().count() as u32;
                        for c in &chips {
                            if c.char_index >= clen {
                                issues.push(format!(
                                    "[LPS chip+suffix] '{w}+{suf}' ('{cur_pre}', len={clen}): OOB chip idx={}",
                                    c.char_index
                                ));
                            }
                        }
                    }
                    if cur_pre.is_empty() {
                        issues.push(format!("[LPS chip+suffix] '{w}+{suf}': empty preedit"));
                    }
                    total_suffix_continuations += 1;
                }
            }
        }
    }

    println!(
        "=== LARGE-SCALE LETTER-BY-LETTER AUDIT: {} words × 2 layouts = {} keystrokes, {} chips checked, {} chip+suffix continuations ===",
        words.len(),
        total_keystrokes,
        total_chips_checked,
        total_suffix_continuations
    );
    assert!(
        issues.is_empty(),
        "Large-scale letter-by-letter audit found {} issues:\n{}",
        issues.len(),
        issues.join("\n")
    );
}

fn is_bengali_consonant_char(ch: char) -> bool {
    ('\u{0995}'..='\u{09B9}').contains(&ch) || ('\u{09DC}'..='\u{09DF}').contains(&ch)
}

fn is_bengali_kar_or_mark(ch: char) -> bool {
    matches!(
        ch,
        'া' | 'ি'
            | 'ী'
            | 'ু'
            | 'ূ'
            | 'ৃ'
            | 'ে'
            | 'ৈ'
            | 'ো'
            | 'ৌ'
            | '্'
            | 'ঁ'
            | 'ং'
            | 'ঃ'
    )
}

#[test]
fn letter_by_letter_audit_classic_operators_and_multichip() {
    let shift_and_operator_inputs: &[&str] = &[
        // Retroflex / nasal Shift shortcuts
        "kaNd",
        "kaNdo",
        "kaNDo",
        "kaND",
        "kanD",
        "kanDo",
        "kaT",
        "kaTh",
        "kashTa",
        "kashT",
        "brishTi",
        "srisTi",
        "drishTi",
        "boshTa",
        "mishTi",
        "ghonTa",
        "ghoNTa",
        "koNTho",
        "kaNTho",
        "baNTon",
        "daNDo",
        "muNDo",
        "khaNDo",
        "shoNDo",
        "paNDa",
        "bhaNDo",
        "goNDa",
        "thuNDo",
        "shaNDo",
        "aNDa",
        "gaNDa",
        "chhoTo",
        "boRo",
        "poRa",
        "baRi",
        "gaRi",
        "saRi",
        "daRi",
        "bhaRa",
        "kaRa",
        "khaRa",
        "khuTi",
        "maTi",
        "paTa",
        "baTa",
        "kaTa",
        "haTa",
        "chaTa",
        // Explicit apostrophe / operator inputs
        "kan'd",
        "kan'd'",
        "kan'+d",
        "kan'+d'",
        "kos't'",
        "bris't'",
        "sris't'",
        "mis't'",
        "ghon't'",
        "ban't'",
        "dan'd'",
        "khan'd'",
        "mun'd'",
        "s'an't'",
        "p'ra",
        "d'ak",
        "t'aka",
        "n'am",
        "shat'",
        "s'at",
        "o'mar",
        "ba+d",
        "a-i",
        "k-o",
        // Plain ambiguous Classic words (must still allow reaching target via chips)
        "kand",
        "kando",
        "cando",
        "kosht",
        "koshto",
        "brishti",
        "srishti",
        "mishti",
        "ghonta",
        "kontho",
        "banton",
        "dando",
        "mundo",
        "khando",
        "shondo",
        "panda",
        "bhanda",
        "shanti",
        "sontan",
        "proshno",
        "shobdo",
        "bhasha",
        "dosh",
        "bash",
        "ashbo",
        "jash",
        "porikkha",
        "bichitra",
        "shombhob",
        "shongskriti",
    ];

    let mut issues: Vec<String> = Vec::new();
    let session = AndroidLekhaniSession::new();
    let mut keystrokes = 0usize;
    let mut chip_taps = 0usize;

    for mode in [PhoneticEngineMode::Classic, PhoneticEngineMode::Smart] {
        session.set_layout(LekhaniLayoutType::LpsPhonetic);
        session.set_phonetic_mode(mode);

        for &word in shift_and_operator_inputs {
            session.reset();
            let mut prefix = String::new();
            let mut last_res = None;

            for ch in word.chars() {
                prefix.push(ch);
                keystrokes += 1;
                let res = session
                    .process_key(ch.to_string())
                    .expect("process_key panicked");

                if !res.preedit.is_empty() {
                    if res.candidates.first() != Some(&res.preedit) {
                        issues.push(format!(
                            "[{mode:?}] '{prefix}': preedit '{}' != cand[0] '{:?}'",
                            res.preedit,
                            res.candidates.first()
                        ));
                    }

                    // Duplicate candidate check
                    let mut seen = HashSet::new();
                    for c in &res.candidates {
                        if !seen.insert(c.as_str()) {
                            issues
                                .push(format!("[{mode:?}] '{prefix}': duplicate candidate '{c}'"));
                            break;
                        }
                    }

                    // Script-class alignment & NFC no-op check on every LPS chip
                    let pre_chars: Vec<char> = res.preedit.chars().collect();
                    let chips = session.get_lps_letter_chips();
                    for chip in &chips {
                        let ci = chip.char_index as usize;
                        if ci >= pre_chars.len() {
                            issues.push(format!(
                                "[{mode:?}] '{prefix}' ('{}'): chip idx={ci} OOB (len={})",
                                res.preedit,
                                pre_chars.len()
                            ));
                            continue;
                        }
                        let active_ch = pre_chars[ci];
                        if is_bengali_kar_or_mark(active_ch) {
                            for sib in &chip.siblings {
                                if sib != &chip.active
                                    && sib.chars().next().is_some_and(is_bengali_consonant_char)
                                {
                                    // Intentional allowed swaps: chandrabindu (ঁ) -> nasal (ন/ণ), anusvara (ং) -> ঙ
                                    if (active_ch == 'ঁ' && matches!(sib.as_str(), "ন" | "ণ"))
                                        || (active_ch == 'ং' && sib == "ঙ")
                                    {
                                        continue;
                                    }
                                    issues.push(format!(
                                        "[CLASS-MISMATCH {mode:?}] '{prefix}' ('{}') idx={ci}: mark/kar '{active_ch}' has consonant sibling '{sib}'",
                                        res.preedit
                                    ));
                                }
                            }
                        }
                    }
                }
                last_res = Some(res);
            }

            // Tap the top actionable chip and check for synthetic exact() artifacts in candidates.
            if let Some(res) = last_res {
                if !res.preedit.is_empty() {
                    let chips = session.get_lps_letter_chips();
                    if let Some(target) = chips
                        .iter()
                        .rev()
                        .find(|c| c.siblings.iter().any(|s| s != &c.active))
                    {
                        if let Some(alt) = target.siblings.iter().find(|s| s != &&target.active) {
                            let tapped = session
                                .apply_lps_letter_chip(target.char_index, alt.clone())
                                .expect("apply_lps_letter_chip panicked");
                            chip_taps += 1;

                            if !word.contains(['\'', '+', '`'])
                                && tapped
                                    .candidates
                                    .iter()
                                    .any(|c| c.contains('\'') || c.contains('+') || c.contains('`'))
                            {
                                issues.push(format!(
                                    "[EXACT-LEAK {mode:?}] '{word}' tap {}->'{}': cands={:?}",
                                    target.active, alt, tapped.candidates
                                ));
                            }
                        }
                    }

                    // Classic backspace after chip tap must also not leak synthetic exact() artifacts
                    if mode == PhoneticEngineMode::Classic && session.is_composing() {
                        let back = session.handle_backspace().expect("backspace panicked");
                        if !word.contains(['\'', '+', '`'])
                            && back
                                .candidates
                                .iter()
                                .any(|c| c.contains('\'') || c.contains('+') || c.contains('`'))
                        {
                            issues.push(format!(
                                "[BACKSPACE-EXACT-LEAK {mode:?}] '{word}': preedit='{}' cands={:?}",
                                back.preedit, back.candidates
                            ));
                        }
                    }
                }
            }
        }
    }

    // Explicit multi-chip resolution chains in Classic mode
    type MultiChipCase<'a> = (&'a str, &'a [(char, &'a str)], &'a str);
    let multichip_cases: &[MultiChipCase<'_>] = &[
        ("kand", &[('ন', "ণ"), ('দ', "ড")], "কাণ্ড"),
        ("kan'd", &[('দ', "ড")], "কাণ্ড"),
        ("kaNdo", &[('দ', "ড")], "কাণ্ড"),
        ("kosht", &[('শ', "ষ"), ('ত', "ট")], "কষ্ট"),
        ("kos't'", &[], "কষ্ট"),
    ];
    session.set_layout(LekhaniLayoutType::LpsPhonetic);
    session.set_phonetic_mode(PhoneticEngineMode::Classic);
    for &(word, steps, expected) in multichip_cases {
        session.reset();
        for ch in word.chars() {
            let _ = session.process_key(ch.to_string()).unwrap();
        }
        let mut cur_pre = String::new();
        let mut last_cands: Vec<String> = Vec::new();
        let mut ok = true;
        if steps.is_empty() {
            let cands = session.process_key("".into()).unwrap();
            cur_pre = cands.preedit;
            last_cands = cands.candidates;
        }
        for &(from_ch, to_str) in steps {
            let chips = session.get_lps_letter_chips();
            let from_s = from_ch.to_string();
            if let Some(chip) = chips
                .iter()
                .find(|c| c.active == from_s && c.siblings.iter().any(|s| s == to_str))
            {
                let res = session
                    .apply_lps_letter_chip(chip.char_index, to_str.to_string())
                    .unwrap();
                cur_pre = res.preedit;
                last_cands = res.candidates.clone();
                if res
                    .candidates
                    .iter()
                    .any(|c| c.contains('\'') || c.contains('+') || c.contains('`'))
                {
                    issues.push(format!(
                        "[MULTICHIP-EXACT-LEAK] '{word}' {from_ch}->{to_str}: cands={:?}",
                        res.candidates
                    ));
                }
            } else {
                issues.push(format!(
                    "[MULTICHIP-MISSING-CHIP] '{word}': missing {from_ch}->{to_str}, chips={chips:?}"
                ));
                ok = false;
                break;
            }
        }
        // Per 3579d28, explicit chip picks stay verbatim at Slot 0 (preedit), while valid
        // dictionary conjunct variants (e.g. কাণড -> কাণ্ড) are offered in candidates.
        if ok && cur_pre != expected && !last_cands.iter().any(|c| c == expected) {
            issues.push(format!(
                "[MULTICHIP-TARGET] '{word}': got '{cur_pre}' (cands={last_cands:?}), expected '{expected}'"
            ));
        }
    }

    println!(
        "=== CLASSIC/OPERATOR/MULTICHIP AUDIT: {} words × 2 modes = {} keystrokes, {} chip taps, {} issues ===",
        shift_and_operator_inputs.len(),
        keystrokes,
        chip_taps,
        issues.len()
    );
    assert!(
        issues.is_empty(),
        "Classic/operator/multichip audit found {} issues:\n{}",
        issues.len(),
        issues.join("\n")
    );
}

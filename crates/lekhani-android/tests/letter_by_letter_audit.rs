use lekhani_android::{AndroidLekhaniSession, LekhaniLayoutType};

#[test]
fn letter_by_letter_audit_avro_and_lps() {
    let words = [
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
    ];

    let mut issues: Vec<String> = Vec::new();
    let session = AndroidLekhaniSession::new();

    for layout in [LekhaniLayoutType::Avro, LekhaniLayoutType::LpsPhonetic] {
        session.set_layout(layout);
        for word in words {
            session.reset();
            let mut prefix = String::new();
            for ch in word.chars() {
                prefix.push(ch);
                let res = session.process_key(ch.to_string()).expect("process_key panicked");

                if res.preedit.is_empty() {
                    issues.push(format!("[{layout:?}] '{prefix}': empty preedit"));
                }
                if res.candidates.is_empty() {
                    issues.push(format!("[{layout:?}] '{prefix}': empty candidates"));
                } else if res.candidates[0] != res.preedit {
                    issues.push(format!(
                        "[{layout:?}] '{prefix}': preedit '{}' != cand[0] '{}'",
                        res.preedit, res.candidates[0]
                    ));
                }

                // Duplicate candidates check
                let mut seen = std::collections::HashSet::new();
                for c in &res.candidates {
                    if !seen.insert(c.as_str()) {
                        issues.push(format!(
                            "[{layout:?}] '{prefix}': duplicate candidate '{c}' in {:?}",
                            res.candidates
                        ));
                        break;
                    }
                }

                // LPS chip integrity & multi-chip check
                if layout == LekhaniLayoutType::LpsPhonetic {
                    let chips = session.get_lps_letter_chips();
                    let char_len = res.preedit.chars().count() as u32;
                    let pre_chars: Vec<char> = res.preedit.chars().collect();
                    for chip in &chips {
                        if chip.char_index >= char_len {
                            issues.push(format!(
                                "[LPS] '{prefix}' (preedit='{}', len={char_len}): chip char_index={} out of bounds",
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

            // Test backspace back to empty
            let mut back_steps = 0;
            while session.is_composing() && back_steps < 40 {
                let _ = session.handle_backspace().expect("backspace panicked");
                back_steps += 1;
            }
            if session.is_composing() {
                issues.push(format!("[{layout:?}] '{word}': stuck composing after 40 backspaces"));
            }
        }
    }

    // Specific multi-chip & AI-override test on LPS:
    // Type word with ambiguous chars, tap a chip, then type one more letter and check if Slot 0 flips or chips stay valid.
    session.set_layout(LekhaniLayoutType::LpsPhonetic);
    for w in ["shomossha", "shomoy", "manush", "shohoj", "dosh", "kotha"] {
        session.reset();
        for ch in w.chars() {
            let _ = session.process_key(ch.to_string()).unwrap();
        }
        let chips_before = session.get_lps_letter_chips();
        if let Some(target) = chips_before.iter().rev().find(|c| c.siblings.iter().any(|s| s != &c.active)) {
            if let Some(alt) = target.siblings.iter().find(|s| s != &&target.active) {
                let tapped = session
                    .apply_lps_letter_chip(target.char_index, alt.clone())
                    .expect("apply_lps_letter_chip panicked");
                let chips_after = session.get_lps_letter_chips();
                let preedit_len = tapped.preedit.chars().count() as u32;
                for c in &chips_after {
                    if c.char_index >= preedit_len {
                        issues.push(format!(
                            "[LPS chip tap] '{w}' -> '{}' (len={preedit_len}): stale chip char_index={}",
                            tapped.preedit, c.char_index
                        ));
                    }
                }
                // Print multi-chip stats
                if chips_before.len() >= 2 {
                    println!(
                        "INFO multi-chip '{w}': before={} pos, tapped idx={} '{}'->'{}' => '{}', after={} pos",
                        chips_before.len(),
                        target.char_index,
                        target.active,
                        alt,
                        tapped.preedit,
                        chips_after.len()
                    );
                }
            }
        }
    }

    assert!(
        issues.is_empty(),
        "Letter-by-letter audit found {} issues:\n{}",
        issues.len(),
        issues.join("\n")
    );
    println!("=== LETTER-BY-LETTER AUDIT: 0 ISSUES FOUND ===");
}

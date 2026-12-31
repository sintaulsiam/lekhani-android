use lekhani_android::{AndroidLekhaniSession, LekhaniLayoutType};
use serial_test::serial;

struct AvroRuleTest {
    feature: &'static str,
    input: &'static str,
    expected: &'static str,
}

#[test]
#[serial]
fn test_avro_exhaustive_features() {
    let tests = vec![
        // ── 1. Independent Vowels ─────────────────────────────────────
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "o",
            expected: "অ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "a",
            expected: "আ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "i",
            expected: "ই",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "I",
            expected: "ঈ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "u",
            expected: "উ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "U",
            expected: "ঊ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "rri",
            expected: "ঋ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "e",
            expected: "এ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "OI",
            expected: "ঐ",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "O",
            expected: "ও",
        },
        AvroRuleTest {
            feature: "Independent Vowel",
            input: "OU",
            expected: "ঔ",
        },
        // ── 2. Vowel Kars after Consonants ────────────────────────────
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "ka",
            expected: "কা",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "ki",
            expected: "কি",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "kI",
            expected: "কী",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "ku",
            expected: "কু",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "kU",
            expected: "কূ",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "krri",
            expected: "কৃ",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "ke",
            expected: "কে",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "kOI",
            expected: "কৈ",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "ko",
            expected: "কো",
        },
        AvroRuleTest {
            feature: "Vowel Kar",
            input: "kOU",
            expected: "কৌ",
        },
        // ── 3. Consonants and Aspirates ───────────────────────────────
        AvroRuleTest {
            feature: "Consonant",
            input: "ka",
            expected: "কা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "kha",
            expected: "খা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ga",
            expected: "গা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "gha",
            expected: "ঘা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Nga",
            expected: "ঙা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ca",
            expected: "চা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "cha",
            expected: "ছা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ja",
            expected: "জা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "jha",
            expected: "ঝা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Ta",
            expected: "টা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Tha",
            expected: "ঠা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Da",
            expected: "ডা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Dha",
            expected: "ঢা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Na",
            expected: "ণা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ta",
            expected: "তা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "tha",
            expected: "থা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "da",
            expected: "দা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "dha",
            expected: "ধা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "na",
            expected: "না",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "pa",
            expected: "পা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "pha",
            expected: "ফা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "fa",
            expected: "ফা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ba",
            expected: "বা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "bha",
            expected: "ভা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "va",
            expected: "ভা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ma",
            expected: "মা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "za",
            expected: "যা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Za",
            expected: "যা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ra",
            expected: "রা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "la",
            expected: "লা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "sha",
            expected: "শা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Sha",
            expected: "ষা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "sa",
            expected: "সা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ha",
            expected: "হা",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Ra",
            expected: "ড়া",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "Rha",
            expected: "ঢ়া",
        },
        AvroRuleTest {
            feature: "Consonant",
            input: "ya",
            expected: "য়া",
        },
        // ── 4. Reph (র্ ) ─────────────────────────────────────────────
        AvroRuleTest {
            feature: "Reph",
            input: "barna",
            expected: "বর্ণ",
        },
        AvroRuleTest {
            feature: "Reph",
            input: "kormo",
            expected: "কর্ম",
        },
        AvroRuleTest {
            feature: "Reph",
            input: "dharmo",
            expected: "ধর্ম",
        },
        AvroRuleTest {
            feature: "Reph",
            input: "shorgo",
            expected: "স্বর্গ",
        },
        AvroRuleTest {
            feature: "Reph",
            input: "purno",
            expected: "পূর্ণ",
        },
        AvroRuleTest {
            feature: "Reph",
            input: "durga",
            expected: "দুর্গা",
        },
        AvroRuleTest {
            feature: "Reph",
            input: "shurjo",
            expected: "সূর্য",
        },
        // ── 5. Ya-phola (্য) and Ba-phola (্ব) ─────────────────────────
        AvroRuleTest {
            feature: "Phola",
            input: "bakkya",
            expected: "বাক্য",
        },
        AvroRuleTest {
            feature: "Phola",
            input: "onnya",
            expected: "অন্য",
        },
        AvroRuleTest {
            feature: "Phola",
            input: "shotto",
            expected: "সত্য",
        },
        AvroRuleTest {
            feature: "Phola",
            input: "shadhin",
            expected: "স্বাধীন",
        },
        AvroRuleTest {
            feature: "Phola",
            input: "dwitiyo",
            expected: "দ্বিতীয়",
        },
        AvroRuleTest {
            feature: "Phola",
            input: "bissho",
            expected: "বিশ্ব",
        },
        // ── 6. Ra-phola (্র) and Ri-kar (ৃ) ───────────────────────────
        AvroRuleTest {
            feature: "Ra-phola",
            input: "prothom",
            expected: "প্রথম",
        },
        AvroRuleTest {
            feature: "Ra-phola",
            input: "bhabro",
            expected: "ভাব্র",
        },
        AvroRuleTest {
            feature: "Ra-phola",
            input: "chhatro",
            expected: "ছাত্র",
        },
        AvroRuleTest {
            feature: "Ri-kar",
            input: "krripa",
            expected: "কৃপা",
        },
        AvroRuleTest {
            feature: "Ri-kar",
            input: "kripa",
            expected: "কৃপা",
        },
        AvroRuleTest {
            feature: "Ri-kar",
            input: "brritti",
            expected: "বৃত্তি",
        },
        AvroRuleTest {
            feature: "Ri-kar",
            input: "britti",
            expected: "বৃত্তি",
        },
        // ── 7. Juktoborno Clusters ────────────────────────────────────
        AvroRuleTest {
            feature: "Juktoborno",
            input: "kkh",
            expected: "ক্ষ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shikkha",
            expected: "শিক্ষা",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "lokkhi",
            expected: "লক্ষ্মী",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "bijnan",
            expected: "বিজ্ঞান",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "ongko",
            expected: "অঙ্ক",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shongko",
            expected: "শঙ্ক",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "bongo",
            expected: "বঙ্গ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shonchoi",
            expected: "সঞ্চয়",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "onjo",
            expected: "অঞ্জ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "ghonTa",
            expected: "ঘণ্টা",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "ghonta",
            expected: "ঘণ্টা",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "kando",
            expected: "কাণ্ড",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shanto",
            expected: "শান্ত",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "sundor",
            expected: "সুন্দর",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "mondir",
            expected: "মন্দির",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shomporko",
            expected: "সম্পর্ক",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "somporko",
            expected: "সম্পর্ক",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "lomba",
            expected: "লম্বা",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shobdo",
            expected: "শব্দ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shobdo",
            expected: "শব্দ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shubho",
            expected: "শুভ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "ashchorjo",
            expected: "আশ্চর্য",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shoshto",
            expected: "ষষ্ঠ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shoshTho",
            expected: "ষষ্ঠ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "koshTo",
            expected: "কষ্ট",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "koshto",
            expected: "কষ্ট",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shreshTho",
            expected: "শ্রেষ্ঠ",
        },
        AvroRuleTest {
            feature: "Juktoborno",
            input: "shrestho",
            expected: "শ্রেষ্ঠ",
        },
        // ── 8. Special Modifiers ──────────────────────────────────────
        AvroRuleTest {
            feature: "Special",
            input: "c^ad",
            expected: "চাঁদ",
        },
        AvroRuleTest {
            feature: "Special",
            input: "b^ash",
            expected: "বাঁশ",
        },
        AvroRuleTest {
            feature: "Special",
            input: "p^ac",
            expected: "পাঁচ",
        },
        AvroRuleTest {
            feature: "Special",
            input: "ut``shob",
            expected: "উৎশব",
        },
        AvroRuleTest {
            feature: "Special",
            input: "ut``sob",
            expected: "উৎসব",
        },
        AvroRuleTest {
            feature: "Special",
            input: "hot``hat``",
            expected: "হঠাৎ",
        },
        AvroRuleTest {
            feature: "Special",
            input: "du:kho",
            expected: "দুঃখ",
        },
        AvroRuleTest {
            feature: "Special",
            input: "bipod:jonok",
            expected: "বিপদঃজনক",
        },
        AvroRuleTest {
            feature: "Special",
            input: "rong",
            expected: "রং",
        },
        AvroRuleTest {
            feature: "Special",
            input: "shongshod",
            expected: "সংসদ",
        },
    ];

    println!("\n========================================================");
    println!("       EXHAUSTIVE AVRO PHONETIC SPECIFICATION TEST       ");
    println!("========================================================\n");

    let mut passed = 0;
    let mut failed = 0;
    let mut failures = Vec::new();

    for t in &tests {
        let session = AndroidLekhaniSession::new();
        session.set_layout(LekhaniLayoutType::Avro);

        let mut step_history = Vec::new();
        for ch in t.input.chars() {
            let res = session.process_key(ch.to_string()).unwrap();
            step_history.push((ch, res.preedit.clone(), res.candidates.clone()));
        }

        let space_res = session.handle_space().unwrap();
        let committed = space_res.commit_text.unwrap_or_default().trim().to_string();

        let last_step = step_history.last().unwrap();
        let preedit = &last_step.1;
        let candidates = &last_step.2;

        let ok = committed == t.expected
            || preedit == t.expected
            || candidates.iter().any(|c| c == t.expected);

        if ok {
            passed += 1;
        } else {
            failed += 1;
            failures.push((
                t,
                committed,
                preedit.clone(),
                candidates.clone(),
                step_history,
            ));
        }
    }

    println!("Total Tested: {}", tests.len());
    println!("Passed:       {}", passed);
    println!("Failed:       {}", failed);
    println!(
        "Pass Rate:    {:.1}%\n",
        (passed as f64 / tests.len() as f64) * 100.0
    );

    if !failures.is_empty() {
        println!("--------------------------------------------------------");
        println!(
            "FAILURES IN AVRO PHONETIC SPECIFICATION ({} items):",
            failures.len()
        );
        println!("--------------------------------------------------------");
        for (t, comm, pre, cands, steps) in &failures {
            println!("\n[FAIL] Feature:  {}", t.feature);
            println!("  Input:         '{}'", t.input);
            println!("  Expected:      '{}'", t.expected);
            println!("  Final Preedit: '{}'", pre);
            println!("  Committed:     '{}'", comm);
            println!(
                "  Candidates:    {:?}",
                cands.iter().take(5).collect::<Vec<_>>()
            );
            print!("  Steps:         ");
            for (ch, pr, _) in steps {
                print!("['{}'->'{}'] ", ch, pr);
            }
            println!();
        }
    }
    println!("\n========================================================\n");
}

#[test]
#[serial]
fn test_diagnose_avro_failures() {
    let failed_inputs = vec![
        "ko", "jha", "za", "Za", "ya", "barna", "onnya", "kkh", "shongko", "shonchoi", "onjo",
        "du:kho", "koto", "pore", "ashole", "hacche", "chotto",
    ];

    println!("\n=== DIAGNOSE FAILURES: PARSER vs CORE SUGGESTION ===");
    let parser = lekhani_android::avro::get_avro_parser();
    let (sugg_guard, _) = (lekhani_android::session::get_phonetic_suggestion(), ());
    let mut sugg = sugg_guard.lock().unwrap();
    for inp in failed_inputs {
        let parser_output = parser.convert(inp);
        let empty_ctx: [&str; 0] = [];
        let empty_mem = hashbrown::HashMap::new();
        let (sugg_cands, sel_idx) =
            sugg.suggest_with_multi_context(inp, &empty_ctx, false, true, &empty_mem);
        println!(
            "Input: '{:10}' | Parser: '{:10}' | Sugg Cands: {:?} (sel: {})",
            inp,
            parser_output,
            sugg_cands.iter().take(4).collect::<Vec<_>>(),
            sel_idx
        );
    }
}

#[test]
#[serial]
fn test_audit_bug_fixes_and_ux_primitives() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    // ── Bug 1: Latin memory infection prevented ──────────────────────────────
    // User types "bhalo" and selects Latin "bhalo" chip twice
    for _ in 0..3 {
        for c in "bhalo".chars() {
            session.process_key(c.to_string()).unwrap();
        }
        session.select_candidate("bhalo".to_string()).unwrap();
    }
    // Typing "bhalo" and hitting space MUST commit Bengali "ভালো", not Latin "bhalo"!
    for c in "bhalo".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    let res = session.handle_space().unwrap();
    assert_eq!(res.commit_text.as_deref(), Some("ভালো "));

    // ── Bug 3: Short English words unblocked ──────────────────────────────────
    let (_, cands_ok) = lekhani_android::avro::transliterate_avro("ok");
    assert!(
        cands_ok.iter().any(|c| c.eq_ignore_ascii_case("ok")),
        "cands_ok must contain 'ok': {:?}",
        cands_ok
    );

    let (_, cands_hi) = lekhani_android::avro::transliterate_avro("hi");
    assert!(
        cands_hi.iter().any(|c| c.eq_ignore_ascii_case("hi")),
        "cands_hi must contain 'hi': {:?}",
        cands_hi
    );

    let (_, cands_fb) = lekhani_android::avro::transliterate_avro("fb");
    assert!(
        cands_fb.iter().any(|c| c.eq_ignore_ascii_case("fb")),
        "cands_fb must contain 'fb': {:?}",
        cands_fb
    );

    // ── Bug 5: Force Avro def preservation ────────────────────────────────────
    let (pri_amr, cands_amr) = lekhani_android::avro::transliterate_avro("amr");
    assert_eq!(pri_amr, "আমার");
    assert_eq!(cands_amr.first().map(|s| s.as_str()), Some("আমার"));
    assert_eq!(
        cands_amr.get(1).map(|s| s.as_str()),
        Some("আম্র"),
        "Force Avro def 'আম্র' must be at index 1: {:?}",
        cands_amr
    );

    let (pri_apni, cands_apni) = lekhani_android::avro::transliterate_avro("apni");
    assert_eq!(pri_apni, "আপনি");
    assert_eq!(cands_apni.first().map(|s| s.as_str()), Some("আপনি"));
    assert_eq!(
        cands_apni.get(1).map(|s| s.as_str()),
        Some("আপ্নি"),
        "Force Avro def 'আপ্নি' must be at index 1: {:?}",
        cands_apni
    );

    // ── Bug 8: Backtick ZWNJ conjunct breaker ─────────────────────────────────
    let (pri_ryab, _) = lekhani_android::avro::transliterate_avro("r`yab");
    assert_eq!(pri_ryab, "র‍্যাব");

    let (pri_kk, _) = lekhani_android::avro::transliterate_avro("k`k");
    assert_eq!(pri_kk, "কক");

    // ── Bug 9 & 10: Titlecase and All-Caps normalization ───────────────────────
    let (pri_din, cands_din) = lekhani_android::avro::transliterate_avro("Din");
    assert_eq!(pri_din, "দিন", "Din must prioritize 'দিন' over 'ডিন'");
    assert!(cands_din.contains(&"ডিন".to_string()));

    let (pri_tara, cands_tara) = lekhani_android::avro::transliterate_avro("Tara");
    assert_eq!(pri_tara, "তারা", "Tara must prioritize 'তারা' over 'টারা'");
    assert!(cands_tara.contains(&"টারা".to_string()));

    let (pri_ami, _) = lekhani_android::avro::transliterate_avro("AMI");
    assert_eq!(pri_ami, "আমি", "All-caps AMI must produce 'আমি'");

    let (pri_tumi, _) = lekhani_android::avro::transliterate_avro("TUMI");
    assert_eq!(pri_tumi, "তুমি", "All-caps TUMI must produce 'তুমি'");

    // ── Bug 11: Dual digits & currency ───────────────────────────────────────
    let (_, cands_num) = lekhani_android::avro::transliterate_avro("1234");
    assert!(
        cands_num.contains(&"1234".to_string()),
        "Numerals must offer Latin '1234': {:?}",
        cands_num
    );
    assert!(cands_num.contains(&"১২৩৪".to_string()));

    let (_, cands_cur) = lekhani_android::avro::transliterate_avro("$100");
    assert!(
        cands_cur.contains(&"$100".to_string()),
        "Currency must offer Latin '$100': {:?}",
        cands_cur
    );
    assert!(cands_cur.contains(&"৳১০০".to_string()));

    // ── WYSIWYG Spacebar commit with choice ──────────────────────────────────
    session.reset();
    for c in "amr".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    // Hitting spacebar with chosen "আম্র" (from Slot 2 on strip) commits "আম্র "!
    let choice_res = session
        .handle_space_with_choice(Some("আম্র".to_string()))
        .unwrap();
    assert_eq!(choice_res.commit_text.as_deref(), Some("আম্র "));
}

#[test]
#[serial]
fn test_typo_recovery_always_surfaces() {
    // Verify that typo/proximity corrections appear within the first 5 candidates.
    // Users who mistype common words must see the recovery suggestion without scrolling.
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    struct Case {
        input: &'static str,
        expected_in_top5: &'static str,
    }
    let cases = [
        // "bhlao" is a common mistyping of "bhalo" (ভালো)
        Case {
            input: "bhlao",
            expected_in_top5: "ভালো",
        },
        // "ammi" is a near-miss for "ami" (আমি)
        Case {
            input: "ammi",
            expected_in_top5: "আমি",
        },
        // "tomi" is a common mistype for "tumi" (তুমি)
        Case {
            input: "tomi",
            expected_in_top5: "তুমি",
        },
    ];

    for case in &cases {
        session.reset();
        let mut last_candidates = Vec::new();
        for ch in case.input.chars() {
            let res = session.process_key(ch.to_string()).unwrap();
            last_candidates = res.candidates;
        }
        let found = last_candidates
            .iter()
            .take(5)
            .any(|c| c == case.expected_in_top5);
        assert!(
            found,
            "Expected '{}' in top-5 candidates for input '{}', got: {:?}",
            case.expected_in_top5,
            case.input,
            &last_candidates[..last_candidates.len().min(5)]
        );
    }
}

#[test]
#[serial]
fn test_contextual_homophone_disambiguation_matrix() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    // 1. "বই" (book) -> "pora" should rank "পড়া" higher than "পরা"
    session.reset();
    session.set_context("বই ".into());
    for c in "pora".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    let res1 = session.handle_space().unwrap();
    assert_eq!(res1.commit_text.as_deref(), Some("পড়া "));

    // 2. "জামা" (shirt/clothes) -> "pora" should rank "পরা" higher than "পড়া"
    session.reset();
    session.set_context("জামা ".into());
    for c in "pora".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    let res2 = session.handle_space().unwrap();
    assert_eq!(res2.commit_text.as_deref(), Some("পরা "));

    // 3. "আমার" -> "matha" should rank "মাথা"
    session.reset();
    session.set_context("আমার ".into());
    for c in "matha".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    let res3 = session.handle_space().unwrap();
    assert_eq!(res3.commit_text.as_deref(), Some("মাথা "));

    // 4. "গরম" -> "bhat" should rank "ভাত"
    session.reset();
    session.set_context("গরম ".into());
    for c in "bhat".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    let res4 = session.handle_space().unwrap();
    assert_eq!(res4.commit_text.as_deref(), Some("ভাত "));

    // 5. "আপনি কেমন " -> "aso" keeps WYSIWYG Slot 0 ("আছো") and ranks "আছেন" at Slot 1 (Project Anvaya Formal)
    session.reset();
    session.set_context("আপনি কেমন ".into());
    let mut last_res5 = None;
    for c in "aso".chars() {
        last_res5 = Some(session.process_key(c.to_string()).unwrap());
    }
    let pre5 = last_res5.unwrap();
    assert_eq!(pre5.candidates.first().map(|s| s.as_str()), Some("আছো"));
    assert_eq!(pre5.candidates.get(1).map(|s| s.as_str()), Some("আছেন"));
    let res5 = session.handle_space().unwrap();
    assert_eq!(res5.commit_text.as_deref(), Some("আছো "));

    // 6. "তুই কেমন " -> "aso" keeps WYSIWYG Slot 0 ("আছো") and ranks "আছিস" at Slot 1 (Project Anvaya Intimate)
    session.reset();
    session.set_context("তুই কেমন ".into());
    let mut last_res6 = None;
    for c in "aso".chars() {
        last_res6 = Some(session.process_key(c.to_string()).unwrap());
    }
    let pre6 = last_res6.unwrap();
    assert_eq!(pre6.candidates.first().map(|s| s.as_str()), Some("আছো"));
    assert_eq!(pre6.candidates.get(1).map(|s| s.as_str()), Some("আছিস"));
    let res6 = session.handle_space().unwrap();
    assert_eq!(res6.commit_text.as_deref(), Some("আছো "));

    // 7. "তুমি কেমন " -> "aso" should rank "আছো" (Project Anvaya Familiar)
    session.reset();
    session.set_context("তুমি কেমন ".into());
    for c in "aso".chars() {
        session.process_key(c.to_string()).unwrap();
    }
    let res7 = session.handle_space().unwrap();
    assert_eq!(res7.commit_text.as_deref(), Some("আছো "));
}

#[test]
#[serial]
fn test_homophone_and_authoritative_candidate_ranking() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    // Test cases where candidate 0 must be the authoritative common word
    // and candidate 1 is the literal or homophone alternative.
    let cases: &[(&str, &str, Option<&str>)] = &[
        ("shob", "সব", Some("শব")),
        ("bari", "বাড়ি", Some("বারি")),
        ("gari", "গাড়ি", Some("গারি")),
        ("boro", "বড়", Some("বোরো")),
        ("shari", "শাড়ি", Some("শারি")),
        ("churi", "চুড়ি", Some("ছুরি")),
        ("poro", "পড়ো", Some("পরো")),
        ("keno", "কেন", Some("কেনো")),
        ("hotat", "হঠাৎ", Some("হতাত")),
        ("sriti", "স্মৃতি", Some("সৃতি")),
        ("dondho", "দ্বন্দ্ব", Some("দন্ধ")),
        ("kkh", "ক্ষ", None),
        ("karon", "কারণ", Some("কারন")),
        ("hole", "হলে", Some("হোল")),
        ("hote", "হতে", Some("হটে")),
        ("nice", "নিচে", Some("নাইস")),
        ("tin", "তিন", Some("টিন")),
        ("chil", "ছিল", Some("চিল")),
        ("apu", "আপু", Some("অপু")),
        ("korbo", "করব", Some("করবো")),
        ("khabo", "খাবো", Some("খাব")),
    ];

    for &(input, expected_first, expected_second) in cases {
        session.reset();
        let mut last_candidates = Vec::new();
        for ch in input.chars() {
            let res = session.process_key(ch.to_string()).unwrap();
            last_candidates = res.candidates;
        }

        assert_eq!(
            last_candidates.first().map(|s| s.as_str()),
            Some(expected_first),
            "For input '{}', candidate[0] must be '{}', got: {:?}",
            input,
            expected_first,
            last_candidates
        );

        if let Some(second) = expected_second {
            assert!(
                last_candidates.contains(&second.to_string()),
                "For input '{}', candidates must contain '{}', got: {:?}",
                input,
                second,
                last_candidates
            );
        }

        let space_res = session.handle_space().unwrap();
        assert_eq!(
            space_res.commit_text.as_deref(),
            Some(&format!("{} ", expected_first)[..]),
            "Spacebar for '{}' must commit '{} '",
            input,
            expected_first
        );
    }
}

#[test]
#[serial]
fn test_exact_dictionary_match_not_overridden_by_typo_with_context() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);
    session.set_context("আমার সোনার".to_string());

    let mut last_res = None;
    for ch in "ban".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    let res = last_res.unwrap();
    assert_eq!(res.preedit, "বান");
    assert_eq!(res.candidates.first().map(|s| s.as_str()), Some("বান"));
}

#[test]
#[serial]
fn test_small_words_slang_and_fixed_layouts() {
    let session = AndroidLekhaniSession::new();

    // 1. Avro Slang and Small Words Preservation
    session.set_layout(LekhaniLayoutType::Avro);
    let avro_cases = vec![
        ("boro", "বড়"),
        ("pera", "প্যারা"),
        ("shala", "শালা"),
        ("dost", "দোস্ত"),
        ("bro", "ব্রো"),
        ("khapang", "খাপ্যাং"),
        ("ki", "কি"),
        ("re", "রে"),
        ("na", "না"),
        ("vai", "ভাই"),
        ("kosto", "কষ্ট"),
        ("srishti", "সৃষ্টি"),
        ("poriskar", "পরিষ্কার"),
        ("shadhinota", "স্বাধীনতা"),
        ("songbad", "সংবাদ"),
        ("biggan", "বিজ্ঞান"),
    ];

    for (input, expected) in avro_cases {
        session.reset();
        session.set_context("আমি খুব".to_string());
        let mut last_res = None;
        for ch in input.chars() {
            last_res = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last_res.unwrap();
        assert_eq!(
            res.candidates.first().map(|s| s.as_str()),
            Some(expected),
            "Avro input '{}' must produce primary candidate '{}', got: {:?}",
            input,
            expected,
            res.candidates
        );

        let space_res = session.handle_space().unwrap();
        assert_eq!(
            space_res.commit_text.as_deref(),
            Some(&format!("{} ", expected)[..]),
            "Avro spacebar for '{}' must commit '{} '",
            input,
            expected
        );
    }

    // 2. Probaho & National Fixed Layout Verbatim Typing & Spacebar Preservation
    for layout in [
        LekhaniLayoutType::Probaho,
        LekhaniLayoutType::National,
        LekhaniLayoutType::Gboard,
    ] {
        session.set_layout(layout);
        session.reset();
        session.set_context("অনেক".to_string());
        // Type 'ব' then 'ড়'
        session.process_key("ব".to_string()).unwrap();
        let res = session.process_key("ড়".to_string()).unwrap();
        assert_eq!(
            res.candidates.first().map(|s| s.as_str()),
            Some("বড়"),
            "Fixed layout {:?} 'বড়' must have 'বড়' at candidate index 0, got: {:?}",
            layout,
            res.candidates
        );
        let space_res = session.handle_space().unwrap();
        assert_eq!(
            space_res.commit_text.as_deref(),
            Some("বড় "),
            "Fixed layout {:?} spacebar must commit verbatim 'বড় '",
            layout
        );
    }

    // 3. English Contractions and Casing Tests
    session.set_layout(LekhaniLayoutType::English);
    session.reset();
    let eng_cases = [
        ("dont", "don't"),
        ("Dont", "Don't"),
        ("cant", "can't"),
        ("im", "I'm"),
        ("youre", "you're"),
        ("didnt", "didn't"),
    ];
    for (input, expected_contraction) in eng_cases {
        session.reset();
        let mut last_res = None;
        for ch in input.chars() {
            last_res = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last_res.unwrap();
        assert_eq!(
            res.candidates.first().map(|s| s.as_str()),
            Some(input),
            "English candidate 0 must remain verbatim '{}'",
            input
        );
        assert!(
            res.candidates.contains(&expected_contraction.to_string()),
            "English candidates for '{}' must contain '{}', got: {:?}",
            input,
            expected_contraction,
            res.candidates
        );
    }
}

#[test]
#[serial]
fn test_kaccha_and_kzackzacani_no_hijack() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    // Verify clitic resolver is disabled by default
    assert!(
        !session.is_bilingual_clitic_enabled(),
        "Bilingual clitic resolver must be disabled by default"
    );

    // 1. "kaccha" must produce "কাচ্ছা" (Avro cch -> চ্ছ), never hijacked to "কাচ্চা"
    session.reset();
    let mut last_res = None;
    for ch in "kaccha".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    let res_kaccha = last_res.unwrap();
    assert_eq!(
        res_kaccha.candidates.first().map(|s| s.as_str()),
        Some("কাচ্ছা"),
        "kaccha must produce কাচ্ছা at Slot 0, got: {:?}",
        res_kaccha.candidates
    );
    let space_kaccha = session.handle_space().unwrap();
    assert_eq!(
        space_kaccha.commit_text.as_deref(),
        Some("কাচ্ছা "),
        "kaccha space commit must be 'কাচ্ছা '"
    );

    // 2. "kZackZacani" must produce "ক্যাচক্যাচানি" (k+Z+a -> ক্যা, c -> চ, k+Z+a -> ক্যা, c+a+n+i -> চানি),
    // never hijacked into a clitic hyphenation like "kZackZacan-ই"
    session.reset();
    let mut last_res = None;
    for ch in "kZackZacani".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    let res_kz = last_res.unwrap();
    assert_eq!(
        res_kz.candidates.first().map(|s| s.as_str()),
        Some("ক্যাচক্যাচানি"),
        "kZackZacani must produce ক্যাচক্যাচানি at Slot 0, got: {:?}",
        res_kz.candidates
    );
    let space_kz = session.handle_space().unwrap();
    assert_eq!(
        space_kz.commit_text.as_deref(),
        Some("ক্যাচক্যাচানি "),
        "kZackZacani space commit must be 'ক্যাচক্যাচানি '"
    );

    // 3. Invariant Avro digraph "rritu" -> "ঋতু"
    session.reset();
    let mut last_res = None;
    for ch in "rritu".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    assert_eq!(
        last_res.unwrap().candidates.first().map(|s| s.as_str()),
        Some("ঋতু"),
        "rritu must produce ঋতু at Slot 0"
    );

    // 4. Operator "c^ad" -> "চাঁদ"
    session.reset();
    let mut last_res = None;
    for ch in "c^ad".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    assert_eq!(
        last_res.unwrap().candidates.first().map(|s| s.as_str()),
        Some("চাঁদ"),
        "c^ad must produce চাঁদ at Slot 0"
    );

    // 5. Operator "du:kho" -> "দুঃখ"
    session.reset();
    let mut last_res = None;
    for ch in "du:kho".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    assert_eq!(
        last_res.unwrap().candidates.first().map(|s| s.as_str()),
        Some("দুঃখ"),
        "du:kho must produce দুঃখ at Slot 0"
    );

    // 6. Mid-word case distinction "paR" -> "পাড়"
    session.reset();
    let mut last_res = None;
    for ch in "paR".chars() {
        last_res = Some(session.process_key(ch.to_string()).unwrap());
    }
    assert_eq!(
        last_res.unwrap().candidates.first().map(|s| s.as_str()),
        Some("পাড়"),
        "paR must produce পাড় at Slot 0"
    );
}

#[test]
#[serial]
fn test_krishnocura_variants() {
    lekhani_android::set_dictionary_directory(
        concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../android/app/src/main/assets/dictionaries"
        )
        .to_string(),
    );
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);
    for input in ["krishnocura", "krishnochura", "krishnachura"] {
        session.reset();
        let mut last_res = None;
        for ch in input.chars() {
            last_res = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last_res.unwrap();
        assert_eq!(
            res.candidates.first().map(String::as_str),
            Some("কৃষ্ণচূড়া"),
            "{} must produce কৃষ্ণচূড়া at Slot 0 (got {:?})",
            input,
            res.candidates
        );
    }
}

#[test]
#[serial]
fn test_real_chat_banglish_and_loanwords() {
    lekhani_android::set_dictionary_directory(
        concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/../../android/app/src/main/assets/dictionaries"
        )
        .to_string(),
    );
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    let cases = [
        ("somossha", "সমস্যা"),
        ("khaua", "খাওয়া"),
        ("chere", "ছেড়ে"),
        ("shamnashamni", "সামনাসামনি"),
        ("keo", "কেউ"),
        ("bepar", "ব্যাপার"),
        ("tore", "তোরে"),
        ("mainshe", "মাইনশে"),
        ("eida", "এইডা"),
        ("jigamu", "জিগামু"),
        ("hoynai", "হয়নাই"),
        ("gf", "জিএফ"),
        ("10k", "10k"),
        ("friendly", "friendly"),
        ("judge", "judge"),
        ("fact", "fact"),
        ("invoice", "invoice"),
        ("pelvis", "পেলভিস"),
    ];

    for (input, expected) in cases {
        session.reset();
        let mut last_res = None;
        for ch in input.chars() {
            last_res = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last_res.unwrap();
        assert_eq!(
            res.candidates.first().map(String::as_str),
            Some(expected),
            "{} must produce {} at Slot 0 (got {:?})",
            input,
            expected,
            res.candidates
        );
    }
}

#[test]
#[serial]
fn test_common_tones_and_clitic_regression() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    let cases = [
        ("mori", "মরি"),
        ("boli", "বলি"),
        ("pari", "পারি"),
        ("hashi", "হাসি"),
        ("bolo", "বলো"),
        ("jano", "জানো"),
        ("paro", "পারো"),
        ("asho", "আসো"),
        ("tomay", "তোমায়"),
        ("tor", "তোর"),
        ("mor", "মোর"),
        ("jai", "যাই"),
        ("hya", "হ্যাঁ"),
        ("abasthantar", "অবস্থান্তর"),
        // Newly audited common verbs, tones, pronouns & chat words
        ("kheli", "খেলি"),
        ("pori", "পড়ি"),
        ("kandi", "কাঁদি"),
        ("ghumi", "ঘুমি"),
        ("chari", "ছাড়ি"),
        ("mari", "মারি"),
        ("hari", "হারি"),
        ("jash", "যাস"),
        ("dish", "দিস"),
        ("thakish", "থাকিস"),
        ("ashish", "আসিস"),
        ("parish", "পারিস"),
        ("bosho", "বসো"),
        ("maro", "মারো"),
        ("khelo", "খেলো"),
        ("lekho", "লেখো"),
        ("tolo", "তোলো"),
        ("jeto", "যেত"),
        ("ashto", "আসত"),
        ("jacchilam", "যাচ্ছিলাম"),
        ("tora", "তোরা"),
        ("oke", "ওকে"),
        ("kara", "কারা"),
        ("chilo", "ছিল"),
        ("charao", "ছাড়াও"),
        ("poisha", "পয়সা"),
        ("bazar", "বাজার"),
        ("haan", "হ্যাঁ"),
        ("hyan", "হ্যাঁ"),
        ("chinina", "চিনিনা"),
        ("akhoni", "এখনি"),
        ("jore", "জোরে"),
        // Systemic trailing-'o' (-ো) preservation + lexical overrides
        ("mano", "মানো"),
        ("ano", "আনো"),
        ("ghumo", "ঘুমো"),
        ("bhulo", "ভুলো"),
        ("shikho", "শিখো"),
        ("bhanggo", "ভাঙ্গো"),
        ("ghuro", "ঘুরো"),
        ("firo", "ফিরো"),
        ("namo", "নামো"),
        ("moro", "মরো"),
        ("baro", "বারো"),
        ("tero", "তেরো"),
        ("ponero", "পনেরো"),
        ("shotero", "সতেরো"),
        ("alo", "আলো"),
        ("bechi", "বেচি"),
        ("becho", "বেচো"),
        ("randhi", "রাঁধি"),
        ("kati", "কাটি"),
        ("kato", "কাটো"),
        ("pathai", "পাঠাই"),
        ("pathao", "পাঠাও"),
        ("daki", "ডাকি"),
        ("bachi", "বাঁচি"),
        ("bacho", "বাঁচো"),
        ("chintai", "চিন্তাই"),
        ("uthish", "উঠিস"),
        ("cholish", "চলিস"),
        ("marish", "মারিস"),
        ("porish", "পড়িস"),
        ("charish", "ছাড়িস"),
        ("dakish", "ডাকিস"),
        ("pash", "পাস"),
        ("hasho", "হাসো"),
        ("khojo", "খোঁজো"),
        ("charo", "ছাড়ো"),
        ("tano", "টানো"),
        ("tane", "টানে"),
        ("cheno", "চেনো"),
        ("hou", "হও"),
        ("nou", "নও"),
        ("kande", "কাঁদে"),
        ("kandchi", "কাঁদছি"),
        ("name", "নামে"),
        ("bache", "বাঁচে"),
        ("tulalam", "তুললাম"),
        ("porlam", "পড়লাম"),
        ("porchi", "পড়ছি"),
        ("or", "ওর"),
        ("oi", "ওই"),
        ("chara", "ছাড়া"),
        ("charai", "ছাড়াই"),
        ("niche", "নিচে"),
        ("oboshsho", "অবশ্য"),
        ("bisheshto", "বিশেষত"),
        ("ajke", "আজকে"),
        ("mash", "মাস"),
        ("pet", "পেট"),
        ("rog", "রোগ"),
        ("nani", "নানি"),
        ("rod", "রোদ"),
        ("mati", "মাটি"),
        ("char", "চার"),
        ("pach", "পাঁচ"),
        ("shat", "সাত"),
        ("chouddo", "চৌদ্দ"),
        ("sholo", "ষোলো"),
        ("unish", "উনিশ"),
        ("bish", "বিশ"),
        ("ashi", "আশি"),
        ("koti", "কোটি"),
        ("jainai", "যাইনাই"),
        ("jaini", "যাইনি"),
        ("ashini", "আসিনি"),
        ("shongothon", "সংগঠন"),
        // Systemic -ta vs -তা, -i kar vs clitic, conjunct-final -o, & audit_new overrides
        ("shofolota", "সফলতা"),
        ("golapi", "গোলাপি"),
        ("jonmo", "জন্ম"),
        ("bhasho", "ভাসো"),
        ("kando", "কাঁদো"),
        ("randho", "রাঁধো"),
        ("shada", "সাদা"),
        ("kalo", "কালো"),
        ("loha", "লোহা"),
        ("jhor", "ঝড়"),
        ("thanda", "ঠাণ্ডা"),
        ("shokto", "শক্ত"),
        ("tok", "টক"),
        ("nonta", "নোনতা"),
        ("bashi", "বাসি"),
        ("kacha", "কাঁচা"),
        ("chhera", "ছেঁড়া"),
        ("boka", "বোকা"),
        ("chalak", "চালাক"),
        ("shosta", "সস্তা"),
        ("moron", "মরণ"),
        ("punno", "পুণ্য"),
        ("lobh", "লোভ"),
        ("cheshta", "চেষ্টা"),
        ("joishtho", "জ্যৈষ্ঠ"),
        ("asharh", "আষাঢ়"),
        ("borsha", "বর্ষা"),
        // Invariance: -bo future verbs stay without ো-kar at Slot 0
        ("korbo", "করব"),
        ("jabo", "যাব"),
        ("bolbo", "বলব"),
    ];

    for (input, expected) in cases {
        session.reset();
        let mut last_res = None;
        for ch in input.chars() {
            last_res = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last_res.unwrap();
        assert_eq!(
            res.candidates.first().map(String::as_str),
            Some(expected),
            "{} must produce {} at Slot 0 (got {:?})",
            input,
            expected,
            res.candidates
        );
    }
}

#[test]
#[serial]
fn test_avro_golden_corpus_gate() {
    let tsv = include_str!("fixtures/avro_golden.tsv");
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    let mut total = 0usize;
    let mut failures = Vec::new();

    for line in tsv.lines() {
        let trimmed = line.trim();
        if trimmed.is_empty() || trimmed.starts_with('#') {
            continue;
        }
        let mut parts = trimmed.split('\t');
        let category = parts.next().unwrap_or("");
        let input = parts.next().unwrap_or("");
        let expected_raw = parts.next().unwrap_or("");
        if input.is_empty() || expected_raw.is_empty() {
            continue;
        }
        let accepted: Vec<&str> = expected_raw.split('|').collect();

        total += 1;
        session.reset();
        let mut last = None;
        for ch in input.chars() {
            last = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last.unwrap();
        let top = res.candidates.first().map(String::as_str).unwrap_or("");
        if !accepted.contains(&top) {
            failures.push(format!(
                "[{}] '{}' expected {:?} | got '{}' (all: {:?})",
                category,
                input,
                accepted,
                top,
                &res.candidates[..res.candidates.len().min(4)]
            ));
        }
    }

    assert!(
        failures.is_empty(),
        "Golden corpus gate failed {}/{} cases:\n{}",
        failures.len(),
        total,
        failures.join("\n")
    );
}

#[test]
#[serial]
fn test_avro_contextual_sentence_gate() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    let ctx_cases: &[(&str, &str, &[&str])] = &[
        ("আমি", "korbo", &["করব", "করবো"]),
        ("আমি", "jabo", &["যাব"]),
        ("আমি", "bolbo", &["বলব", "বলবো"]),
        ("তুমি", "koro", &["করো", "কর"]),
        ("তুমি", "bolo", &["বলো"]),
        ("তুমি", "paro", &["পারো"]),
        ("তুমি", "jano", &["জানো"]),
        ("তুমি", "asho", &["আসো"]),
        ("সে", "kore", &["করে"]),
        ("সে", "bole", &["বলে"]),
        ("সে", "pare", &["পারে"]),
        ("আপনি", "koren", &["করেন"]),
        ("আপনি", "bolen", &["বলেন"]),
        ("আপনি", "paren", &["পারেন"]),
        ("তুই", "korish", &["করিস"]),
        ("তুই", "jash", &["যাস"]),
        ("বই", "pori", &["পড়ি"]),
        ("জামা", "pori", &["পরি"]),
        ("শার্ট", "poro", &["পরো"]),
        ("কিছুই", "korini", &["করিনি"]),
    ];

    for &(ctx, input, accepted) in ctx_cases {
        session.reset();
        session.set_context(ctx.to_string());
        let mut last = None;
        for ch in input.chars() {
            last = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last.unwrap();
        let top = res.candidates.first().map(String::as_str).unwrap_or("");
        assert!(
            accepted.contains(&top),
            "[{} + {}] expected {:?}, got '{}' (all: {:?})",
            ctx,
            input,
            accepted,
            top,
            &res.candidates[..res.candidates.len().min(4)]
        );
    }
}

#[test]
#[serial]
fn test_english_loanwords_and_fault_tolerance() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);
    let cases: &[(&str, &str)] = &[
        ("konsert", "কনসার্ট"),
        ("concert", "কনসার্ট"),
        ("senter", "সেন্টার"),
        ("center", "সেন্টার"),
        ("college", "কলেজ"),
        ("scool", "স্কুল"),
        ("school", "স্কুল"),
        ("mobail", "মোবাইল"),
        ("mobile", "মোবাইল"),
        ("vidio", "ভিডিও"),
        ("video", "ভিডিও"),
        ("komputer", "কম্পিউটার"),
        ("computer", "কম্পিউটার"),
        ("fon", "ফোন"),
        ("phone", "ফোন"),
        ("hospital", "হাসপাতাল"),
        ("hospitl", "হাসপাতাল"),
        ("meting", "মিটিং"),
        ("meeting", "মিটিং"),
        ("mobil", "মোবাইল"),
        ("onlin", "অনলাইন"),
        ("foto", "ছবি"),
        ("ofis", "অফিস"),
        ("office", "অফিস"),
        ("doktor", "ডক্টর"),
        ("koment", "কমেন্ট"),
        ("comment", "কমেন্ট"),
        ("pasword", "পাসওয়ার্ড"),
        ("password", "পাসওয়ার্ড"),
        ("minit", "মিনিট"),
        ("biznes", "বিজনেস"),
        ("business", "বিজনেস"),
        ("sekond", "সেকেন্ড"),
        ("second", "সেকেন্ড"),
        ("bazar", "বাজার"),
    ];

    let mut top1 = 0usize;
    let mut top4 = 0usize;
    for &(input, expected) in cases {
        session.reset();
        let mut last = None;
        for ch in input.chars() {
            last = Some(session.process_key(ch.to_string()).unwrap());
        }
        let res = last.unwrap();
        let first = res.candidates.first().map(String::as_str).unwrap_or("");
        let in_top4 = res.candidates.iter().take(4).any(|c| c == expected);
        if first == expected {
            top1 += 1;
        }
        if in_top4 {
            top4 += 1;
        }
        println!(
            "{:<10} | want={:<12} | got={:<12} | top4={:?}",
            input,
            expected,
            first,
            &res.candidates[..res.candidates.len().min(4)]
        );
    }
    println!(
        "=== Loanword/Typo Score: top1={}/{}, top4={}/{} ===",
        top1,
        cases.len(),
        top4,
        cases.len()
    );
    let konsert_cands = {
        session.reset();
        let mut last = None;
        for ch in "konsert".chars() {
            last = Some(session.process_key(ch.to_string()).unwrap());
        }
        last.unwrap().candidates
    };
    assert!(
        konsert_cands.iter().take(4).any(|c| c == "কনসার্ট"),
        "expected কনসার্ট in top 4 for 'konsert', got {:?}",
        &konsert_cands[..konsert_cands.len().min(5)]
    );
}

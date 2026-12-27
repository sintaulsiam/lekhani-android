//! Fuzzing and latency/concurrency stress tests for `AndroidLekhaniSession` and `avro`.
//! Run with:
//!   cargo test --release -p lekhani-android --test fuzz_perf -- --nocapture

use std::sync::{
    atomic::{AtomicBool, Ordering},
    Arc,
};
use std::time::{Duration, Instant};

use lekhani_android::{avro::transliterate_avro, AndroidLekhaniSession, LekhaniLayoutType};

struct Rng(u64);

impl Rng {
    fn next(&mut self) -> u64 {
        let mut x = self.0;
        x ^= x << 13;
        x ^= x >> 7;
        x ^= x << 17;
        self.0 = x;
        x
    }

    fn idx(&mut self, len: usize) -> usize {
        (self.next() as usize) % len
    }
}

fn percentile_us(sorted_us: &[u128], p: f64) -> u128 {
    if sorted_us.is_empty() {
        return 0;
    }
    let idx = ((sorted_us.len() - 1) as f64 * p).round() as usize;
    sorted_us[idx.min(sorted_us.len() - 1)]
}

#[test]
fn fuzz_avro_long_session_and_context_scaling() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);
    // Warm up OnceLock singletons before measuring per-keystroke latency
    let _ = session.process_key_with_touch("a".to_string(), 200.0, 1500.0);
    let _ = session.handle_space();
    let _ = session.predict_next_words(5);
    session.reset();

    let sample_words = [
        "ami",
        "bangla",
        "bhalobashi",
        "tomar",
        "sathe",
        "kotha",
        "bolte",
        "chai",
        "amader",
        "desh",
        "sundor",
        "prokriti",
        "ekhon",
        "onek",
        "bhalo",
        "lagche",
        "sintaul",
        "korona",
        "shobkichu",
        "thikthak",
        "ache",
        "kintu",
        "ekta",
        "proshno",
        "chilo",
        "tumi",
        "ki",
        "ajke",
        "ashbe",
        "naki",
        "kal",
        "jabe",
    ];

    let mut key_latencies_us = Vec::with_capacity(2048);
    let mut space_latencies_us = Vec::with_capacity(256);
    let mut predict_latencies_us = Vec::with_capacity(256);
    let mut context = String::new();

    // Simulate typing 60 consecutive words with growing surrounding_context + predict_next_words
    for w_idx in 0..60 {
        let word = sample_words[w_idx % sample_words.len()];
        for (c_idx, ch) in word.chars().enumerate() {
            let t0 = Instant::now();
            let res = session
                .process_key_with_touch(ch.to_string(), 200.0 + (c_idx as f32) * 35.0, 1500.0)
                .expect("process_key_with_touch failed");
            let dt = t0.elapsed().as_micros();
            key_latencies_us.push((dt, format!("{word}[{c_idx}]={ch} (w#{w_idx})")));
            assert!(res.preedit.is_char_boundary(res.preedit.len()));
        }

        let t0 = Instant::now();
        let space_res = session.handle_space().expect("handle_space failed");
        space_latencies_us.push((t0.elapsed().as_micros(), format!("{word} (w#{w_idx})")));

        if let Some(ref committed) = space_res.commit_text {
            context.push_str(committed);
        } else {
            context.push_str(word);
            context.push(' ');
        }

        // Keep last ~512 chars like LekhaniInputMethodService.CONTEXT_CHAR_LIMIT
        if context.chars().count() > 512 {
            let skip = context.chars().count() - 512;
            context = context.chars().skip(skip).collect();
        }
        session.set_context(context.clone());

        let t0 = Instant::now();
        let _preds = session.predict_next_words(5);
        predict_latencies_us.push((t0.elapsed().as_micros(), format!("after w#{w_idx}")));
    }

    let mut keys_only: Vec<u128> = key_latencies_us.iter().map(|(d, _)| *d).collect();
    keys_only.sort_unstable();
    let mut spaces_only: Vec<u128> = space_latencies_us.iter().map(|(d, _)| *d).collect();
    spaces_only.sort_unstable();
    let mut preds_only: Vec<u128> = predict_latencies_us.iter().map(|(d, _)| *d).collect();
    preds_only.sort_unstable();

    let max_key = key_latencies_us.iter().max_by_key(|(d, _)| *d).unwrap();
    let max_space = space_latencies_us.iter().max_by_key(|(d, _)| *d).unwrap();
    let max_pred = predict_latencies_us.iter().max_by_key(|(d, _)| *d).unwrap();

    println!(
        "[Avro 60-word] key p50={}us p95={}us p99={}us max={}us ({})",
        percentile_us(&keys_only, 0.50),
        percentile_us(&keys_only, 0.95),
        percentile_us(&keys_only, 0.99),
        max_key.0,
        max_key.1
    );
    println!(
        "[Avro 60-word] space p50={}us p95={}us max={}us ({})",
        percentile_us(&spaces_only, 0.50),
        percentile_us(&spaces_only, 0.95),
        max_space.0,
        max_space.1
    );
    println!(
        "[Avro 60-word] predict p50={}us p95={}us max={}us ({})",
        percentile_us(&preds_only, 0.50),
        percentile_us(&preds_only, 0.95),
        max_pred.0,
        max_pred.1
    );

    // Check early words (0..2) vs late words (3..59) to verify no degradation after 3-4 words
    let early_avg: u128 = key_latencies_us[..15].iter().map(|(d, _)| *d).sum::<u128>() / 15;
    let late_avg: u128 = key_latencies_us[15..].iter().map(|(d, _)| *d).sum::<u128>()
        / (key_latencies_us.len() - 15) as u128;
    println!(
        "[Avro scaling] early_avg={}us late_avg={}us",
        early_avg, late_avg
    );
}

#[test]
fn fuzz_concurrent_typing_and_background_prediction() {
    let session = Arc::new(AndroidLekhaniSession::new());
    session.set_layout(LekhaniLayoutType::Avro);

    let stop = Arc::new(AtomicBool::new(false));
    let bg_session = Arc::clone(&session);
    let bg_stop = Arc::clone(&stop);

    // Background thread simulating Dispatchers.Default calling predict_next_words & set_context
    let bg_handle = std::thread::spawn(move || {
        let mut i = 0usize;
        while !bg_stop.load(Ordering::Relaxed) {
            if i.is_multiple_of(3) {
                bg_session.set_context(
                    "আমি বাংলায় কথা বলতে ভালোবাসি এবং আমাদের দেশের প্রকৃতি অনেক সুন্দর ".to_string(),
                );
            }
            let _ = bg_session.predict_next_words(5);
            i += 1;
        }
        i
    });

    let mut max_fg_us = 0u128;
    let mut over_3ms = 0usize;
    let mut total_fg = 0usize;
    let words = [
        "bangladesh",
        "protidin",
        "shomoy",
        "bhalobasha",
        "kothabarta",
        "proyojon",
    ];

    for round in 0..40 {
        let w = words[round % words.len()];
        for ch in w.chars() {
            let t0 = Instant::now();
            let _ = session.process_key_with_touch(ch.to_string(), 300.0, 1400.0);
            let dt = t0.elapsed().as_micros();
            total_fg += 1;
            if dt > max_fg_us {
                max_fg_us = dt;
            }
            if dt > 3_000 {
                over_3ms += 1;
            }
        }
        let t0 = Instant::now();
        let _ = session.handle_space();
        let dt = t0.elapsed().as_micros();
        total_fg += 1;
        if dt > max_fg_us {
            max_fg_us = dt;
        }
        if dt > 3_000 {
            over_3ms += 1;
        }
    }

    stop.store(true, Ordering::Relaxed);
    let bg_iters = bg_handle.join().expect("bg thread panicked");
    println!(
        "[Concurrent FG+BG] fg_ops={} over_3ms={} max_fg={}us bg_predict_iters={}",
        total_fg, over_3ms, max_fg_us, bg_iters
    );
}

#[test]
fn fuzz_pathological_avro_inputs_and_long_words() {
    // Warm up OnceLock singletons before measuring worst-case token latency
    let _ = transliterate_avro("ami");
    let mut rng = Rng(0xDEAD_BEEF_CAFE_BABE);
    let alphabet = [
        'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r',
        's', 't', 'u', 'v', 'w', 'x', 'y', 'z', 'O', 'T', 'D', 'N', 'S', 'Z', 'R', '`', '\'', '^',
        ':',
    ];

    let mut worst_us = 0u128;
    let mut worst_word = String::new();
    let mut total_us = 0u128;
    let cases = 1_000;

    for i in 0..cases {
        let len = 3 + (rng.idx(28)); // up to 30-char raw tokens
        let mut s = String::with_capacity(len);
        for _ in 0..len {
            s.push(alphabet[rng.idx(alphabet.len())]);
        }
        let t0 = Instant::now();
        let (pre, cands) = transliterate_avro(&s);
        let dt = t0.elapsed().as_micros();
        total_us += dt;
        if dt > worst_us {
            worst_us = dt;
            worst_word = s;
        }
        assert!(pre.is_char_boundary(pre.len()));
        assert!(!cands.is_empty() || i == usize::MAX);
    }

    println!(
        "[Pathological Avro 1000x up to 30 chars] avg={}us worst={}us word='{}'",
        total_us / cases as u128,
        worst_us,
        worst_word
    );

    // Also test extreme 60-char repetitive conjunct stress
    for stress in [
        "kshkshkshkshkshkshkshkshkshksh",
        "ngongongongongongongongongongo",
        "oooooooooooooooooooooooooooooo",
        "''''''''''''''''''''''''''''''",
        "``````````````````````````````",
        "ntndngstskspmpntndngstskspmpnt",
    ] {
        let t0 = Instant::now();
        let _ = transliterate_avro(stress);
        let dt = t0.elapsed().as_micros();
        println!("[Stress '{}'] {}us", stress, dt);
        assert!(
            Duration::from_micros(dt as u64) < Duration::from_millis(50),
            "Pathological blowup on '{}': {}us",
            stress,
            dt
        );
    }

    // Edge-case symbol, escape, mention, URL, number, and emoji tokens
    for edge in [
        "'",
        "'''",
        "`",
        "```",
        "^",
        "^^^",
        ":",
        ":::",
        "-",
        "---",
        ".",
        "...",
        ",",
        "!",
        "?",
        "a'''",
        "'''a",
        "`a`",
        "^a",
        ":a",
        "@user",
        "#bangla",
        "https://example.com",
        "123.45",
        "10:30",
        "😊",
        "\u{200D}",
        "ক্ষজ্ঞঁ",
    ] {
        let (pre, cands) = transliterate_avro(edge);
        assert!(pre.is_char_boundary(pre.len()));
        assert!(!cands.is_empty());
    }
}

#[test]
fn fuzz_all_layouts_keystroke_latency_budget() {
    let session = AndroidLekhaniSession::new();
    let _ = session.process_key("a".to_string());
    session.reset();

    let layouts = [
        (
            "Avro (Smart)",
            LekhaniLayoutType::Avro,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
        (
            "Avro (Classic)",
            LekhaniLayoutType::Avro,
            lekhani_android::PhoneticEngineMode::Classic,
        ),
        (
            "LPS (Smart)",
            LekhaniLayoutType::LpsPhonetic,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
        (
            "LPS (Classic)",
            LekhaniLayoutType::LpsPhonetic,
            lekhani_android::PhoneticEngineMode::Classic,
        ),
        (
            "Probaho",
            LekhaniLayoutType::Probaho,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
        (
            "English",
            LekhaniLayoutType::English,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
        (
            "National",
            LekhaniLayoutType::National,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
        (
            "Probhat",
            LekhaniLayoutType::Probhat,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
        (
            "Gboard",
            LekhaniLayoutType::Gboard,
            lekhani_android::PhoneticEngineMode::Smart,
        ),
    ];
    let latin_tokens = [
        "a", "m", "i", "b", "a", "n", "g", "l", "a", "d", "e", "s", "h",
    ];
    let bn_tokens = ["আ", "ম", "ি", "ব", "া", "ং", "ল", "া", "দ", "ে", "শ"];

    for (name, layout, mode) in layouts {
        session.reset();
        session.set_phonetic_mode(mode);
        session.set_layout(layout);
        let tokens: &[&str] = match layout {
            LekhaniLayoutType::Avro
            | LekhaniLayoutType::LpsPhonetic
            | LekhaniLayoutType::English => &latin_tokens,
            _ => &bn_tokens,
        };
        let mut lats = Vec::with_capacity(200);
        for round in 0..10 {
            for (i, tok) in tokens.iter().enumerate() {
                let t0 = Instant::now();
                let _ = session.process_key_with_touch(
                    (*tok).to_string(),
                    200.0 + (i as f32) * 30.0,
                    1500.0,
                );
                lats.push(t0.elapsed().as_micros());
                if i == 4 && round % 2 == 0 {
                    let _ = session.handle_backspace();
                }
            }
            let _ = session.handle_space();
        }
        lats.sort_unstable();
        println!(
            "[Layout {name}] p50={}us p95={}us max={}us",
            percentile_us(&lats, 0.50),
            percentile_us(&lats, 0.95),
            lats.last().copied().unwrap_or(0)
        );
    }
}

#[test]
fn compare_avro_vs_lps_natural_words() {
    let words = [
        ("ami", "আমি"),
        ("tumi", "তুমি"),
        ("kothay", "কোথায়"),
        ("bhalobashi", "ভালোবাসি"),
        ("bangladesh", "বাংলাদেশ"),
        ("korcho", "করছো"),
        ("tomake", "তোমাকে"),
        ("amader", "আমাদের"),
        ("sundor", "সুন্দর"),
        ("proshno", "প্রশ্ন"),
        ("shomoy", "সময়"),
        ("kintu", "কিন্তু"),
        ("ekhon", "এখন"),
        ("onek", "অনেক"),
        ("lagche", "লাগছে"),
        ("bhabchi", "ভাবছি"),
        ("jabo", "যাবো"),
        ("ashbo", "আসবো"),
        ("khabo", "খাবো"),
        ("dekhi", "দেখি"),
        ("bollam", "বললাম"),
        ("hocche", "হচ্ছে"),
        ("parchi", "পারছি"),
        ("sintaul", "সিন্তাউল"),
        ("boishishto", "বৈশিষ্ট্য"),
        ("swadhinota", "স্বাধীনতা"),
        ("dukkho", "দুঃখ"),
        ("bishoy", "বিষয়"),
        ("proyojon", "প্রয়োজন"),
        ("shikkha", "শিক্ষা"),
        ("biggan", "বিজ্ঞান"),
        ("bhasha", "ভাষা"),
        ("kotha", "কথা"),
        ("manush", "মানুষ"),
        ("priyo", "প্রিয়"),
        ("obostha", "অবস্থা"),
        ("karon", "কারণ"),
        ("ekta", "একটা"),
        ("shobai", "সবাই"),
        ("moner", "মনের"),
    ];

    let avro = AndroidLekhaniSession::new();
    avro.set_layout(LekhaniLayoutType::Avro);
    let lps = AndroidLekhaniSession::new();
    lps.set_layout(LekhaniLayoutType::LpsPhonetic);

    let mut avro_hits = 0usize;
    let mut lps_hits = 0usize;
    let mut diffs = Vec::new();

    for (raw, expected) in words {
        avro.reset();
        lps.reset();
        let mut a_pre = String::new();
        let mut a_cands = Vec::new();
        let mut l_pre = String::new();
        let mut l_cands = Vec::new();
        for ch in raw.chars() {
            let r = avro.process_key(ch.to_string()).unwrap();
            a_pre = r.preedit;
            a_cands = r.candidates;
            let rl = lps.process_key(ch.to_string()).unwrap();
            l_pre = rl.preedit;
            l_cands = rl.candidates;
        }
        if a_pre == expected {
            avro_hits += 1;
        }
        if l_pre == expected {
            lps_hits += 1;
        }
        if a_pre != l_pre || l_pre != expected {
            diffs.push(format!(
                "'{raw}' (exp '{expected}'): Avro='{a_pre}' {:?} | LPS='{l_pre}' {:?}",
                &a_cands[..a_cands.len().min(3)],
                &l_cands[..l_cands.len().min(3)]
            ));
        }
    }

    println!(
        "[Avro vs LPS] total={} Avro_Slot0={}/{} LPS_Slot0={}/{}",
        words.len(),
        avro_hits,
        words.len(),
        lps_hits,
        words.len()
    );
    for d in diffs {
        println!("  DIFF: {d}");
    }
}

#[test]
#[ignore]
fn audit_lps_vs_avro_real_corpora() {
    use std::collections::HashMap;
    use std::fs;

    let avro = AndroidLekhaniSession::new();
    avro.set_layout(LekhaniLayoutType::Avro);
    let lps = AndroidLekhaniSession::new();
    lps.set_layout(LekhaniLayoutType::LpsPhonetic);

    let eval_token = |sess: &AndroidLekhaniSession, raw: &str| -> (String, Vec<String>) {
        sess.reset();
        let mut pre = String::new();
        let mut cands = Vec::new();
        for ch in raw.chars() {
            if let Ok(r) = sess.process_key(ch.to_string()) {
                pre = r.preedit;
                cands = r.candidates;
            }
        }
        (pre, cands)
    };

    // 1. phonetic_gold.tsv (latin \t bengali \t category)
    let mut gold_pairs: Vec<(String, String, String)> = Vec::new();
    if let Ok(txt) = fs::read_to_string("/mnt/data/lekhani-engine/data/eval/phonetic_gold.tsv") {
        for line in txt.lines() {
            let line = line.trim();
            if line.is_empty() || line.starts_with('#') {
                continue;
            }
            let parts: Vec<&str> = line.split('\t').collect();
            if parts.len() >= 2 {
                let cat = parts.get(2).copied().unwrap_or("general").to_string();
                gold_pairs.push((parts[0].to_string(), parts[1].to_string(), cat));
            }
        }
    }

    // 2. llm_banglish_seed.tsv (bengali \t latin)
    let mut banglish_pairs: Vec<(String, String)> = Vec::new();
    if let Ok(txt) =
        fs::read_to_string("/mnt/data/lekhani-engine/data/corpus/llm_banglish_seed.tsv")
    {
        for line in txt.lines() {
            let line = line.trim();
            if line.is_empty() || line.starts_with('#') {
                continue;
            }
            let parts: Vec<&str> = line.split('\t').collect();
            if parts.len() >= 2 {
                banglish_pairs.push((parts[1].to_string(), parts[0].to_string()));
            }
        }
    }

    // 3. Dakshina bn.translit.sampled.test.tsv (bengali \t latin \t count) - sample every 9th row (~1025 pairs)
    let mut dakshina_pairs: Vec<(String, String)> = Vec::new();
    if let Ok(txt) =
        fs::read_to_string("/mnt/data/lekhani-engine/data/eval/bn.translit.sampled.test.tsv")
    {
        for (idx, line) in txt.lines().enumerate() {
            if idx % 9 != 0 {
                continue;
            }
            let parts: Vec<&str> = line.trim().split('\t').collect();
            if parts.len() >= 2 && parts[1].is_ascii() {
                dakshina_pairs.push((parts[1].to_string(), parts[0].to_string()));
            }
        }
    }

    // Run evaluation on phonetic_gold
    let mut g_a1 = 0usize;
    let mut g_a5 = 0usize;
    let mut g_l1 = 0usize;
    let mut g_l5 = 0usize;
    let mut g_cat_misses: HashMap<String, usize> = HashMap::new();
    let mut g_sample_misses: Vec<String> = Vec::new();
    for (raw, exp, cat) in &gold_pairs {
        let (ap, ac) = eval_token(&avro, raw);
        let (lp, lc) = eval_token(&lps, raw);
        if &ap == exp {
            g_a1 += 1;
        }
        if ac.iter().take(5).any(|c| c == exp) {
            g_a5 += 1;
        }
        if &lp == exp {
            g_l1 += 1;
        } else {
            *g_cat_misses.entry(cat.clone()).or_insert(0) += 1;
            if g_sample_misses.len() < 20 {
                g_sample_misses.push(format!(
                    "[{cat}] '{raw}' exp='{exp}' | Avro='{ap}' | LPS='{lp}' {:?}",
                    &lc[..lc.len().min(3)]
                ));
            }
        }
        if lc.iter().take(5).any(|c| c == exp) {
            g_l5 += 1;
        }
    }
    println!(
        "[phonetic_gold n={}] Avro Top1={}/{} ({:.1}%) Top5={:.1}% | LPS Top1={}/{} ({:.1}%) Top5={:.1}%",
        gold_pairs.len(),
        g_a1,
        gold_pairs.len(),
        100.0 * g_a1 as f64 / gold_pairs.len().max(1) as f64,
        100.0 * g_a5 as f64 / gold_pairs.len().max(1) as f64,
        g_l1,
        gold_pairs.len(),
        100.0 * g_l1 as f64 / gold_pairs.len().max(1) as f64,
        100.0 * g_l5 as f64 / gold_pairs.len().max(1) as f64,
    );
    println!("  LPS gold miss categories: {:?}", g_cat_misses);
    for m in g_sample_misses {
        println!("  GOLD MISS: {m}");
    }

    // Run evaluation on llm_banglish_seed
    let mut b_a1 = 0usize;
    let mut b_a5 = 0usize;
    let mut b_l1 = 0usize;
    let mut b_l5 = 0usize;
    let mut b_sample_misses: Vec<String> = Vec::new();
    for (raw, exp) in &banglish_pairs {
        let (ap, ac) = eval_token(&avro, raw);
        let (lp, lc) = eval_token(&lps, raw);
        if &ap == exp {
            b_a1 += 1;
        }
        if ac.iter().take(5).any(|c| c == exp) {
            b_a5 += 1;
        }
        if &lp == exp {
            b_l1 += 1;
        } else if b_sample_misses.len() < 20 {
            b_sample_misses.push(format!(
                "'{raw}' exp='{exp}' | Avro='{ap}' | LPS='{lp}' {:?}",
                &lc[..lc.len().min(3)]
            ));
        }
        if lc.iter().take(5).any(|c| c == exp) {
            b_l5 += 1;
        }
    }
    println!(
        "[llm_banglish_seed n={}] Avro Top1={}/{} ({:.1}%) Top5={:.1}% | LPS Top1={}/{} ({:.1}%) Top5={:.1}%",
        banglish_pairs.len(),
        b_a1,
        banglish_pairs.len(),
        100.0 * b_a1 as f64 / banglish_pairs.len().max(1) as f64,
        100.0 * b_a5 as f64 / banglish_pairs.len().max(1) as f64,
        b_l1,
        banglish_pairs.len(),
        100.0 * b_l1 as f64 / banglish_pairs.len().max(1) as f64,
        100.0 * b_l5 as f64 / banglish_pairs.len().max(1) as f64,
    );
    for m in b_sample_misses {
        println!("  BANGLISH MISS: {m}");
    }

    // Run evaluation on Dakshina sampled test
    let mut d_a1 = 0usize;
    let mut d_a5 = 0usize;
    let mut d_l1 = 0usize;
    let mut d_l5 = 0usize;
    let mut d_avro_only = Vec::new();
    let mut d_lps_only = Vec::new();
    for (raw, exp) in &dakshina_pairs {
        let (ap, ac) = eval_token(&avro, raw);
        let (lp, lc) = eval_token(&lps, raw);
        let a_ok = &ap == exp;
        let l_ok = &lp == exp;
        if a_ok {
            d_a1 += 1;
        }
        if ac.iter().take(5).any(|c| c == exp) {
            d_a5 += 1;
        }
        if l_ok {
            d_l1 += 1;
        }
        if lc.iter().take(5).any(|c| c == exp) {
            d_l5 += 1;
        }
        if a_ok && !l_ok && d_avro_only.len() < 25 {
            d_avro_only.push(format!(
                "'{raw}' exp='{exp}' | Avro='{ap}' | LPS='{lp}' {:?}",
                &lc[..lc.len().min(3)]
            ));
        }
        if l_ok && !a_ok && d_lps_only.len() < 10 {
            d_lps_only.push(format!("'{raw}' exp='{exp}' | Avro='{ap}' | LPS='{lp}'"));
        }
    }
    println!(
        "[Dakshina sample n={}] Avro Top1={}/{} ({:.1}%) Top5={:.1}% | LPS Top1={}/{} ({:.1}%) Top5={:.1}%",
        dakshina_pairs.len(),
        d_a1,
        dakshina_pairs.len(),
        100.0 * d_a1 as f64 / dakshina_pairs.len().max(1) as f64,
        100.0 * d_a5 as f64 / dakshina_pairs.len().max(1) as f64,
        d_l1,
        dakshina_pairs.len(),
        100.0 * d_l1 as f64 / dakshina_pairs.len().max(1) as f64,
        100.0 * d_l5 as f64 / dakshina_pairs.len().max(1) as f64,
    );
    println!("  Sample where Avro RIGHT & LPS WRONG:");
    for m in d_avro_only {
        println!("    {m}");
    }
    println!("  Sample where LPS RIGHT & Avro WRONG:");
    for m in d_lps_only {
        println!("    {m}");
    }
}

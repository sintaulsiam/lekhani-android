use lekhani_android::layout::LekhaniLayoutType;
use lekhani_android::session::AndroidLekhaniSession;
use lekhani_android::set_dictionary_directory;
use std::collections::{HashMap, HashSet};
use std::fs;
use std::time::Instant;

fn bengali_to_lps(word: &str) -> String {
    let mut out = String::with_capacity(word.len() * 2);
    let chars: Vec<char> = word.chars().collect();
    let mut i = 0;
    while i < chars.len() {
        let ch = chars[i];
        let next = chars.get(i + 1).copied();
        let is_kar = |c: char| matches!(c, '\u{09BE}'..='\u{09CC}' | '\u{09CD}' | '\u{09D7}');
        // Handle য-ফলা (্ + য) -> "y" in LPS
        if ch == '্' && next == Some('য') {
            out.push('y');
            i += 2;
            continue;
        }
        let cons = match ch {
            'ক' => Some("k"),
            'খ' => Some("kh"),
            'গ' => Some("g"),
            'ঘ' => Some("gh"),
            'ঙ' => Some("ng"),
            'চ' => Some("c"),
            'ছ' => Some("ch"),
            'জ' => Some("j"),
            'ঝ' => Some("jh"),
            'ঞ' => Some("ny"),
            'ট' => Some("t"),
            'ঠ' => Some("th"),
            'ড' => Some("d"),
            'ঢ' => Some("dh"),
            'ণ' => Some("n"),
            'ত' => Some("t"),
            'থ' => Some("th"),
            'দ' => Some("d"),
            'ধ' => Some("dh"),
            'ন' => Some("n"),
            'প' => Some("p"),
            'ফ' => Some("f"),
            'ব' => Some("b"),
            'ভ' => Some("bh"),
            'ম' => Some("m"),
            'য' => Some("j"),
            'র' => Some("r"),
            'ল' => Some("l"),
            'শ' => Some("sh"),
            'ষ' => Some("sh"),
            'স' => Some("s"),
            'হ' => Some("h"),
            'ড়' => Some("r"),
            'ঢ়' => Some("rh"),
            'য়' => Some("y"),
            'ৎ' => Some("t"),
            _ => None,
        };
        if let Some(r) = cons {
            out.push_str(r);
            if let Some(n) = next {
                if !is_kar(n) && i + 1 < chars.len() {
                    out.push('o');
                }
            }
            i += 1;
            continue;
        }
        match ch {
            'অ' => out.push('o'),
            'আ' => out.push('a'),
            'ই' => out.push('i'),
            'ঈ' => out.push('i'),
            'উ' => out.push('u'),
            'ঊ' => out.push('u'),
            'ঋ' => out.push_str("ri"),
            'এ' => out.push('e'),
            'ঐ' => out.push_str("oi"),
            'ও' => out.push('o'),
            'ঔ' => out.push_str("ou"),
            'া' => out.push('a'),
            'ি' => out.push('i'),
            'ী' => out.push('i'),
            'ু' => out.push('u'),
            'ূ' => out.push('u'),
            'ৃ' => out.push_str("ri"),
            'ে' => out.push('e'),
            'ৈ' => out.push_str("oi"),
            'ো' => out.push('o'),
            'ৌ' => out.push_str("ou"),
            'ং' => out.push_str("ng"),
            'ঃ' => out.push('h'),
            'ঁ' | '্' => {}
            _ => {}
        }
        i += 1;
    }
    out
}

fn is_leading_kar(s: &str) -> bool {
    matches!(s.chars().next(), Some('\u{09BE}'..='\u{09CC}' | '\u{09CD}'))
}

fn has_bengali_char(s: &str) -> bool {
    s.chars().any(|c| ('\u{0980}'..='\u{09FF}').contains(&c))
}

fn normalize_cons(c: char) -> Option<char> {
    match c {
        'ক' | 'খ' => Some('ক'),
        'গ' | 'ঘ' => Some('গ'),
        'চ' | 'ছ' => Some('চ'),
        'জ' | 'ঝ' | 'য' => Some('জ'),
        'ঙ' | 'ঞ' | 'ং' => Some('ঙ'),
        'ট' | 'ঠ' | 'ত' | 'থ' | 'ৎ' => Some('ত'),
        'ড' | 'ঢ' | 'দ' | 'ধ' => Some('দ'),
        'ণ' | 'ন' => Some('ন'),
        'প' | 'ফ' => Some('প'),
        'ব' | 'ভ' => Some('ব'),
        'ম' => Some('ম'),
        'র' | 'ড়' | 'ঢ়' => Some('র'),
        'ল' => Some('ল'),
        'শ' | 'ষ' | 'স' => Some('স'),
        'হ' => Some('হ'),
        'য়' => Some('য়'),
        _ => None,
    }
}

fn consonant_skeleton(s: &str) -> Vec<char> {
    s.chars().filter_map(normalize_cons).collect()
}

fn edit_dist(a: &[char], b: &[char]) -> usize {
    let mut dp = vec![0usize; b.len() + 1];
    for (j, slot) in dp.iter_mut().enumerate() {
        *slot = j;
    }
    for (i, &ca) in a.iter().enumerate() {
        let mut prev = dp[0];
        dp[0] = i + 1;
        for (j, &cb) in b.iter().enumerate() {
            let cur = dp[j + 1];
            dp[j + 1] = if ca == cb {
                prev
            } else {
                1 + prev.min(dp[j]).min(dp[j + 1])
            };
            prev = cur;
        }
    }
    dp[b.len()]
}

fn main() {
    let dict_dir = std::path::Path::new("data/dictionaries");
    if dict_dir.exists() {
        set_dictionary_directory(dict_dir.to_string_lossy().to_string());
    }

    let mut seen: HashSet<String> = HashSet::with_capacity(280_000);
    let mut groups: Vec<(&'static str, String, Option<String>)> = Vec::with_capacity(260_000);
    let mut per_group_counts: HashMap<&'static str, usize> = HashMap::new();

    let mut push_capped = |grp: &'static str,
                           input: String,
                           expected: Option<String>,
                           cap: usize|
     -> usize {
        let cur = per_group_counts.get(grp).copied().unwrap_or(0);
        if cur >= cap {
            return cur;
        }
        if input.len() >= 2 && input.len() <= 28 && input.is_ascii() && seen.insert(input.clone()) {
            let next = cur + 1;
            per_group_counts.insert(grp, next);
            groups.push((grp, input, expected));
            return next;
        }
        cur
    };

    // 1. Canonical dictionary (up to 65,000)
    let dict_raw =
        fs::read_to_string("data/dictionaries/dictionary.json").expect("read dictionary.json");
    let dict_map: HashMap<String, Vec<String>> =
        serde_json::from_str(&dict_raw).expect("parse dictionary.json");
    let mut dict_words: Vec<String> = dict_map
        .into_values()
        .flatten()
        .map(|w| lekhani_android::probaho::nfc_normalize(&w))
        .collect();
    dict_words.sort();
    dict_words.dedup();

    for w in &dict_words {
        let lps = bengali_to_lps(w);
        if !lps.is_empty() {
            push_capped("dict_canonical", lps.clone(), Some(w.clone()), 65_000);
            if lps.contains("sh") {
                push_capped(
                    "dict_variants",
                    lps.replacen("sh", "s", 1),
                    Some(w.clone()),
                    65_000,
                );
            }
            if lps.contains("bh") {
                push_capped(
                    "dict_variants",
                    lps.replacen("bh", "v", 1),
                    Some(w.clone()),
                    65_000,
                );
            }
            if lps.contains('o') {
                push_capped(
                    "dict_variants",
                    lps.replacen('o', "a", 1),
                    Some(w.clone()),
                    65_000,
                );
            }
        }
    }

    // 2. Overrides & autocorrect (up to 25,000)
    if let Ok(ov_raw) = fs::read_to_string("data/dictionaries/phonetic_overrides.json") {
        if let Ok(ov_map) = serde_json::from_str::<HashMap<String, serde_json::Value>>(&ov_raw) {
            for k in ov_map.keys() {
                push_capped("overrides_autocorrect", k.to_lowercase(), None, 25_000);
            }
        }
    }
    if let Ok(ac_raw) = fs::read_to_string("data/dictionaries/autocorrect.json") {
        if let Ok(ac_map) = serde_json::from_str::<HashMap<String, String>>(&ac_raw) {
            for (k, v) in ac_map {
                push_capped("overrides_autocorrect", k.to_lowercase(), Some(v), 25_000);
            }
        }
    }

    // 3. Suffixed inflections (up to 50,000)
    let suffixes = [
        "er", "e", "te", "ke", "gulo", "ta", "ti", "ra", "der", "teo", "eo", "tar", "tir",
    ];
    'suf_outer: for w in dict_words.iter().take(15_000) {
        let base = bengali_to_lps(w);
        if base.len() >= 3 && base.len() <= 14 {
            for suf in suffixes {
                if push_capped("suffixed_inflections", format!("{base}{suf}"), None, 50_000)
                    >= 50_000
                {
                    break 'suf_outer;
                }
            }
        }
    }

    // 4. Synthetic OOV names & words (up to 50,000)
    let onsets = [
        "a", "ar", "ak", "ba", "bha", "ca", "da", "de", "fa", "ga", "ha", "ja", "ka", "kha", "la",
        "ma", "na", "pa", "ra", "sa", "sha", "ta", "tha", "za",
    ];
    let middles = [
        "b", "ch", "d", "g", "j", "k", "kh", "l", "m", "n", "p", "r", "rk", "kr", "s", "sh", "t",
        "th", "tr", "nt", "st", "nd",
    ];
    let codas = [
        "a", "am", "an", "ar", "e", "i", "il", "in", "ir", "o", "on", "or", "ul", "un", "ur", "ia",
        "iya", "ika", "ona", "ani", "eb", "ib", "ob", "ub", "asha", "ita", "esh", "osh",
    ];
    let tails = ["", "er", "e", "ta", "ke", "ra"];
    'oov_outer: for o in onsets {
        for m in middles {
            for c in codas {
                for t in tails {
                    if push_capped("oov_synthetic", format!("{o}{m}{c}{t}"), None, 50_000) >= 50_000
                    {
                        break 'oov_outer;
                    }
                }
            }
        }
    }

    // 5. Bilingual clitics (all combinations)
    let en_stems = [
        "WhatsApp", "Google", "YouTube", "Meeting", "API", "Bug", "Code", "Phone", "App", "Link",
        "File", "Chat", "Mail", "Photo", "Video", "Server", "Client", "Build", "Test", "Data",
    ];
    let clitics = [
        "e", "er", "ta", "ti", "te", "ke", "gulo", "gulor", "gulote", "tar", "tir",
    ];
    for st in en_stems {
        for cl in clitics {
            push_capped("bilingual_clitics", format!("{st}{cl}"), None, 5_000);
        }
    }

    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::LpsPhonetic);
    let _ = session.process_key("ami".to_string());

    println!("Total unique LPS test inputs: {}", groups.len());
    println!("Per-group counts: {:?}", per_group_counts);

    let mut dup_cands = 0usize;
    let mut leading_kar = 0usize;
    let mut noisy_slot1 = Vec::new();
    let mut dict_misses = Vec::new();
    let mut dict_total = 0usize;
    let mut dict_hit_top1 = 0usize;
    let mut dict_hit_any = 0usize;
    let mut latencies_us: Vec<u64> = Vec::with_capacity(groups.len());

    let max_run = std::env::var("LPS_AUDIT_MAX")
        .ok()
        .and_then(|v| v.parse::<usize>().ok())
        .unwrap_or(groups.len());

    let t_all = Instant::now();
    for (idx, (grp, input, expected)) in groups.iter().take(max_run).enumerate() {
        if idx > 0 && idx % 25_000 == 0 {
            eprintln!(
                "...processed {idx}/{max_run} ({:.1}s)",
                t_all.elapsed().as_secs_f64()
            );
        }
        session.reset();
        session.set_layout(LekhaniLayoutType::LpsPhonetic);
        let t0 = Instant::now();
        let res = session.process_key(input.clone()).expect("process_key");
        latencies_us.push(t0.elapsed().as_micros() as u64);

        let preedit = res.preedit;
        let cands = res.candidates;

        let uniq: HashSet<&String> = cands.iter().collect();
        if uniq.len() != cands.len() {
            dup_cands += 1;
        }
        if is_leading_kar(&preedit) {
            leading_kar += 1;
        }
        if let Some(s1) = cands.get(1) {
            if has_bengali_char(s1) && has_bengali_char(&preedit) {
                let sk0 = consonant_skeleton(&preedit);
                let sk1 = consonant_skeleton(s1);
                let dist = edit_dist(&sk0, &sk1);
                if dist >= 3 && !sk1.starts_with(&sk0) && noisy_slot1.len() < 20 {
                    noisy_slot1.push((grp, input.clone(), preedit.clone(), s1.clone(), dist));
                }
            }
        }
        if *grp == "dict_canonical" {
            if let Some(exp) = expected {
                dict_total += 1;
                if cands.first() == Some(exp) {
                    dict_hit_top1 += 1;
                }
                if cands.contains(exp) {
                    dict_hit_any += 1;
                } else if dict_misses.len() < 30 {
                    dict_misses.push((
                        input.clone(),
                        exp.clone(),
                        cands.into_iter().take(3).collect::<Vec<_>>(),
                    ));
                }
            }
        }
    }

    let total_secs = t_all.elapsed().as_secs_f64();
    latencies_us.sort_unstable();
    let n = latencies_us.len();
    let p50 = latencies_us[n / 2];
    let p95 = latencies_us[(n * 95) / 100];
    let p99 = latencies_us[(n * 99) / 100];
    let max = latencies_us[n - 1];

    println!(
        "Elapsed: {:.2}s ({:.0} words/sec)",
        total_secs,
        n as f64 / total_secs
    );
    println!("Latency (us): p50={p50}us, p95={p95}us, p99={p99}us, max={max}us");
    println!(
        "Canonical Dict Recall: top1={}/{} ({:.1}%), any={}/{} ({:.1}%)",
        dict_hit_top1,
        dict_total,
        100.0 * dict_hit_top1 as f64 / dict_total.max(1) as f64,
        dict_hit_any,
        dict_total,
        100.0 * dict_hit_any as f64 / dict_total.max(1) as f64
    );
    println!("duplicate_candidates={dup_cands}, leading_kar={leading_kar}");
    println!("dict_miss_samples ({}):", dict_misses.len());
    for m in &dict_misses {
        println!("  {m:?}");
    }
    println!("noisy_slot1_samples ({}):", noisy_slot1.len());
    for e in &noisy_slot1 {
        println!("  {e:?}");
    }
}

//! Stage 1 Real-World Evaluation Gate for LPS & Avro on Android bridge.
//!
//! Measures exact human-typing accuracy on:
//! - `bn.translit.sampled.dev.tsv` (9,279 pairs — tuning split)
//! - `phonetic_gold.tsv` (255 curated gold pairs)
//! - `contextual_eval_200.json` (210 contextual homophone cases)
//!
//! Optionally pass `--test` to evaluate the held-out blind `bn.translit.sampled.test.tsv` split.
//! Categorizes every Top-1 miss into Buckets A–D:
//! - A: Dictionary gap (gold word missing from dictionary.bin)
//! - B: Rule/DFS gap (gold word in dict, not in candidates)
//! - C: Ranking error (gold word in candidates, not Slot 0)
//! - D: OOV miss (gold word not in dict and not in candidates)

use lekhani_android::layout::LekhaniLayoutType;
use lekhani_android::probaho::nfc_normalize;
use lekhani_android::session::{get_core_database, AndroidLekhaniSession, PhoneticEngineMode};
use lekhani_android::set_dictionary_directory;
use serde::Deserialize;
use std::collections::HashMap;
use std::fs;
use std::path::Path;
use std::time::Instant;

#[derive(Deserialize)]
struct CtxEvalFile {
    cases: Vec<CtxCase>,
}

#[derive(Deserialize)]
struct CtxCase {
    context: Vec<String>,
    input: String,
    expected: String,
    #[allow(dead_code)]
    category: Option<String>,
}

#[derive(Default)]
struct BucketStats {
    total: usize,
    top1: usize,
    top3: usize,
    any_hit: usize,
    any_attested_top1: usize,
    bucket_a_dict_gap: usize,
    bucket_b_rule_gap_in_dict: usize,
    bucket_c_rank_err: usize,
    bucket_d_oov_miss: usize,
    latencies_us: Vec<u64>,
    sample_b: Vec<(String, String, Vec<String>)>,
    sample_c: Vec<(String, String, Vec<String>)>,
}

impl BucketStats {
    fn record(
        &mut self,
        input: &str,
        expected: &str,
        attested: Option<&[String]>,
        cands: &[String],
        in_dict: bool,
        lat_us: u64,
    ) {
        self.total += 1;
        self.latencies_us.push(lat_us);
        let exp_nfc = nfc_normalize(expected);
        let top = cands.first().map(|s| nfc_normalize(s)).unwrap_or_default();
        let top_ok = top == exp_nfc;
        let attested_ok =
            top_ok || attested.is_some_and(|list| list.iter().any(|w| nfc_normalize(w) == top));
        if attested_ok {
            self.any_attested_top1 += 1;
        }
        if top_ok {
            self.top1 += 1;
            self.top3 += 1;
            self.any_hit += 1;
            return;
        }
        let pos = cands.iter().position(|c| nfc_normalize(c) == exp_nfc);
        match pos {
            Some(i) => {
                if i < 3 {
                    self.top3 += 1;
                }
                self.any_hit += 1;
                self.bucket_c_rank_err += 1;
                if self.sample_c.len() < 15 {
                    self.sample_c.push((
                        input.to_string(),
                        exp_nfc,
                        cands.iter().take(4).cloned().collect(),
                    ));
                }
            }
            None => {
                if in_dict {
                    self.bucket_b_rule_gap_in_dict += 1;
                    if self.sample_b.len() < 15 {
                        self.sample_b.push((
                            input.to_string(),
                            exp_nfc,
                            cands.iter().take(3).cloned().collect(),
                        ));
                    }
                } else {
                    self.bucket_a_dict_gap += 1;
                    self.bucket_d_oov_miss += 1;
                }
            }
        }
    }

    fn print_summary(&mut self, label: &str) {
        self.latencies_us.sort_unstable();
        let n = self.latencies_us.len().max(1);
        let p50 = self.latencies_us.get(n / 2).copied().unwrap_or(0);
        let p95 = self.latencies_us.get((n * 95) / 100).copied().unwrap_or(0);
        let p99 = self.latencies_us.get((n * 99) / 100).copied().unwrap_or(0);
        let t = self.total.max(1) as f64;
        println!(
            "=== {label} (N={}) ===\n  Top-1={}/{} ({:.2}%) | AnyAtt={:.2}% | Top-3={:.2}% | Any={:.2}%\n  Buckets: B(in-dict miss)={} ({:.1}%) | C(rank err)={} ({:.1}%) | A/D(OOV/dict gap)={} ({:.1}%)\n  Latency: p50={}us p95={}us p99={}us",
            self.total,
            self.top1,
            self.total,
            100.0 * self.top1 as f64 / t,
            100.0 * self.any_attested_top1 as f64 / t,
            100.0 * self.top3 as f64 / t,
            100.0 * self.any_hit as f64 / t,
            self.bucket_b_rule_gap_in_dict,
            100.0 * self.bucket_b_rule_gap_in_dict as f64 / t,
            self.bucket_c_rank_err,
            100.0 * self.bucket_c_rank_err as f64 / t,
            self.bucket_a_dict_gap,
            100.0 * self.bucket_a_dict_gap as f64 / t,
            p50,
            p95,
            p99,
        );
        if !self.sample_b.is_empty() {
            println!("  Sample Bucket B (in-dict missed):");
            for (inp, exp, got) in &self.sample_b {
                println!("    {inp} -> expected {exp}, got {got:?}");
            }
        }
        if !self.sample_c.is_empty() {
            println!("  Sample Bucket C (rank error):");
            for (inp, exp, got) in &self.sample_c {
                println!("    {inp} -> expected {exp}, got {got:?}");
            }
        }
    }
}

type TranslitDataset = (Vec<(String, String)>, HashMap<String, Vec<String>>);

fn load_translit_tsv(path: &Path) -> TranslitDataset {
    let text = fs::read_to_string(path).unwrap_or_else(|e| panic!("read {path:?}: {e}"));
    let mut rows = Vec::new();
    let mut attested: HashMap<String, Vec<String>> = HashMap::new();
    for line in text.lines() {
        let mut parts = line.split('\t');
        let (Some(bn), Some(roman)) = (parts.next(), parts.next()) else {
            continue;
        };
        let bn = nfc_normalize(bn.trim());
        let roman = roman.trim().to_string();
        if bn.is_empty() || roman.is_empty() {
            continue;
        }
        attested.entry(roman.clone()).or_default().push(bn.clone());
        rows.push((roman, bn));
    }
    (rows, attested)
}

fn load_gold_tsv(path: &Path) -> Vec<(String, String)> {
    let text = fs::read_to_string(path).unwrap_or_else(|e| panic!("read {path:?}: {e}"));
    let mut rows = Vec::new();
    for line in text.lines() {
        if line.starts_with('#') || line.trim().is_empty() {
            continue;
        }
        let mut parts = line.split('\t');
        let (Some(roman), Some(bn)) = (parts.next(), parts.next()) else {
            continue;
        };
        let roman = roman.trim().to_string();
        let bn = nfc_normalize(bn.trim());
        if !roman.is_empty() && !bn.is_empty() {
            rows.push((roman, bn));
        }
    }
    rows
}

fn eval_mode(
    label: &str,
    use_lps: bool,
    translit_rows: &[(String, String)],
    attested: &HashMap<String, Vec<String>>,
    gold_rows: &[(String, String)],
    ctx_cases: &[CtxCase],
) {
    let db = get_core_database();
    let session = AndroidLekhaniSession::new();
    session.set_layout(if use_lps {
        LekhaniLayoutType::LpsPhonetic
    } else {
        LekhaniLayoutType::Avro
    });
    session.set_phonetic_mode(PhoneticEngineMode::Smart);

    let layout = if use_lps {
        LekhaniLayoutType::LpsPhonetic
    } else {
        LekhaniLayoutType::Avro
    };
    let run_word = |input: &str, ctx: &[&str]| -> (Vec<String>, u64) {
        let t0 = Instant::now();
        session.reset();
        session.set_layout(layout);
        session.set_phonetic_mode(PhoneticEngineMode::Smart);
        if !ctx.is_empty() {
            session.set_context(ctx.join(" "));
        }
        let res = session.process_key(input.to_string()).unwrap();
        (res.candidates, t0.elapsed().as_micros() as u64)
    };

    // Warm up
    let _ = run_word("ami", &[]);

    let mut stats_t = BucketStats::default();
    for (roman, bn) in translit_rows {
        let in_dict = db.is_exact_dictionary_word(bn) || db.trie.contains_exact(bn);
        let (cands, us) = run_word(roman, &[]);
        stats_t.record(
            roman,
            bn,
            attested.get(roman).map(Vec::as_slice),
            &cands,
            in_dict,
            us,
        );
    }
    stats_t.print_summary(&format!("{label} / translit"));

    let mut stats_g = BucketStats::default();
    for (roman, bn) in gold_rows {
        let in_dict = db.is_exact_dictionary_word(bn) || db.trie.contains_exact(bn);
        let (cands, us) = run_word(roman, &[]);
        stats_g.record(roman, bn, None, &cands, in_dict, us);
    }
    stats_g.print_summary(&format!("{label} / phonetic_gold"));

    let mut stats_c = BucketStats::default();
    for case in ctx_cases {
        let ctx_refs: Vec<&str> = case.context.iter().map(String::as_str).collect();
        let in_dict =
            db.is_exact_dictionary_word(&case.expected) || db.trie.contains_exact(&case.expected);
        let (cands, us) = run_word(&case.input, &ctx_refs);
        stats_c.record(&case.input, &case.expected, None, &cands, in_dict, us);
    }
    stats_c.print_summary(&format!("{label} / contextual_200"));
}

fn main() {
    let use_test = std::env::args().any(|a| a == "--test");
    let custom_dir = std::env::var("LEKHANI_DICT_DIR").ok();
    let dict_dir = custom_dir.as_deref().map(Path::new).unwrap_or_else(|| {
        Path::new("/mnt/data/lekhani-android/android/app/src/main/assets/dictionaries")
    });
    if dict_dir.exists() {
        set_dictionary_directory(dict_dir.to_string_lossy().to_string());
    }
    let eval_dir = Path::new("/mnt/data/lekhani-engine/data/eval");
    let split = if use_test {
        "bn.translit.sampled.test.tsv"
    } else {
        "bn.translit.sampled.dev.tsv"
    };
    let (translit_rows, attested) = load_translit_tsv(&eval_dir.join(split));
    let gold_rows = load_gold_tsv(&eval_dir.join("phonetic_gold.tsv"));
    let ctx_text = fs::read_to_string(eval_dir.join("contextual_eval_200.json")).unwrap();
    let ctx_file: CtxEvalFile = serde_json::from_str(&ctx_text).unwrap();

    println!(
        "Evaluating split={split} ({} rows), gold={}, ctx={}",
        translit_rows.len(),
        gold_rows.len(),
        ctx_file.cases.len()
    );
    eval_mode(
        "LPS Smart",
        true,
        &translit_rows,
        &attested,
        &gold_rows,
        &ctx_file.cases,
    );
    eval_mode(
        "Avro Smart",
        false,
        &translit_rows,
        &attested,
        &gold_rows,
        &ctx_file.cases,
    );
}

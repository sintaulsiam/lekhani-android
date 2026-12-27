use lekhani_android::session::AndroidLekhaniSession;
use serde::Deserialize;
use std::collections::HashSet;
use std::time::Instant;

#[derive(Deserialize)]
struct EvalPrompt {
    category: String,
    context: String,
    expected: Vec<String>,
    banned_slot0: Vec<String>,
}

#[test]
fn colloquial_next_word_benchmark() {
    let raw = include_str!("data/colloquial_next_word_eval.json");
    let prompts: Vec<EvalPrompt> = serde_json::from_str(raw).expect("valid eval JSON");
    let session = AndroidLekhaniSession::new();

    let mut slot0_banned_hits = 0usize;
    let mut duplicate_prompts = 0usize;
    let mut top1_hits = 0usize;
    let mut top5_hits = 0usize;
    let mut latencies_us: Vec<u128> = Vec::with_capacity(prompts.len());

    for p in &prompts {
        session.reset();
        session.set_context(p.context.clone());

        let t0 = Instant::now();
        let preds = session.predict_next_words(5);
        latencies_us.push(t0.elapsed().as_micros());

        let unique: HashSet<&str> = preds.iter().map(String::as_str).collect();
        if unique.len() != preds.len() {
            duplicate_prompts += 1;
        }
        for w in &preds {
            assert!(
                !w.contains('\u{09DC}') && !w.contains('\u{09DD}') && !w.contains('\u{09DF}'),
                "Non-NFC composition-excluded nukta char in prediction '{w}' for '{ctx}': {preds:?}",
                ctx = p.context
            );
        }
        if let Some(first) = preds.first() {
            if p.banned_slot0.iter().any(|b| b == first) {
                slot0_banned_hits += 1;
            }
            if p.expected.iter().any(|e| e == first) {
                top1_hits += 1;
            }
        }
        if preds
            .iter()
            .any(|cand| p.expected.iter().any(|e| e == cand))
        {
            top5_hits += 1;
        }
        println!("[{:<9}] {:<26} -> {:?}", p.category, p.context, preds);
    }

    latencies_us.sort_unstable();
    let p95_idx = ((latencies_us.len() as f64) * 0.95).ceil() as usize;
    let p95_us = latencies_us
        .get(p95_idx.saturating_sub(1))
        .copied()
        .unwrap_or(0);

    let total = prompts.len();
    println!(
        "\nSummary ({total} prompts): top1={top1_hits}/{total} ({:.1}%), top5={top5_hits}/{total} ({:.1}%), slot0_banned={slot0_banned_hits}/{total}, duplicates={duplicate_prompts}/{total}, p95_latency={:.2} ms",
        (top1_hits as f64 / total as f64) * 100.0,
        (top5_hits as f64 / total as f64) * 100.0,
        p95_us as f64 / 1000.0
    );

    assert_eq!(
        slot0_banned_hits, 0,
        "Banned news-bias token hijacked Slot 0"
    );
    assert_eq!(
        duplicate_prompts, 0,
        "Duplicate next-word predictions detected"
    );
}

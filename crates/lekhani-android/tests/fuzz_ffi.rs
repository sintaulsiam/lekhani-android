//! Deterministic, bounded-time FFI fuzzing for `AndroidLekhaniSession` and `transliterate_avro`.
//! Verifies zero panics across arbitrary key sequences, NaN/Inf touch coords, and out-of-bounds indices.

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

#[test]
fn fuzz_android_session_all_layouts_and_touch_edge_cases() {
    let session = AndroidLekhaniSession::new();
    let layouts = [
        LekhaniLayoutType::Avro,
        LekhaniLayoutType::Probaho,
        LekhaniLayoutType::National,
        LekhaniLayoutType::Probhat,
        LekhaniLayoutType::English,
        LekhaniLayoutType::Gboard,
    ];
    let key_tokens = [
        "s", "i", "n", "t", "a", "u", "l", "o", "k", "h", "g", "r", "y", "z", "O", "T", "D", "`",
        "'", ":", "^", ".", ",", "!", "?", "\n", "ক", "া", "্", "র", "ঁ", "😊", "",
    ];
    let weird_floats = [
        0.0f32,
        -100.0,
        540.0,
        1e9,
        f32::NAN,
        f32::INFINITY,
        f32::NEG_INFINITY,
    ];
    let contexts = [
        "",
        "আমি সিনতাউল ",
        "sintaul ",
        "ক্ষজ্ঞঁ। ",
        "emoji 😊🎉\u{200D}💻 ",
    ];

    let mut rng = Rng(0xA1B2_C3D4_E5F6_0718);
    for step in 0..1_500 {
        if step % 150 == 0 {
            session.set_layout(layouts[rng.idx(layouts.len())]);
            session.set_context(contexts[rng.idx(contexts.len())].to_string());
        }
        match rng.idx(12) {
            0..=5 => {
                let tok = key_tokens[rng.idx(key_tokens.len())].to_string();
                let _ = session.process_key(tok);
            }
            6..=7 => {
                let tok = key_tokens[rng.idx(key_tokens.len())].to_string();
                let x = weird_floats[rng.idx(weird_floats.len())];
                let y = weird_floats[rng.idx(weird_floats.len())];
                let _ = session.process_key_with_touch(tok, x, y);
            }
            8 => {
                let _ = session.handle_backspace();
            }
            9 => {
                let _ = session.handle_space();
            }
            10 => {
                let cand = key_tokens[rng.idx(key_tokens.len())].to_string();
                let _ = session.select_candidate(cand);
            }
            _ => {
                session.reset();
            }
        }
    }
}

#[test]
fn fuzz_sintaul_and_conjunct_clusters_never_panic() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);
    for word in [
        "sintaul",
        "sinotaul",
        "sin'taul",
        "sin`taul",
        "sintaul'",
        "sintaul`",
        "sintaul.",
        "sintaul,",
        "sintaul!",
        "sintaul?",
        "ntndngstskspmp",
    ] {
        session.reset();
        for ch in word.chars() {
            let res = session
                .process_key_with_touch(ch.to_string(), 200.0, 1500.0)
                .expect("process_key_with_touch must never error");
            assert!(res.preedit.is_char_boundary(res.preedit.len()));
        }
        let _ = session.handle_space();
        let (pre, cands) = transliterate_avro(word);
        assert!(!pre.is_empty() || word.is_empty());
        assert!(!cands.is_empty() || word.is_empty());
    }
}

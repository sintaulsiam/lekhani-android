//! Thin Android adapter delegating phonetic stage resolution to `lekhani_core`.

use crate::avro::{
    get_avro_parser, has_explicit_avro_intent, has_override_word, transliterate_avro,
    transliterate_avro_no_morphology,
};

/// Detects social media mentions (@user) and hashtags (#tag) to preserve verbatim ASCII handles
/// while still providing the phonetic transliteration as a secondary candidate.
pub fn resolve_social_mention_or_hashtag(input: &str) -> Option<(String, Vec<String>)> {
    lekhani_core::phonetic::text_utils::resolve_social_mention_or_hashtag(input, transliterate_avro)
}

/// Resolves bilingual hyphenated enclitics attached to Latin words (e.g. "Facebook-e" -> "Facebook-এ").
pub fn resolve_bilingual_hyphen_clitic(input: &str) -> Option<(String, Vec<String>)> {
    let parser = get_avro_parser();
    lekhani_core::phonetic::resolve_bilingual_hyphen_clitic(
        input,
        crate::english::is_recognized_english_word,
        |s| parser.convert(s),
        transliterate_avro,
    )
}

/// Resolves unhyphenated bilingual enclitics attached to Latin words (e.g. "WhatsAppe" -> "WhatsApp-এ").
pub fn resolve_unhyphenated_bilingual_clitic(input: &str) -> Option<(String, Vec<String>)> {
    let db = crate::session::get_core_database();
    let parser = get_avro_parser();
    lekhani_core::phonetic::resolve_unhyphenated_bilingual_clitic(
        input,
        &db,
        has_override_word,
        crate::english::is_recognized_english_word,
        |s| parser.convert(s),
        transliterate_avro,
    )
}

/// Generalized morphological affixes & compounding engine.
pub fn resolve_generative_morphology(input: &str) -> Option<(String, Vec<String>)> {
    let db = crate::session::get_core_database();
    let parser = get_avro_parser();
    lekhani_core::phonetic::morphology::resolve_generative_morphology(
        input,
        &db,
        has_explicit_avro_intent(input),
        |s| parser.convert(s),
        transliterate_avro_no_morphology,
        transliterate_avro,
    )
}

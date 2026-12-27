use crate::error::LekhaniError;
use crate::session::get_core_database;

pub(crate) fn get_user_words() -> Result<Vec<String>, LekhaniError> {
    let db = get_core_database();
    let learner = db
        .learner
        .read()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    Ok(learner.get_user_words())
}

pub(crate) fn add_user_word(word: &str) -> Result<bool, LekhaniError> {
    let clean = word.trim();
    if clean.chars().count() < 2 {
        return Ok(false);
    }
    let db = get_core_database();
    let mut learner = db
        .learner
        .write()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    learner.add_user_word(clean);
    Ok(true)
}

pub(crate) fn delete_user_word(word: &str) -> Result<bool, LekhaniError> {
    let clean = word.trim();
    let db = get_core_database();
    let mut learner = db
        .learner
        .write()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    Ok(learner.delete_user_word(clean))
}

pub(crate) fn export_dictionary_json() -> Result<String, LekhaniError> {
    let db = get_core_database();
    let learner = db
        .learner
        .read()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    learner
        .to_json()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))
}

pub(crate) fn import_dictionary_json(json_content: &str) -> Result<u32, LekhaniError> {
    let db = get_core_database();
    let other = lekhani_core::phonetic::AutonomousLearner::from_json(json_content)
        .map_err(|e| LekhaniError::SessionError(format!("Invalid dictionary JSON: {}", e)))?;
    let count = other.learned_words.len() as u32;
    let mut learner = db
        .learner
        .write()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    learner.merge(&other);
    Ok(count)
}

pub(crate) fn import_raw_words(words: &[String]) -> Result<u32, LekhaniError> {
    let db = get_core_database();
    let mut learner = db
        .learner
        .write()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    Ok(learner.import_word_list(words))
}

pub(crate) fn clear_user_dictionary() -> Result<bool, LekhaniError> {
    let db = get_core_database();
    let mut learner = db
        .learner
        .write()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    learner.clear_user_data();
    Ok(true)
}

pub(crate) fn save_user_learned(path: &str) -> Result<bool, LekhaniError> {
    let db = get_core_database();
    let res = db
        .save_user_learned(path)
        .map(|_| true)
        .map_err(|e| LekhaniError::SessionError(e.to_string()));
    if res.is_ok() {
        crate::avro_helpers::save_bigram_memory_beside(path);
    }
    res
}

pub(crate) fn load_user_learned(path: &str) -> Result<bool, LekhaniError> {
    let path_ref = std::path::Path::new(path);
    if !path_ref.exists() {
        return Ok(false);
    }
    // Perform disk I/O and weight loading off-lock so typing reads are never blocked.
    let mut loaded = lekhani_core::phonetic::AutonomousLearner::load_from_path(path_ref);
    let warm_candidates = [
        std::path::Path::new(
            "/data/data/com.lekhani.android/files/dictionaries/rank_weights_v2.json",
        ),
        std::path::Path::new(
            "/data/data/com.lekhani.android.debug/files/dictionaries/rank_weights_v2.json",
        ),
        std::path::Path::new(
            "/data/user/0/com.lekhani.android/files/dictionaries/rank_weights_v2.json",
        ),
        std::path::Path::new("./data/dictionaries/rank_weights_v2.json"),
        std::path::Path::new("../data/dictionaries/rank_weights_v2.json"),
        std::path::Path::new("../../data/dictionaries/rank_weights_v2.json"),
    ];
    for p in warm_candidates {
        if p.exists() {
            loaded.load_pretrained_rank_weights(p);
            break;
        }
    }
    let db = get_core_database();
    if let Ok(mut learner) = db.learner.write() {
        *learner = loaded;
    }
    crate::avro_helpers::load_bigram_memory_beside(path);
    Ok(true)
}

pub(crate) fn is_user_learned_dirty() -> bool {
    if crate::avro_helpers::is_bigram_memory_dirty() {
        return true;
    }
    let db = get_core_database();
    db.learner.read().map(|l| l.dirty).unwrap_or(false)
}

pub(crate) fn get_learned_words_count() -> Result<u32, LekhaniError> {
    let db = get_core_database();
    let learner = db
        .learner
        .read()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    Ok(learner.get_learned_words_count() as u32)
}

pub(crate) fn clear_learned_history() -> Result<bool, LekhaniError> {
    let db = get_core_database();
    let mut learner = db
        .learner
        .write()
        .map_err(|e| LekhaniError::SessionError(e.to_string()))?;
    learner.clear_learned_history();
    Ok(true)
}

pub(crate) fn add_autocorrect_rule(trigger: &str, replacement: &str) -> Result<bool, LekhaniError> {
    let clean_trig = trigger.trim();
    let clean_repl = replacement.trim();
    if clean_trig.is_empty() || clean_repl.is_empty() {
        return Ok(false);
    }
    let db = get_core_database();
    db.insert_user_autocorrect(clean_trig.to_string(), clean_repl.to_string());
    Ok(true)
}

pub(crate) fn delete_autocorrect_rule(trigger: &str) -> Result<bool, LekhaniError> {
    let clean_trig = trigger.trim();
    let db = get_core_database();
    Ok(db.remove_user_autocorrect(clean_trig).is_some())
}

pub(crate) fn clear_autocorrect_rules() -> Result<bool, LekhaniError> {
    let db = get_core_database();
    db.clear_user_autocorrect();
    Ok(true)
}

pub(crate) fn get_autocorrect_rules(
) -> Result<std::collections::HashMap<String, String>, LekhaniError> {
    let db = get_core_database();
    let map = db.get_user_autocorrect_map();
    Ok(map.into_iter().collect())
}

pub(crate) fn save_user_autocorrect(path: &str) -> Result<bool, LekhaniError> {
    let db = get_core_database();
    db.save_user_autocorrect(path)
        .map(|_| true)
        .map_err(|e| LekhaniError::SessionError(e.to_string()))
}

pub(crate) fn load_user_autocorrect(path: &str) -> Result<bool, LekhaniError> {
    let path_ref = std::path::Path::new(path);
    if !path_ref.exists() {
        return Ok(false);
    }
    let db = get_core_database();
    db.load_user_autocorrect(path_ref);
    Ok(true)
}

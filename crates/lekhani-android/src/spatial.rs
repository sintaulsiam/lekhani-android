//! Spatial Bivariate Gaussian Touch Model (Android UniFFI Bridge)
//!
//! Core 2D Gaussian math, calibration, and ranking live upstream in
//! `lekhani_core::spatial`. This module provides thin UniFFI record conversions
//! (`KeyGeometryConfig`, `SpatialKeyCandidate`) and layout-specific spatial
//! neighbor decoding.

pub use lekhani_core::spatial::SpatialKey;
use lekhani_core::spatial::{
    KeyGeometry as CoreKeyGeometry, SpatialTouchModel as CoreSpatialTouchModel,
};

/// Input geometry configuration exported via UniFFI
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct KeyGeometryConfig {
    pub label: String,
    pub center_x: f32,
    pub center_y: f32,
    pub width: f32,
    pub height: f32,
}

impl From<KeyGeometryConfig> for CoreKeyGeometry {
    fn from(cfg: KeyGeometryConfig) -> Self {
        Self {
            label: cfg.label,
            center_x: cfg.center_x,
            center_y: cfg.center_y,
            width: cfg.width,
            height: cfg.height,
        }
    }
}

/// Candidate key alternative ranked by spatial probability
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SpatialKeyCandidate {
    pub key: String,
    pub log_prob: f32,
    pub distance_squared: f32,
}

/// Thin UniFFI-facing wrapper around `lekhani_core::spatial::SpatialTouchModel`.
#[derive(Debug, Clone, Default)]
pub struct SpatialTouchModel {
    inner: CoreSpatialTouchModel,
}

impl SpatialTouchModel {
    pub fn new() -> Self {
        Self {
            inner: CoreSpatialTouchModel::new(),
        }
    }

    pub fn update_geometry(&mut self, configs: Vec<KeyGeometryConfig>) {
        self.inner
            .update_geometry(configs.into_iter().map(Into::into).collect());
    }

    pub fn set_profile(&mut self, profile: impl Into<String>) {
        self.inner.set_profile(profile);
    }

    pub fn export_calibration_json(&self) -> String {
        self.inner.export_calibration_json()
    }

    pub fn import_calibration_json(&mut self, json_str: &str) -> bool {
        self.inner.import_calibration_json(json_str)
    }

    #[inline]
    pub fn log_prob_for_key(&self, label: &str, x: f32, y: f32) -> f32 {
        self.inner.log_prob_for_key(label, x, y)
    }

    pub fn record_touch_sample(&mut self, label: &str, touch_x: f32, touch_y: f32) {
        self.inner.record_touch_sample(label, touch_x, touch_y);
    }

    pub fn rank_keys_at(&self, x: f32, y: f32, top_k: usize) -> Vec<SpatialKeyCandidate> {
        self.inner
            .rank_keys_at(x, y, top_k)
            .into_iter()
            .map(|c| SpatialKeyCandidate {
                key: c.key,
                log_prob: c.log_prob,
                distance_squared: c.distance_squared,
            })
            .collect()
    }

    pub fn is_empty(&self) -> bool {
        self.inner.is_empty()
    }

    pub fn key_count(&self) -> usize {
        self.inner.key_count()
    }
}

/// Evaluates spatial neighbor key swaps across the active composing word's touch history
/// and appends valid alternative candidates (capped at 2 Avro evaluations per keystroke).
pub(crate) fn evaluate_spatial_neighbors(
    layout: crate::layout::LekhaniLayoutType,
    spatial_model: &SpatialTouchModel,
    pending_touch_samples: &[(String, f32, f32)],
    raw_buf: &str,
    result: &mut crate::session::TypingResult,
) {
    if spatial_model.is_empty()
        || pending_touch_samples.len() > 14
        || raw_buf.contains('-')
        || raw_buf.contains('`')
        || raw_buf.contains('\'')
        || raw_buf.contains('+')
        || raw_buf.contains('^')
        || raw_buf.contains('\\')
    {
        return;
    }
    let db = crate::session::get_core_database();
    let current_is_valid = match layout {
        crate::layout::LekhaniLayoutType::English => crate::english::get_english_trie()
            .map(|t| t.contains_exact(&raw_buf.to_lowercase()))
            .unwrap_or(false),
        crate::layout::LekhaniLayoutType::Avro | crate::layout::LekhaniLayoutType::LpsPhonetic => {
            db.is_exact_dictionary_word(&result.preedit)
                || db.trie.contains_exact(&result.preedit)
                || crate::avro::has_override_word(raw_buf)
        }
        _ => db.trie.contains_exact(&result.preedit),
    };

    if current_is_valid {
        return;
    }

    let tap_count = pending_touch_samples.len();
    let raw_chars: Vec<char> = raw_buf.chars().collect();
    if tap_count != raw_chars.len() {
        return;
    }

    // Rank tap positions by lowest center probability first so off-center fat-finger
    // slips anywhere in the word are inspected before clean center taps.
    let mut ranked_positions: Vec<(usize, f32)> = pending_touch_samples
        .iter()
        .enumerate()
        .map(|(idx, (tap_key, tx, ty))| (idx, spatial_model.log_prob_for_key(tap_key, *tx, *ty)))
        .collect();
    ranked_positions.sort_by(|a, b| a.1.partial_cmp(&b.1).unwrap_or(std::cmp::Ordering::Equal));

    let mut evals: usize = 0;
    let mut best_lps_dict: Option<(String, u32)> = None;
    for (pos, key_prob) in ranked_positions {
        if matches!(
            layout,
            crate::layout::LekhaniLayoutType::Avro | crate::layout::LekhaniLayoutType::LpsPhonetic
        ) && evals >= 4
        {
            break;
        }
        let (ref tap_key, tx, ty) = pending_touch_samples[pos];
        let spatial_candidates = spatial_model.rank_keys_at(tx, ty, 2);
        if spatial_candidates.len() < 2 {
            continue;
        }
        let neighbor = if spatial_candidates[0].key == *tap_key {
            &spatial_candidates[1]
        } else {
            &spatial_candidates[0]
        };
        if neighbor.key.chars().count() != 1 {
            continue;
        }
        if (key_prob - neighbor.log_prob) > 2.8 {
            continue;
        }

        let mut alt_chars = raw_chars.clone();
        if let Some(nc) = neighbor.key.chars().next() {
            alt_chars[pos] = nc;
        }
        let alt_buf: String = alt_chars.into_iter().collect();

        match layout {
            crate::layout::LekhaniLayoutType::English => {
                for cand in crate::english::get_english_candidates(&alt_buf, 3) {
                    if !result.candidates.contains(&cand) && result.candidates.len() < 7 {
                        result.candidates.push(cand);
                    }
                }
            }
            crate::layout::LekhaniLayoutType::Avro => {
                evals += 1;
                let (_, alt_cands) = crate::avro::transliterate_avro(&alt_buf);
                for cand in alt_cands {
                    if !result.candidates.contains(&cand) && result.candidates.len() < 7 {
                        result.candidates.push(cand);
                    }
                }
            }
            crate::layout::LekhaniLayoutType::LpsPhonetic => {
                evals += 1;
                let engine = crate::layout::get_lps_engine();
                let (alt_cands, _) = engine.parse(&alt_buf);
                for cand in alt_cands {
                    let norm = crate::probaho::nfc_normalize(&cand.text);
                    let is_dict =
                        db.is_exact_dictionary_word(&norm) || db.trie.contains_exact(&norm);
                    if is_dict {
                        let freq = db.get_frequency(&norm);
                        if best_lps_dict.as_ref().is_none_or(|(_, bf)| freq > *bf) {
                            best_lps_dict = Some((norm.clone(), freq));
                        }
                    }
                    if !result.candidates.contains(&norm) && result.candidates.len() < 7 {
                        result.candidates.push(norm);
                    }
                }
            }
            crate::layout::LekhaniLayoutType::Probaho
            | crate::layout::LekhaniLayoutType::Probhat
            | crate::layout::LekhaniLayoutType::National
            | crate::layout::LekhaniLayoutType::Gboard => {
                for (word, _) in db.trie.find_prefix_entries(&alt_buf, 3) {
                    let w = word.to_string();
                    if !result.candidates.contains(&w) && result.candidates.len() < 7 {
                        result.candidates.push(w);
                    }
                }
            }
        }
    }

    if let Some((best_word, _)) = best_lps_dict {
        result.candidates.retain(|c| c != &best_word);
        result.candidates.insert(0, best_word.clone());
        result.preedit = best_word;
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_spatial_key_center_maximum() {
        let key = SpatialKey::new("k".to_string(), 100.0, 200.0, 40.0, 50.0);
        let center_prob = key.log_probability(100.0, 200.0 + 0.08 * 50.0);

        // Near-center hit
        let near_prob = key.log_probability(105.0, 204.0);
        assert!(
            center_prob > near_prob,
            "Center touch must have higher probability than off-center touch"
        );

        // Far-away hit
        let far_prob = key.log_probability(150.0, 300.0);
        assert!(
            near_prob > far_prob,
            "Near touch must have higher probability than far touch"
        );
    }

    #[test]
    fn test_fat_finger_disambiguation() {
        let mut model = SpatialTouchModel::new();
        model.update_geometry(vec![
            KeyGeometryConfig {
                label: "g".to_string(),
                center_x: 100.0,
                center_y: 200.0,
                width: 40.0,
                height: 50.0,
            },
            KeyGeometryConfig {
                label: "h".to_string(),
                center_x: 140.0,
                center_y: 200.0,
                width: 40.0,
                height: 50.0,
            },
            KeyGeometryConfig {
                label: "j".to_string(),
                center_x: 180.0,
                center_y: 200.0,
                width: 40.0,
                height: 50.0,
            },
        ]);

        assert_eq!(model.key_count(), 3);

        // Touch slightly to the left of 'h', near boundary with 'g' (x = 135)
        let ranked = model.rank_keys_at(135.0, 204.0, 3);
        assert_eq!(ranked.len(), 3);
        // 'h' center is at 140, distance is 5. 'g' center is at 100, distance is 35.
        assert_eq!(ranked[0].key, "h");
        assert_eq!(ranked[1].key, "g");
        assert_eq!(ranked[2].key, "j");

        // Touch closer to 'g' (x = 110)
        let ranked_g = model.rank_keys_at(110.0, 204.0, 3);
        assert_eq!(ranked_g[0].key, "g");
        assert_eq!(ranked_g[1].key, "h");
    }

    #[test]
    fn test_log_prob_for_unknown_key() {
        let model = SpatialTouchModel::new();
        let prob = model.log_prob_for_key("nonexistent", 50.0, 50.0);
        assert_eq!(prob, -20.0);
    }

    #[test]
    fn test_dynamic_touch_calibration() {
        let mut model = SpatialTouchModel::new();
        model.update_geometry(vec![KeyGeometryConfig {
            label: "k".to_string(),
            center_x: 100.0,
            center_y: 200.0,
            width: 40.0,
            height: 50.0,
        }]);

        let initial_prob_offset = model.log_prob_for_key("k", 106.0, 204.0);

        // Typist consistently hits key 'k' slightly to the right at x = 106
        for _ in 0..10 {
            model.record_touch_sample("k", 106.0, 204.0);
        }

        let calibrated_prob = model.log_prob_for_key("k", 106.0, 204.0);
        assert!(
            calibrated_prob > initial_prob_offset,
            "Calibrated touch center must increase probability for typist's consistent touch offset"
        );
    }

    #[test]
    fn test_calibration_persists_across_geometry_update() {
        let mut model = SpatialTouchModel::new();
        model.update_geometry(vec![KeyGeometryConfig {
            label: "m".to_string(),
            center_x: 200.0,
            center_y: 300.0,
            width: 50.0,
            height: 60.0,
        }]);

        // Calibrate 'm' with systematic touch offset at x = 208, y = 310
        for _ in 0..15 {
            model.record_touch_sample("m", 208.0, 310.0);
        }

        let prob_before = model.log_prob_for_key("m", 208.0, 310.0);

        // Simulate screen rotation or keyboard resizing with new dimensions
        model.update_geometry(vec![KeyGeometryConfig {
            label: "m".to_string(),
            center_x: 200.0,
            center_y: 300.0,
            width: 50.0,
            height: 60.0,
        }]);

        let prob_after = model.log_prob_for_key("m", 208.0, 310.0);
        assert!(
            (prob_before - prob_after).abs() < 1e-4,
            "Calibrated offsets must persist across geometry updates (before: {}, after: {})",
            prob_before,
            prob_after
        );
    }

    #[test]
    fn test_calibration_json_export_import() {
        let mut model = SpatialTouchModel::new();
        model.update_geometry(vec![KeyGeometryConfig {
            label: "space".to_string(),
            center_x: 300.0,
            center_y: 500.0,
            width: 200.0,
            height: 50.0,
        }]);

        for _ in 0..10 {
            model.record_touch_sample("space", 315.0, 508.0);
        }

        let json = model.export_calibration_json();
        assert!(
            json.contains("space"),
            "Exported JSON must contain calibrated key 'space'"
        );

        let mut fresh_model = SpatialTouchModel::new();
        fresh_model.update_geometry(vec![KeyGeometryConfig {
            label: "space".to_string(),
            center_x: 300.0,
            center_y: 500.0,
            width: 200.0,
            height: 50.0,
        }]);

        let success = fresh_model.import_calibration_json(&json);
        assert!(success, "JSON import should succeed");

        let p1 = model.log_prob_for_key("space", 315.0, 508.0);
        let p2 = fresh_model.log_prob_for_key("space", 315.0, 508.0);
        assert!((p1 - p2).abs() < 1e-6);
    }

    #[test]
    fn test_lps_spatial_recovery_prefers_highest_freq_dict_word() {
        let mut model = SpatialTouchModel::new();
        model.update_geometry(vec![
            KeyGeometryConfig {
                label: "t".into(),
                center_x: 100.0,
                center_y: 100.0,
                width: 80.0,
                height: 80.0,
            },
            KeyGeometryConfig {
                label: "u".into(),
                center_x: 200.0,
                center_y: 100.0,
                width: 80.0,
                height: 80.0,
            },
            KeyGeometryConfig {
                label: "m".into(),
                center_x: 300.0,
                center_y: 100.0,
                width: 80.0,
                height: 80.0,
            },
            KeyGeometryConfig {
                label: "o".into(),
                center_x: 400.0,
                center_y: 100.0,
                width: 80.0,
                height: 80.0,
            },
            KeyGeometryConfig {
                label: "i".into(),
                center_x: 440.0,
                center_y: 100.0,
                width: 80.0,
                height: 80.0,
            },
        ]);
        let samples = vec![
            ("t".to_string(), 100.0_f32, 100.0_f32),
            ("u".to_string(), 200.0_f32, 100.0_f32),
            ("m".to_string(), 300.0_f32, 100.0_f32),
            ("o".to_string(), 435.0_f32, 100.0_f32), // closer to 'i' -> "tumi" ("তুমি")
        ];
        let mut result = crate::session::TypingResult {
            preedit: "তুমো".into(),
            commit_text: None,
            candidates: vec!["তুমো".into()],
            cursor_position: 2,
        };
        evaluate_spatial_neighbors(
            crate::layout::LekhaniLayoutType::LpsPhonetic,
            &model,
            &samples,
            "tumo",
            &mut result,
        );
        assert!(
            result.candidates.iter().any(|c| c == "তুমি"),
            "LPS spatial recovery should recover 'তুমি' from 'tumo', got: {:?}",
            result.candidates
        );
    }
}

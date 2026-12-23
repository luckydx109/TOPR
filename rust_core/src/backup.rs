use serde::{Deserialize, Serialize};
use serde_json::Value;

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BackupValidationReport {
    pub valid: bool,
    pub schema_version: i32,
    pub countdown_count: usize,
    pub subject_count: usize,
    pub review_count: usize,
    pub focus_session_count: usize,
    pub error: Option<String>,
}

/// Validates a Horizon JSON backup payload and returns a structured integrity report.
pub fn validate_backup_json(raw: &str) -> BackupValidationReport {
    let parsed: Result<Value, _> = serde_json::from_str(raw);
    let root = match parsed {
        Ok(Value::Object(map)) => map,
        Ok(_) => {
            return BackupValidationReport {
                valid: false,
                schema_version: 0,
                countdown_count: 0,
                subject_count: 0,
                review_count: 0,
                focus_session_count: 0,
                error: Some("Backup root must be a JSON object.".into()),
            }
        }
        Err(err) => {
            return BackupValidationReport {
                valid: false,
                schema_version: 0,
                countdown_count: 0,
                subject_count: 0,
                review_count: 0,
                focus_session_count: 0,
                error: Some(format!("Invalid JSON: {}", err)),
            }
        }
    };

    let schema_version = root
        .get("schemaVersion")
        .and_then(|v| v.as_i64())
        .unwrap_or(1) as i32;

    if schema_version < 1 || schema_version > 10 {
        return BackupValidationReport {
            valid: false,
            schema_version,
            countdown_count: 0,
            subject_count: 0,
            review_count: 0,
            focus_session_count: 0,
            error: Some(format!("Unsupported schema version: {}", schema_version)),
        };
    }

    let array_len = |key: &str| -> usize {
        root.get(key)
            .and_then(|v| v.as_array())
            .map(|a| a.len())
            .unwrap_or(0)
    };

    let has_known_section = root.contains_key("countdowns")
        || root.contains_key("subjects")
        || root.contains_key("reviews")
        || root.contains_key("focusSessions");

    if !has_known_section {
        return BackupValidationReport {
            valid: false,
            schema_version,
            countdown_count: 0,
            subject_count: 0,
            review_count: 0,
            focus_session_count: 0,
            error: Some("Missing Horizon backup sections.".into()),
        };
    }

    BackupValidationReport {
        valid: true,
        schema_version,
        countdown_count: array_len("countdowns"),
        subject_count: array_len("subjects"),
        review_count: array_len("reviews"),
        focus_session_count: array_len("focusSessions"),
        error: None,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn validates_backup_payload() {
        let ok = validate_backup_json(
            r#"{"schemaVersion":1,"countdowns":[{"id":"1"}],"subjects":[],"reviews":[],"focusSessions":[]}"#,
        );
        assert!(ok.valid);
        assert_eq!(ok.countdown_count, 1);

        let bad = validate_backup_json(r#"{"foo":"bar"}"#);
        assert!(!bad.valid);
    }
}

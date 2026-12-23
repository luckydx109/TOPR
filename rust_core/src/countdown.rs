use serde::{Deserialize, Serialize};

pub const MS_PER_SECOND: i64 = 1_000;
pub const MS_PER_MINUTE: i64 = 60 * MS_PER_SECOND;
pub const MS_PER_HOUR: i64 = 60 * MS_PER_MINUTE;
pub const MS_PER_DAY: i64 = 24 * MS_PER_HOUR;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct CountdownBreakdown {
    pub days: i64,
    pub hours: i64,
    pub minutes: i64,
    pub seconds: i64,
    /// Remaining milliseconds within the current 24-hour bucket (0..86_400_000).
    /// Used by the Android AppWidget Chronometer for battery-free live ticking.
    pub rem_in_day_ms: i64,
    /// Elapsed progress in basis points (0..=10_000), i.e. 10_000 = 100.00%.
    pub progress_bps: i64,
    /// 1 if target <= now, else 0.
    pub is_expired: i64,
    /// Exact epoch millisecond when the day bucket next rolls over (or 0 if expired).
    pub next_rollover_ms: i64,
    /// Total remaining seconds (clamped >= 0).
    pub total_remaining_seconds: i64,
}

pub fn compute_countdown(start_ms: i64, target_ms: i64, now_ms: i64) -> CountdownBreakdown {
    if target_ms <= now_ms {
        return CountdownBreakdown {
            days: 0,
            hours: 0,
            minutes: 0,
            seconds: 0,
            rem_in_day_ms: 0,
            progress_bps: 10_000,
            is_expired: 1,
            next_rollover_ms: 0,
            total_remaining_seconds: 0,
        };
    }

    let remaining_ms = target_ms.saturating_sub(now_ms);
    let total_remaining_seconds = remaining_ms / MS_PER_SECOND;
    let days = remaining_ms / MS_PER_DAY;
    let rem_in_day_ms = remaining_ms % MS_PER_DAY;

    let hours = rem_in_day_ms / MS_PER_HOUR;
    let rem_after_hours = rem_in_day_ms % MS_PER_HOUR;
    let minutes = rem_after_hours / MS_PER_MINUTE;
    let seconds = (rem_after_hours % MS_PER_MINUTE) / MS_PER_SECOND;

    let progress_bps = if target_ms <= start_ms {
        0
    } else if now_ms <= start_ms {
        0
    } else {
        let total_span = (target_ms - start_ms) as i128;
        let elapsed = (now_ms - start_ms) as i128;
        ((elapsed * 10_000) / total_span).clamp(0, 10_000) as i64
    };

    // When rem_in_day_ms reaches 0, the day count decrements by 1.
    // Adding 1_000ms guarantees the widget alarm fires cleanly inside the new day bucket.
    let next_rollover_ms = now_ms.saturating_add(rem_in_day_ms).saturating_add(MS_PER_SECOND);

    CountdownBreakdown {
        days,
        hours,
        minutes,
        seconds,
        rem_in_day_ms,
        progress_bps,
        is_expired: 0,
        next_rollover_ms,
        total_remaining_seconds,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn computes_exact_breakdown() {
        let start = 0;
        let target = 10 * MS_PER_DAY;
        let now = 2 * MS_PER_DAY + 3 * MS_PER_HOUR + 4 * MS_PER_MINUTE + 5 * MS_PER_SECOND;
        let b = compute_countdown(start, target, now);
        assert_eq!(b.days, 7);
        assert_eq!(b.hours, 20);
        assert_eq!(b.minutes, 55);
        assert_eq!(b.seconds, 55);
        assert_eq!(b.is_expired, 0);
        assert!(b.progress_bps > 2000 && b.progress_bps < 2200);
        assert_eq!(b.rem_in_day_ms, 20 * MS_PER_HOUR + 55 * MS_PER_MINUTE + 55 * MS_PER_SECOND);
    }

    #[test]
    fn handles_expired_and_before_start() {
        let expired = compute_countdown(0, 5_000, 6_000);
        assert_eq!(expired.is_expired, 1);
        assert_eq!(expired.progress_bps, 10_000);
        assert_eq!(expired.days, 0);

        let future_start = compute_countdown(10_000, 20_000, 5_000);
        assert_eq!(future_start.progress_bps, 0);
        assert_eq!(future_start.total_remaining_seconds, 15);
    }
}

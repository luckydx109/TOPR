/// Focus Timer modes:
/// 0 = Standard Pomodoro
/// 1 = Infinite Pomodoro (continuous cycles until stopped)
/// 2 = Custom Pomodoro
/// 3 = Stopwatch
pub const MODE_STANDARD: i32 = 0;
pub const MODE_INFINITE: i32 = 1;
pub const MODE_CUSTOM: i32 = 2;
pub const MODE_STOPWATCH: i32 = 3;

/// Focus phases:
/// 0 = Focus
/// 1 = Short Break
/// 2 = Long Break
/// 3 = Stopwatch
pub const PHASE_FOCUS: i32 = 0;
pub const PHASE_SHORT_BREAK: i32 = 1;
pub const PHASE_LONG_BREAK: i32 = 2;
pub const PHASE_STOPWATCH: i32 = 3;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct NextPhaseResult {
    pub next_phase: i32,
    pub next_cycle: i32,
    pub duration_ms: i64,
    pub completed_focus_session: i64,
}

pub fn phase_duration_ms(
    mode: i32,
    phase: i32,
    focus_min: i32,
    short_break_min: i32,
    long_break_min: i32,
) -> i64 {
    if mode == MODE_STOPWATCH {
        return 0;
    }
    let f = focus_min.clamp(1, 240) as i64;
    let s = short_break_min.clamp(1, 120) as i64;
    let l = long_break_min.clamp(1, 120) as i64;

    match phase {
        PHASE_SHORT_BREAK => s * 60_000,
        PHASE_LONG_BREAK => l * 60_000,
        _ => f * 60_000,
    }
}

/// Computes the deterministic next phase after completing or skipping the current phase.
pub fn advance_phase(
    mode: i32,
    current_phase: i32,
    current_cycle: i32,
    focus_min: i32,
    short_break_min: i32,
    long_break_min: i32,
    cycles_before_long: i32,
) -> NextPhaseResult {
    if mode == MODE_STOPWATCH {
        return NextPhaseResult {
            next_phase: PHASE_STOPWATCH,
            next_cycle: 1,
            duration_ms: 0,
            completed_focus_session: 0,
        };
    }

    let safe_cycles = cycles_before_long.clamp(1, 12);
    let safe_current_cycle = current_cycle.max(1);

    if current_phase == PHASE_FOCUS {
        let should_long_break =
            mode != MODE_INFINITE && (safe_current_cycle % safe_cycles == 0);
        let is_infinite_long =
            mode == MODE_INFINITE && (safe_current_cycle % safe_cycles == 0);
        let next_phase = if should_long_break || is_infinite_long {
            PHASE_LONG_BREAK
        } else {
            PHASE_SHORT_BREAK
        };
        let duration_ms =
            phase_duration_ms(mode, next_phase, focus_min, short_break_min, long_break_min);
        NextPhaseResult {
            next_phase,
            next_cycle: safe_current_cycle,
            duration_ms,
            completed_focus_session: 1,
        }
    } else {
        // Returning from a break starts the next focus cycle.
        let next_cycle = safe_current_cycle.saturating_add(1);
        let duration_ms =
            phase_duration_ms(mode, PHASE_FOCUS, focus_min, short_break_min, long_break_min);
        NextPhaseResult {
            next_phase: PHASE_FOCUS,
            next_cycle,
            duration_ms,
            completed_focus_session: 0,
        }
    }
}

/// Computes live display milliseconds and progress basis points (0..=10_000)
/// for both countdown timers and count-up stopwatch without drift.
pub fn compute_timer_readout(
    mode: i32,
    is_running: bool,
    target_duration_ms: i64,
    accumulated_ms: i64,
    started_at_ms: i64,
    now_ms: i64,
) -> (i64, i64, i64) {
    let elapsed = if is_running && started_at_ms > 0 && now_ms > started_at_ms {
        accumulated_ms.saturating_add(now_ms - started_at_ms)
    } else {
        accumulated_ms.max(0)
    };

    if mode == MODE_STOPWATCH {
        // Stopwatch loops its subtle glass ring every 60 seconds while showing exact total elapsed.
        let ring_bps = ((elapsed % 60_000) * 10_000) / 60_000;
        return (elapsed, ring_bps, 0);
    }

    let dur = target_duration_ms.max(1_000);
    if elapsed >= dur {
        return (0, 10_000, 1);
    }
    let remaining = dur - elapsed;
    let progress_bps = ((elapsed as i128 * 10_000) / dur as i128).clamp(0, 10_000) as i64;
    (remaining, progress_bps, 0)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cycles_correctly() {
        let r1 = advance_phase(MODE_STANDARD, PHASE_FOCUS, 1, 25, 5, 15, 4);
        assert_eq!(r1.next_phase, PHASE_SHORT_BREAK);
        assert_eq!(r1.duration_ms, 5 * 60_000);
        assert_eq!(r1.completed_focus_session, 1);

        let r4 = advance_phase(MODE_STANDARD, PHASE_FOCUS, 4, 25, 5, 15, 4);
        assert_eq!(r4.next_phase, PHASE_LONG_BREAK);
        assert_eq!(r4.duration_ms, 15 * 60_000);

        let r_back = advance_phase(MODE_INFINITE, PHASE_LONG_BREAK, 4, 25, 5, 15, 4);
        assert_eq!(r_back.next_phase, PHASE_FOCUS);
        assert_eq!(r_back.next_cycle, 5);
        assert_eq!(r_back.completed_focus_session, 0);
    }

    #[test]
    fn readout_detects_completion() {
        let (rem, bps, done) = compute_timer_readout(MODE_STANDARD, true, 60_000, 10_000, 1_000, 51_000);
        assert_eq!(rem, 0);
        assert_eq!(bps, 10_000);
        assert_eq!(done, 1);

        let (elapsed, _, sw_done) = compute_timer_readout(MODE_STOPWATCH, true, 0, 5_000, 1_000, 11_000);
        assert_eq!(elapsed, 15_000);
        assert_eq!(sw_done, 0);
    }
}

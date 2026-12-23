pub mod backup;
pub mod calendar;
pub mod countdown;
pub mod syllabus;
pub mod timer;

use jni::objects::{JClass, JObjectArray, JString};
use jni::sys::{jboolean, jint, jlong, jlongArray, jstring, JNI_TRUE};
use jni::JNIEnv;

fn make_jstring(env: &mut JNIEnv, value: &str) -> jstring {
    env.new_string(value)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn read_jstring(env: &mut JNIEnv, value: JString) -> String {
    env.get_string(&value)
        .map(|s| s.into())
        .unwrap_or_default()
}

#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_nativeVersion(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    make_jstring(&mut env, "horizon-core-rust 1.0.0")
}

/// Returns [days, hours, minutes, seconds, remInDayMs, progressBps, isExpired, nextRolloverMs, totalRemainingSeconds].
#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_computeCountdownNative(
    env: JNIEnv,
    _class: JClass,
    start_ms: jlong,
    target_ms: jlong,
    now_ms: jlong,
) -> jlongArray {
    let b = countdown::compute_countdown(start_ms, target_ms, now_ms);
    let values: [jlong; 9] = [
        b.days,
        b.hours,
        b.minutes,
        b.seconds,
        b.rem_in_day_ms,
        b.progress_bps,
        b.is_expired,
        b.next_rollover_ms,
        b.total_remaining_seconds,
    ];
    match env.new_long_array(9) {
        Ok(arr) => {
            let _ = env.set_long_array_region(&arr, 0, &values);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

/// Returns [nextPhase, nextCycle, durationMs, completedFocusSessionFlag].
#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_advanceTimerPhaseNative(
    env: JNIEnv,
    _class: JClass,
    mode: jint,
    current_phase: jint,
    current_cycle: jint,
    focus_min: jint,
    short_break_min: jint,
    long_break_min: jint,
    cycles_before_long: jint,
) -> jlongArray {
    let r = timer::advance_phase(
        mode,
        current_phase,
        current_cycle,
        focus_min,
        short_break_min,
        long_break_min,
        cycles_before_long,
    );
    let values: [jlong; 4] = [
        r.next_phase as jlong,
        r.next_cycle as jlong,
        r.duration_ms,
        r.completed_focus_session,
    ];
    match env.new_long_array(4) {
        Ok(arr) => {
            let _ = env.set_long_array_region(&arr, 0, &values);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

/// Returns [displayMs, progressBps, isCompletedFlag].
#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_computeTimerReadoutNative(
    env: JNIEnv,
    _class: JClass,
    mode: jint,
    is_running: jboolean,
    target_duration_ms: jlong,
    accumulated_ms: jlong,
    started_at_ms: jlong,
    now_ms: jlong,
) -> jlongArray {
    let (display_ms, bps, done) = timer::compute_timer_readout(
        mode,
        is_running == JNI_TRUE,
        target_duration_ms,
        accumulated_ms,
        started_at_ms,
        now_ms,
    );
    let values: [jlong; 3] = [display_ms, bps, done];
    match env.new_long_array(3) {
        Ok(arr) => {
            let _ = env.set_long_array_region(&arr, 0, &values);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_computeSyllabusProgressNative(
    mut env: JNIEnv,
    _class: JClass,
    tree_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, tree_json);
    let nodes: Vec<syllabus::SubjectNode> = serde_json::from_str(&raw).unwrap_or_default();
    let summary = syllabus::compute_progress(&nodes);
    let out = serde_json::to_string(&summary).unwrap_or_else(|_| {
        r#"{"subjects_done":0,"subjects_total":0,"chapters_done":0,"chapters_total":0,"topics_done":0,"topics_total":0,"percent":0}"#.into()
    });
    make_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_buildMonthGridNative(
    mut env: JNIEnv,
    _class: JClass,
    year: jint,
    month: jint,
    activities_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, activities_json);
    let activities: Vec<calendar::DayActivityInput> = serde_json::from_str(&raw).unwrap_or_default();
    let grid = calendar::build_month_grid(year, month, &activities);
    let out = serde_json::to_string(&grid).unwrap_or_else(|_| "{}".into());
    make_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_buildYearHeatmapNative(
    mut env: JNIEnv,
    _class: JClass,
    year: jint,
    activities_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, activities_json);
    let activities: Vec<calendar::DayActivityInput> = serde_json::from_str(&raw).unwrap_or_default();
    let heatmap = calendar::build_year_heatmap(year, &activities);
    let out = serde_json::to_string(&heatmap).unwrap_or_else(|_| "[]".into());
    make_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_computeStreakNative(
    mut env: JNIEnv,
    _class: JClass,
    today_key: JString,
    active_keys: JObjectArray,
) -> jstring {
    let today = read_jstring(&mut env, today_key);
    let len = env.get_array_length(&active_keys).unwrap_or(0);
    let mut keys = Vec::with_capacity(len.max(0) as usize);
    for i in 0..len {
        if let Ok(obj) = env.get_object_array_element(&active_keys, i) {
            let js = JString::from(obj);
            keys.push(read_jstring(&mut env, js));
        }
    }
    let streak = calendar::compute_streak(&today, &keys);
    let out = serde_json::to_string(&streak)
        .unwrap_or_else(|_| r#"{"current_streak":0,"longest_streak":0}"#.into());
    make_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_horizon_study_core_HorizonCore_validateBackupJsonNative(
    mut env: JNIEnv,
    _class: JClass,
    payload_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, payload_json);
    let report = backup::validate_backup_json(&raw);
    let out = serde_json::to_string(&report).unwrap_or_else(|_| r#"{"valid":false}"#.into());
    make_jstring(&mut env, &out)
}

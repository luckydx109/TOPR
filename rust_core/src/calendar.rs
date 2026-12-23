use serde::{Deserialize, Serialize};
use std::collections::{HashMap, HashSet};

#[derive(Debug, Clone, Deserialize)]
pub struct DayActivityInput {
    /// ISO date string: YYYY-MM-DD
    pub date_key: String,
    pub has_review: bool,
    pub focus_minutes: i32,
}

#[derive(Debug, Clone, Serialize)]
pub struct CalendarCell {
    pub date_key: String,
    pub day_of_month: i32,
    pub in_current_month: bool,
    pub has_review: bool,
    pub focus_minutes: i32,
    /// Heat level 0..=4 for subtle Apple-style frosted indicators.
    pub heat_level: i32,
}

#[derive(Debug, Clone, Serialize)]
pub struct MonthGridResponse {
    pub year: i32,
    pub month: i32,
    pub cells: Vec<CalendarCell>,
    pub review_count: usize,
    pub total_focus_minutes: i32,
}

#[derive(Debug, Clone, Serialize)]
pub struct MonthHeatmapItem {
    pub month: i32,
    pub review_count: usize,
    pub total_focus_minutes: i32,
    pub active_days: usize,
    pub heat_level: i32,
}

#[derive(Debug, Clone, Serialize)]
pub struct StreakResponse {
    pub current_streak: i32,
    pub longest_streak: i32,
}

pub fn is_leap_year(year: i32) -> bool {
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}

pub fn days_in_month(year: i32, month: i32) -> i32 {
    match month {
        1 | 3 | 5 | 7 | 8 | 10 | 12 => 31,
        4 | 6 | 9 | 11 => 30,
        2 => {
            if is_leap_year(year) {
                29
            } else {
                28
            }
        }
        _ => 30,
    }
}

/// Howard Hinnant's civil-to-days algorithm (UTC proleptic Gregorian).
pub fn days_from_civil(year: i32, month: i32, day: i32) -> i64 {
    let y = year as i64 - if month <= 2 { 1 } else { 0 };
    let era = if y >= 0 { y } else { y - 399 } / 400;
    let yoe = y - era * 400;
    let m = month as i64;
    let d = day as i64;
    let doy = (153 * (m + if m > 2 { -3 } else { 9 }) + 2) / 5 + d - 1;
    let doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
    era * 146_097 + doe - 719_468
}

/// Converts days since 1970-01-01 back to (year, month, day).
pub fn civil_from_days(z: i64) -> (i32, i32, i32) {
    let z = z + 719_468;
    let era = if z >= 0 { z } else { z - 146_096 } / 146_097;
    let doe = z - era * 146_097;
    let yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365;
    let y = yoe + era * 400;
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    let mp = (5 * doy + 2) / 153;
    let d = doy - (153 * mp + 2) / 5 + 1;
    let m = mp + if mp < 10 { 3 } else { -9 };
    let year = y + if m <= 2 { 1 } else { 0 };
    (year as i32, m as i32, d as i32)
}

/// 0 = Monday .. 6 = Sunday (ISO weekday).
pub fn iso_weekday_0(year: i32, month: i32, day: i32) -> i32 {
    let days = days_from_civil(year, month, day);
    // 1970-01-01 was Thursday (3 in Mon=0..Sun=6).
    (days + 3).rem_euclid(7) as i32
}

pub fn format_date_key(year: i32, month: i32, day: i32) -> String {
    format!("{:04}-{:02}-{:02}", year, month, day)
}

pub fn parse_date_key(key: &str) -> Option<(i32, i32, i32)> {
    let mut parts = key.split('-');
    let y = parts.next()?.parse::<i32>().ok()?;
    let m = parts.next()?.parse::<i32>().ok()?;
    let d = parts.next()?.parse::<i32>().ok()?;
    if !(1..=12).contains(&m) || !(1..=31).contains(&d) {
        return None;
    }
    Some((y, m, d))
}

fn compute_heat_level(has_review: bool, focus_minutes: i32) -> i32 {
    if focus_minutes >= 180 {
        4
    } else if focus_minutes >= 90 {
        3
    } else if focus_minutes >= 30 {
        2
    } else if focus_minutes > 0 || has_review {
        1
    } else {
        0
    }
}

pub fn build_month_grid(
    year: i32,
    month: i32,
    activities: &[DayActivityInput],
) -> MonthGridResponse {
    let safe_month = month.clamp(1, 12);
    let mut map: HashMap<&str, (bool, i32)> = HashMap::new();
    for a in activities {
        let entry = map.entry(a.date_key.as_str()).or_insert((false, 0));
        entry.0 |= a.has_review;
        entry.1 = entry.1.saturating_add(a.focus_minutes.max(0));
    }

    let first_weekday = iso_weekday_0(year, safe_month, 1);
    let first_day_num = days_from_civil(year, safe_month, 1);
    let total_days = days_in_month(year, safe_month);
    let total_cells = if first_weekday + total_days > 35 { 42 } else { 35 };

    let mut cells = Vec::with_capacity(total_cells as usize);
    let mut review_count = 0usize;
    let mut total_focus_minutes = 0i32;

    for idx in 0..total_cells {
        let z = first_day_num + (idx as i64) - (first_weekday as i64);
        let (cy, cm, cd) = civil_from_days(z);
        let key = format_date_key(cy, cm, cd);
        let in_current_month = cy == year && cm == safe_month;
        let (has_review, focus_minutes) = map.get(key.as_str()).copied().unwrap_or((false, 0));
        if in_current_month {
            if has_review {
                review_count += 1;
            }
            total_focus_minutes = total_focus_minutes.saturating_add(focus_minutes);
        }
        cells.push(CalendarCell {
            date_key: key,
            day_of_month: cd,
            in_current_month,
            has_review,
            focus_minutes,
            heat_level: compute_heat_level(has_review, focus_minutes),
        });
    }

    MonthGridResponse {
        year,
        month: safe_month,
        cells,
        review_count,
        total_focus_minutes,
    }
}

pub fn build_year_heatmap(year: i32, activities: &[DayActivityInput]) -> Vec<MonthHeatmapItem> {
    let mut month_reviews = [0usize; 12];
    let mut month_minutes = [0i32; 12];
    let mut month_days: [HashSet<i32>; 12] = Default::default();

    for a in activities {
        if let Some((y, m, d)) = parse_date_key(&a.date_key) {
            if y == year && (1..=12).contains(&m) {
                let idx = (m - 1) as usize;
                if a.has_review {
                    month_reviews[idx] += 1;
                }
                let mins = a.focus_minutes.max(0);
                month_minutes[idx] = month_minutes[idx].saturating_add(mins);
                if a.has_review || mins > 0 {
                    month_days[idx].insert(d);
                }
            }
        }
    }

    (0..12)
        .map(|i| {
            let mins = month_minutes[i];
            let active = month_days[i].len();
            let heat_level = if active >= 18 || mins >= 1200 {
                4
            } else if active >= 10 || mins >= 600 {
                3
            } else if active >= 4 || mins >= 180 {
                2
            } else if active > 0 || mins > 0 {
                1
            } else {
                0
            };
            MonthHeatmapItem {
                month: (i + 1) as i32,
                review_count: month_reviews[i],
                total_focus_minutes: mins,
                active_days: active,
                heat_level,
            }
        })
        .collect()
}

pub fn compute_streak(today_key: &str, active_keys: &[String]) -> StreakResponse {
    let Some((ty, tm, td)) = parse_date_key(today_key) else {
        return StreakResponse {
            current_streak: 0,
            longest_streak: 0,
        };
    };
    let today_z = days_from_civil(ty, tm, td);

    let mut day_nums: Vec<i64> = active_keys
        .iter()
        .filter_map(|k| parse_date_key(k))
        .map(|(y, m, d)| days_from_civil(y, m, d))
        .collect();
    day_nums.sort_unstable();
    day_nums.dedup();

    if day_nums.is_empty() {
        return StreakResponse {
            current_streak: 0,
            longest_streak: 0,
        };
    }

    let mut longest = 1i32;
    let mut run = 1i32;
    for w in day_nums.windows(2) {
        if w[1] == w[0] + 1 {
            run += 1;
            if run > longest {
                longest = run;
            }
        } else {
            run = 1;
        }
    }

    let day_set: HashSet<i64> = day_nums.into_iter().collect();
    let mut cursor = if day_set.contains(&today_z) {
        today_z
    } else if day_set.contains(&(today_z - 1)) {
        today_z - 1
    } else {
        return StreakResponse {
            current_streak: 0,
            longest_streak: longest,
        };
    };

    let mut current = 0i32;
    while day_set.contains(&cursor) {
        current += 1;
        cursor -= 1;
    }

    StreakResponse {
        current_streak: current,
        longest_streak: longest.max(current),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn validates_calendar_math_and_streaks() {
        // 2026-12-23 is Wednesday (ISO weekday 2 in Mon=0..Sun=6).
        assert_eq!(iso_weekday_0(2026, 12, 23), 2);
        assert_eq!(civil_from_days(days_from_civil(2026, 12, 23)), (2026, 12, 23));

        let grid = build_month_grid(
            2026,
            12,
            &[DayActivityInput {
                date_key: "2026-12-23".into(),
                has_review: true,
                focus_minutes: 95,
            }],
        );
        assert_eq!(grid.review_count, 1);
        assert_eq!(grid.total_focus_minutes, 95);
        assert!(grid.cells.len() == 35 || grid.cells.len() == 42);
        let cell = grid.cells.iter().find(|c| c.date_key == "2026-12-23").unwrap();
        assert_eq!(cell.heat_level, 3);

        let s = compute_streak(
            "2026-12-23",
            &[
                "2026-12-20".into(),
                "2026-12-21".into(),
                "2026-12-22".into(),
                "2026-12-23".into(),
                "2026-12-10".into(),
            ],
        );
        assert_eq!(s.current_streak, 4);
        assert_eq!(s.longest_streak, 4);
    }
}

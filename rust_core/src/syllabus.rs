use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Deserialize)]
pub struct TopicNode {
    pub completed: bool,
}

#[derive(Debug, Clone, Deserialize)]
pub struct ChapterNode {
    pub completed: bool,
    pub topics: Vec<TopicNode>,
}

#[derive(Debug, Clone, Deserialize)]
pub struct SubjectNode {
    pub completed: bool,
    pub chapters: Vec<ChapterNode>,
}

#[derive(Debug, Clone, Serialize)]
pub struct ProgressSummary {
    pub subjects_done: usize,
    pub subjects_total: usize,
    pub chapters_done: usize,
    pub chapters_total: usize,
    pub topics_done: usize,
    pub topics_total: usize,
    /// Unit-weighted completion percentage (0..=100).
    pub percent: i32,
}

pub fn compute_progress(subjects: &[SubjectNode]) -> ProgressSummary {
    let subjects_total = subjects.len();
    let mut subjects_done = 0usize;
    let mut chapters_total = 0usize;
    let mut chapters_done = 0usize;
    let mut topics_total = 0usize;
    let mut topics_done = 0usize;

    let mut weighted_units_done = 0usize;
    let mut weighted_units_total = 0usize;

    for subject in subjects {
        let mut all_chapters_done = !subject.chapters.is_empty();
        for chapter in &subject.chapters {
            chapters_total += 1;
            let chap_done = if chapter.topics.is_empty() {
                weighted_units_total += 1;
                if chapter.completed {
                    weighted_units_done += 1;
                }
                chapter.completed
            } else {
                let mut all_topics = true;
                for topic in &chapter.topics {
                    topics_total += 1;
                    weighted_units_total += 1;
                    if topic.completed {
                        topics_done += 1;
                        weighted_units_done += 1;
                    } else {
                        all_topics = false;
                    }
                }
                all_topics
            };

            if chap_done {
                chapters_done += 1;
            } else {
                all_chapters_done = false;
            }
        }

        let subj_done = if subject.chapters.is_empty() {
            weighted_units_total += 1;
            if subject.completed {
                weighted_units_done += 1;
            }
            subject.completed
        } else {
            all_chapters_done
        };

        if subj_done {
            subjects_done += 1;
        }
    }

    let percent = if weighted_units_total == 0 {
        0
    } else {
        ((weighted_units_done * 100) / weighted_units_total) as i32
    };

    ProgressSummary {
        subjects_done,
        subjects_total,
        chapters_done,
        chapters_total,
        topics_done,
        topics_total,
        percent,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rolls_up_nested_completion() {
        let data = vec![SubjectNode {
            completed: false,
            chapters: vec![
                ChapterNode {
                    completed: false,
                    topics: vec![
                        TopicNode { completed: true },
                        TopicNode { completed: true },
                    ],
                },
                ChapterNode {
                    completed: false,
                    topics: vec![
                        TopicNode { completed: true },
                        TopicNode { completed: false },
                    ],
                },
            ],
        }];
        let p = compute_progress(&data);
        assert_eq!(p.subjects_done, 0);
        assert_eq!(p.chapters_done, 1);
        assert_eq!(p.chapters_total, 2);
        assert_eq!(p.topics_done, 3);
        assert_eq!(p.topics_total, 4);
        assert_eq!(p.percent, 75);
    }
}

CREATE TABLE IF NOT EXISTS candidate_skills (
    candidate_id BIGINT NOT NULL REFERENCES candidates(id) ON DELETE CASCADE,
    skill_order INTEGER NOT NULL,
    skill VARCHAR(100) NOT NULL,
    PRIMARY KEY (candidate_id, skill_order)
);

CREATE INDEX IF NOT EXISTS idx_candidate_skills_skill ON candidate_skills (skill);

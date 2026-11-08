-- Initial schema: everything the PDF needs, in ONE migration.
-- After the first merge: never edit this file, only add new V<timestamp>__*.sql files.
-- ML tables (ml_predictions...) are intentionally NOT here: add them when the ML work starts.

-- ===== Core entities (Scenario 1) =====
CREATE TABLE teams (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE,
  min_staff INT NOT NULL,
  CONSTRAINT chk_teams_min_staff CHECK (min_staff >= 0)
);

CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(150) NOT NULL UNIQUE,
  full_name VARCHAR(120) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,            -- BCrypt only, never plaintext
  role VARCHAR(20) NOT NULL,
  team_id BIGINT NULL,                            -- NULL for HR
  hire_date DATE NOT NULL,                        -- seniority is computed, not stored
  paid_leave_balance DECIMAL(5,1) NOT NULL DEFAULT 0,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT chk_users_role CHECK (role IN ('EMPLOYEE','MANAGER','HR')),
  CONSTRAINT fk_users_team FOREIGN KEY (team_id) REFERENCES teams(id)
);

CREATE TABLE holidays (
  holiday_date DATE PRIMARY KEY,
  label VARCHAR(100) NOT NULL
);

CREATE TABLE leave_types (
  code VARCHAR(20) PRIMARY KEY,
  deducts_balance BOOLEAN NOT NULL,
  requires_justification BOOLEAN NOT NULL,
  notice_days INT NOT NULL DEFAULT 0,
  max_consecutive_working_days INT NULL,
  is_confidential BOOLEAN NOT NULL
);

INSERT INTO leave_types
  (code, deducts_balance, requires_justification, notice_days, max_consecutive_working_days, is_confidential)
VALUES
  ('PAID',        TRUE,  FALSE, 7, 15,   FALSE),
  ('UNPAID',      FALSE, FALSE, 0, NULL, FALSE),
  ('SICK',        FALSE, TRUE,  0, NULL, TRUE),
  ('BIRTH',       FALSE, TRUE,  0, NULL, TRUE),
  ('BEREAVEMENT', FALSE, TRUE,  0, NULL, TRUE);

-- ===== Requests, absences, conflicts, audit, notifications, email, optimization =====

-- Result of one run of the optimizer for a team and a date window.
CREATE TABLE optimization_runs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  team_id BIGINT NOT NULL,
  window_start DATE NOT NULL,
  window_end DATE NOT NULL,
  algorithm VARCHAR(40) NOT NULL,             -- GREEDY, GREEDY_LOCAL_SEARCH ...
  total_value INT NOT NULL,                   -- sum(score * working days) of the proposal
  fifo_value INT NOT NULL,                    -- same measure for first-come-first-served
  created_by BIGINT NOT NULL,
  created_at DATETIME NOT NULL,
  applied BOOLEAN NOT NULL DEFAULT FALSE,     -- TRUE once the manager validates the proposal
  CONSTRAINT chk_opt_window CHECK (window_end >= window_start),
  CONSTRAINT fk_opt_team FOREIGN KEY (team_id) REFERENCES teams(id),
  CONSTRAINT fk_opt_user FOREIGN KEY (created_by) REFERENCES users(id),
  INDEX idx_opt_team_window (team_id, window_start, window_end)
);

CREATE TABLE leave_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  type_code VARCHAR(20) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  working_days INT NOT NULL,                  -- computed server-side at submission
  status VARCHAR(20) NOT NULL,                -- PENDING, APPROVED, REJECTED, CANCELLED
  rejection_rule VARCHAR(40) NULL,            -- violated rule: NOTICE_PERIOD, INSUFFICIENT_BALANCE ...
  submitted_at DATETIME NOT NULL,
  decided_by BIGINT NULL,
  decided_at DATETIME NULL,
  decision_comment VARCHAR(300) NULL,
  justification_provided BOOLEAN NOT NULL DEFAULT FALSE,
  justification_ref VARCHAR(200) NULL,        -- visible ONLY to the team manager and HR
  -- optional attached document, stored in RustFS (private bucket); same visibility rule as the reference
  justification_file_key VARCHAR(255) NULL,   -- object key in the bucket (random, never the user's filename)
  justification_file_name VARCHAR(200) NULL,  -- original name, sanitized, for the download header only
  justification_content_type VARCHAR(100) NULL,
  justification_file_size BIGINT NULL,
  coverage_override_by BIGINT NULL,           -- manager who confirmed an under-staffed approval
  priority_score INT NULL,                    -- 5*rotation + min(seniority,10), set by the optimizer
  optimization_run_id BIGINT NULL,
  CONSTRAINT chk_lr_dates CHECK (end_date >= start_date),
  CONSTRAINT chk_lr_status CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
  CONSTRAINT fk_lr_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_lr_type FOREIGN KEY (type_code) REFERENCES leave_types(code),
  CONSTRAINT fk_lr_decided_by FOREIGN KEY (decided_by) REFERENCES users(id),
  CONSTRAINT fk_lr_override_by FOREIGN KEY (coverage_override_by) REFERENCES users(id),
  CONSTRAINT fk_lr_opt FOREIGN KEY (optimization_run_id) REFERENCES optimization_runs(id),
  INDEX idx_lr_user_dates (user_id, start_date, end_date),
  INDEX idx_lr_status_dates (status, start_date)
);

-- One row per APPROVED working day of absence. Coverage, calendar, statistics
-- and "rotation" all read this table. Filled on approval, deleted on cancellation.
CREATE TABLE absence_days (
  request_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  team_id BIGINT NOT NULL,
  day DATE NOT NULL,
  type_code VARCHAR(20) NOT NULL,
  PRIMARY KEY (request_id, day),
  CONSTRAINT fk_ad_request FOREIGN KEY (request_id) REFERENCES leave_requests(id) ON DELETE CASCADE,
  CONSTRAINT fk_ad_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_ad_team FOREIGN KEY (team_id) REFERENCES teams(id),
  INDEX idx_ad_team_day (team_id, day),
  INDEX idx_ad_user_day (user_id, day)
);

-- Every detected conflict: feeds the "conflicts detected" dashboard KPI.
CREATE TABLE conflict_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NOT NULL,
  rule_code VARCHAR(40) NOT NULL,
  detail VARCHAR(300) NULL,
  detected_at DATETIME NOT NULL,
  CONSTRAINT fk_cl_request FOREIGN KEY (request_id) REFERENCES leave_requests(id) ON DELETE CASCADE,
  INDEX idx_cl_detected (detected_at)
);

-- Who did what and when (HR only, filter by employee).
CREATE TABLE audit_logs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  actor_id BIGINT NOT NULL,
  action VARCHAR(20) NOT NULL,                -- CREATE, APPROVE, REJECT, CANCEL, OPTIMIZE, UPDATE, DELETE, DOWNLOAD (justification file)
  entity_type VARCHAR(30) NOT NULL,
  entity_id BIGINT NULL,
  target_user_id BIGINT NULL,                 -- employee concerned: enables the filter by employee
  details JSON NULL,
  created_at DATETIME NOT NULL,
  CONSTRAINT chk_audit_action CHECK (action IN ('CREATE','APPROVE','REJECT','CANCEL','OPTIMIZE','UPDATE','DELETE','DOWNLOAD')),
  CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users(id),
  CONSTRAINT fk_audit_target FOREIGN KEY (target_user_id) REFERENCES users(id),
  INDEX idx_audit_target_time (target_user_id, created_at),
  INDEX idx_audit_time (created_at)
);

-- In-app notifications (also the source for real-time push).
CREATE TABLE notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  type VARCHAR(30) NOT NULL,                  -- REQUEST_RECEIVED, DECISION_MADE, REQUEST_CANCELLED
  payload JSON NOT NULL,
  created_at DATETIME NOT NULL,
  read_at DATETIME NULL,
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_notif_user_unread (user_id, read_at)
);

-- Outbox pattern: the request transaction writes the email row, a background job sends it.
CREATE TABLE email_outbox (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  to_address VARCHAR(150) NOT NULL,
  subject VARCHAR(200) NOT NULL,
  body TEXT NOT NULL,
  status VARCHAR(10) NOT NULL DEFAULT 'PENDING',   -- PENDING, SENT, FAILED
  attempts INT NOT NULL DEFAULT 0,
  last_error VARCHAR(300) NULL,
  created_at DATETIME NOT NULL,
  sent_at DATETIME NULL,
  CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING','SENT','FAILED')),
  INDEX idx_outbox_status (status, created_at)
);

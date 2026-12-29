ALTER TABLE leave_requests
ADD COLUMN balance_deducted_days DECIMAL(4, 1) NOT NULL DEFAULT 0;
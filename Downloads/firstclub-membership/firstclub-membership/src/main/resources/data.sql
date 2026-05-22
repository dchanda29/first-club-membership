-- =============================================================
-- Seed data for FirstClub Membership Service
-- Loaded at startup via spring.sql.init.mode=always
-- =============================================================

-- Sample Users
INSERT INTO users (id, name, email, phone, cohort, created_at)
VALUES
    ('u001', 'Arjun Sharma',  'arjun@example.com',  '9876543210', 'PREMIUM_COHORT', CURRENT_TIMESTAMP),
    ('u002', 'Priya Verma',   'priya@example.com',  '9876543211', 'REGULAR',        CURRENT_TIMESTAMP),
    ('u003', 'Rahul Gupta',   'rahul@example.com',  '9876543212', 'REGULAR',        CURRENT_TIMESTAMP),
    ('u004', 'Sneha Iyer',    'sneha@example.com',  '9876543213', 'VIP_COHORT',     CURRENT_TIMESTAMP);

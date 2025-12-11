-- Seed test data for development
-- Password for all test users: "password123" (BCrypt hashed)

-- Insert test users
INSERT INTO users (id, email, password_hash, role, created_at) VALUES
('rider-001', 'rider1@quickride.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYzQzQQ5seG', 'RIDER', NOW()),
('rider-002', 'rider2@quickride.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYzQzQQ5seG', 'RIDER', NOW()),
('driver-001', 'driver1@quickride.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYzQzQQ5seG', 'DRIVER', NOW()),
('driver-002', 'driver2@quickride.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYzQzQQ5seG', 'DRIVER', NOW()),
('driver-003', 'driver3@quickride.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYzQzQQ5seG', 'DRIVER', NOW()),
('admin-001', 'admin@quickride.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYzQzQQ5seG', 'ADMIN', NOW());

-- Insert user profiles
INSERT INTO user_profiles (user_id, name, phone, rating, total_rides) VALUES
('rider-001', 'John Doe', '+1234567890', 4.8, 25),
('rider-002', 'Jane Smith', '+1234567891', 4.9, 42),
('driver-001', 'Mike Johnson', '+1234567892', 4.7, 150),
('driver-002', 'Sarah Williams', '+1234567893', 4.9, 200),
('driver-003', 'Tom Brown', '+1234567894', 4.6, 95),
('admin-001', 'Admin User', '+1234567895', 5.0, 0);

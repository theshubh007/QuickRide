-- Additional performance indexes

-- Composite index for ride queries by rider and status
CREATE INDEX idx_rider_status ON rides(rider_id, status);

-- Composite index for ride queries by driver and status
CREATE INDEX idx_driver_status ON rides(driver_id, status);

-- Index for finding recent rides
CREATE INDEX idx_completed_at ON rides(completed_at);

-- Index for user profile lookups with rating
CREATE INDEX idx_user_rating ON user_profiles(user_id, rating);

-- Index for active drivers
CREATE INDEX idx_driver_status_location ON driver_profiles(status, current_location_lat, current_location_lng);

-- Add full-text search index for addresses (optional, for future use)
ALTER TABLE rides ADD FULLTEXT INDEX idx_pickup_address (pickup_address);
ALTER TABLE rides ADD FULLTEXT INDEX idx_dropoff_address (dropoff_address);

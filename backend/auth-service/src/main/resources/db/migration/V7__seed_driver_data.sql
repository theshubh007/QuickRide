-- Insert driver profiles
INSERT INTO driver_profiles (driver_id, vehicle_type, license_plate, license_number, status, current_location_lat, current_location_lng, acceptance_rate) VALUES
('driver-001', 'SEDAN', 'ABC-1234', 'DL12345678', 'AVAILABLE', 37.7749, -122.4194, 95.5),
('driver-002', 'SUV', 'XYZ-5678', 'DL87654321', 'AVAILABLE', 37.7849, -122.4094, 98.2),
('driver-003', 'LUXURY', 'LUX-9999', 'DL11223344', 'OFFLINE', 37.7649, -122.4294, 92.8);

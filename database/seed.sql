-- QuickVaani Seed Data (MySQL 8+)
USE quickvaani_db;

INSERT INTO users (name, phone, role, preferred_language, auto_detect_enabled, avatar_initials, rating, vehicle_info)
VALUES
  ('Priya Sundaram', '+91-98401-11223', 'CUSTOMER', 'ta-IN', TRUE, 'PS', 4.9, NULL),
  ('Arjun Reddy', '+91-98480-33445', 'CUSTOMER', 'te-IN', TRUE, 'AR', 4.8, NULL),
  ('Ravi Kumar', '+91-98111-55667', 'PARTNER', 'hi-IN', TRUE, 'RK', 4.9, 'KA-03-EV-4821 • Electric Scooter'),
  ('Ananya Patel', '+91-99000-77889', 'SUPERVISOR', 'en-IN', TRUE, 'AP', 5.0, NULL)
ON DUPLICATE KEY UPDATE name = VALUES(name);

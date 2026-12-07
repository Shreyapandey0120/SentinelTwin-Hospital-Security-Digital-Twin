INSERT INTO hospitals (name, code, address, created_at, updated_at)
VALUES (
    'Northbridge General Hospital',
    'NGH',
    '18 Harbour Road, Northbridge',
    NOW(),
    NOW()
);

INSERT INTO floors (hospital_id, name, level_number, created_at, updated_at)
SELECT id, 'Level 1 — Main Clinical Floor', 1, NOW(), NOW()
FROM hospitals
WHERE code = 'NGH';

INSERT INTO rooms (
    floor_id, code, name, room_type, sensitivity_level, occupancy_status, security_status,
    restricted, layout_x, layout_z, layout_width, layout_depth, created_at, updated_at
)
SELECT f.id, v.code, v.name, v.room_type, v.sensitivity_level, 'VACANT', 'NORMAL',
       v.restricted, v.layout_x, v.layout_z, v.layout_width, v.layout_depth, NOW(), NOW()
FROM floors f
JOIN hospitals h ON h.id = f.hospital_id AND h.code = 'NGH'
JOIN (
    VALUES
        ('RECEPTION', 'Reception', 'RECEPTION', 'PUBLIC', FALSE, -4.4, -3.1, 3.8, 2.5),
        ('EMERGENCY', 'Emergency', 'EMERGENCY', 'HIGH', TRUE, -4.4, 1.7, 3.8, 3.2),
        ('PHARMACY', 'Pharmacy', 'PHARMACY', 'MODERATE', TRUE, 0.0, -3.1, 3.4, 2.5),
        ('CORRIDOR', 'Corridor', 'CORRIDOR', 'PUBLIC', FALSE, 0.0, 0.4, 3.4, 2.4),
        ('GENERAL_WARD', 'General Ward', 'GENERAL_WARD', 'MODERATE', FALSE, 4.4, -3.1, 3.8, 2.5),
        ('ICU', 'ICU', 'ICU', 'CRITICAL', TRUE, 4.4, 1.7, 3.8, 3.2)
) AS v(code, name, room_type, sensitivity_level, restricted, layout_x, layout_z, layout_width, layout_depth)
    ON TRUE;

INSERT INTO cameras (room_id, name, location_note, active, created_at, updated_at)
SELECT r.id,
       r.name || ' Camera',
       'Ceiling overview of ' || r.name,
       TRUE,
       NOW(),
       NOW()
FROM rooms r;

INSERT INTO sensors (room_id, name, sensor_type, active, created_at, updated_at)
SELECT r.id, r.name || ' Door Contact', 'DOOR', TRUE, NOW(), NOW()
FROM rooms r
WHERE r.code IN ('ICU', 'PHARMACY', 'EMERGENCY', 'GENERAL_WARD');

INSERT INTO sensors (room_id, name, sensor_type, active, created_at, updated_at)
SELECT r.id, r.name || ' Motion', 'MOTION', TRUE, NOW(), NOW()
FROM rooms r
WHERE r.code IN ('CORRIDOR', 'RECEPTION');

INSERT INTO sensors (room_id, name, sensor_type, active, created_at, updated_at)
SELECT r.id, r.name || ' Smoke', 'SMOKE', TRUE, NOW(), NOW()
FROM rooms r;

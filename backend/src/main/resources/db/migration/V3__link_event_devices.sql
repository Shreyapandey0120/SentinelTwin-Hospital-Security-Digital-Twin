ALTER TABLE security_events
    ADD COLUMN camera_id BIGINT REFERENCES cameras (id),
    ADD COLUMN sensor_id BIGINT REFERENCES sensors (id);

CREATE INDEX idx_events_camera ON security_events (camera_id);
CREATE INDEX idx_events_sensor ON security_events (sensor_id);

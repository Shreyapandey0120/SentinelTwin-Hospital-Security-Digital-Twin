import React, { useEffect, useState } from 'react';
import { Camera, Cpu, Flame, ShieldAlert, Upload, Zap } from 'lucide-react';
import { api } from '../api/client';

const EVENT_TYPES = [
  'UNAUTHORIZED_ACCESS',
  'SUSPICIOUS_ACTIVITY',
  'DANGEROUS_OBJECT',
  'FIRE_ALARM',
  'AUTHORIZED_ENTRY',
];

export default function VisionSimPanel({ rooms, userRole, onEventProcessed }) {
  const canSimulate = userRole === 'ADMIN' || userRole === 'SECURITY_OFFICER';
  const [roomId, setRoomId] = useState('');
  const [cameras, setCameras] = useState([]);
  const [cameraId, setCameraId] = useState('');
  const [eventType, setEventType] = useState('DANGEROUS_OBJECT');
  const [confidence, setConfidence] = useState('0.91');
  const [cameraEvidence, setCameraEvidence] = useState(true);
  const [sensorEvidence, setSensorEvidence] = useState(true);
  const [description, setDescription] = useState('');
  const [simResult, setSimResult] = useState(null);
  const [simBusy, setSimBusy] = useState(false);

  // Vision service state
  const [visionOnline, setVisionOnline] = useState(null);
  const [visionResult, setVisionResult] = useState(null);
  const [visionBusy, setVisionBusy] = useState(false);
  const [visionError, setVisionError] = useState('');
  const [simError, setSimError] = useState('');

  useEffect(() => {
    if (!roomId && rooms.length > 0) {
      const icu = rooms.find((r) => r.code === 'ICU') || rooms[0];
      setRoomId(String(icu.id));
    }
  }, [rooms, roomId]);

  useEffect(() => {
    if (!roomId) return;
    api.getRoom(roomId)
      .then((detail) => {
        const active = (detail.cameras || []).filter((camera) => camera.active);
        setCameras(active);
        setCameraId((current) => (
          active.some((camera) => String(camera.id) === current) ? current : (active[0] ? String(active[0].id) : '')
        ));
      })
      .catch(() => {
        setCameras([]);
        setCameraId('');
      });
  }, [roomId]);

  useEffect(() => {
    api.visionHealth()
      .then(() => setVisionOnline(true))
      .catch(() => setVisionOnline(false));
  }, []);

  const handleSimulate = async (e) => {
    e.preventDefault();
    setSimBusy(true);
    setSimError('');
    try {
      const res = await api.simulateEvent({
        eventType,
        roomId: Number(roomId),
        detectionConfidence: Number(confidence),
        cameraEvidence,
        sensorEvidence,
        description: description || undefined,
      });
      setSimResult(res);
      onEventProcessed?.(res);
    } catch (err) {
      setSimError(err.message || 'Simulation failed');
    } finally {
      setSimBusy(false);
    }
  };

  const handleUploadFrame = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setVisionBusy(true);
    setVisionError('');
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await api.visionAnalyze(fd);
      setVisionResult(res);
    } catch (err) {
      setVisionError(err.message || 'Vision service unavailable on port 8001');
    } finally {
      e.target.value = '';
      setVisionBusy(false);
    }
  };

  const handleSyntheticVision = async (scenario) => {
    if (scenario === 'qr_rahul') {
      const generalWard = rooms.find((r) => r.code === 'GENERAL_WARD');
      if (generalWard) setRoomId(String(generalWard.id));
    } else if (scenario === 'alert_object') {
      const icu = rooms.find((r) => r.code === 'ICU');
      if (icu) setRoomId(String(icu.id));
    }
    setVisionBusy(true);
    setVisionError('');
    try {
      const res = await api.visionSampleFrame(scenario);
      setVisionResult(res);
    } catch (err) {
      setVisionError(err.message || 'Vision service unavailable on port 8001');
    } finally {
      setVisionBusy(false);
    }
  };

  const forwardVisionToTwin = async () => {
    if (!visionResult || !canSimulate) return;
    setSimBusy(true);
    setSimError('');
    setVisionError('');
    try {
      const res = await api.ingestVision({
        roomId: Number(roomId),
        cameraId: cameraId ? Number(cameraId) : undefined,
        recommendedEventType: visionResult.recommended_event_type || 'SUSPICIOUS_ACTIVITY',
        detectionConfidence: visionResult.top_confidence || 0.85,
        qrCodes: visionResult.qr_codes || [],
        detections: (visionResult.detections || []).map((detection) => ({
          label: detection.label,
          confidence: detection.confidence,
          risk: detection.risk,
        })),
        summary: visionResult.summary,
      });
      setSimResult(res);
      onEventProcessed?.(res);
    } catch (err) {
      setVisionError(err.message || 'Could not ingest frame into ATPE');
    } finally {
      setSimBusy(false);
    }
  };

  const selectedRoom = rooms.find((r) => String(r.id) === String(roomId));

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <div>
        <h2 style={{ margin: '0 0 4px', fontSize: '1.15rem' }}>YOLO / OpenCV CCTV Analytics & Security Simulator</h2>
        <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
          Analyze camera frames using YOLOv8 + OpenCV QR/object detection or trigger simulated hospital telemetry events.
        </p>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 16 }}>
        {/* YOLO / OpenCV Panel */}
        <div className="panel" style={{ padding: 20, display: 'grid', gap: 14, alignContent: 'start' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600 }}>
              <Camera size={18} color="#38bdf8" />
              YOLOv8 + OpenCV Frame Inspector
            </div>
            <span className={`badge ${visionOnline ? 'badge-active' : 'badge-muted'}`}>
              {visionOnline === null ? 'Checking...' : visionOnline ? 'Vision Online' : 'Vision Offline'}
            </span>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <div>
              <label className="label">Target Hospital Zone</label>
              <select className="select" value={roomId} onChange={(e) => setRoomId(e.target.value)}>
                {rooms.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.name} ({r.sensitivityLevel})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Source camera</label>
              <select className="select" value={cameraId} onChange={(e) => setCameraId(e.target.value)}>
                {cameras.length === 0 && <option value="">No active camera in this room</option>}
                {cameras.map((camera) => (
                  <option key={camera.id} value={camera.id}>
                    {camera.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            <label className="btn btn-primary" style={{ margin: 0 }}>
              <Upload size={15} /> Upload CCTV / QR Frame
              <input type="file" accept="image/*" hidden onChange={handleUploadFrame} />
            </label>
            <button type="button" className="btn" disabled={visionBusy} onClick={() => handleSyntheticVision('qr_rahul')}>
              Test QR Frame (Rahul)
            </button>
            <button type="button" className="btn btn-danger" disabled={visionBusy} onClick={() => handleSyntheticVision('alert_object')}>
              Test Threat Frame
            </button>
          </div>

          {visionError && (
            <div style={{ padding: 10, borderRadius: 8, background: 'rgba(239,68,68,0.14)', color: '#fca5a5', fontSize: '0.82rem' }}>
              {visionError}
            </div>
          )}

          {visionBusy && <div style={{ fontSize: '0.84rem', color: 'var(--accent)' }}>Running OpenCV + YOLOv8 inference...</div>}

          {visionResult && (
            <div style={{ display: 'grid', gap: 12 }}>
              {visionResult.annotated_image_base64 && (
                <img
                  src={`data:image/jpeg;base64,${visionResult.annotated_image_base64}`}
                  alt="YOLO OpenCV Annotated Output"
                  style={{ width: '100%', borderRadius: 10, border: '1px solid var(--border)' }}
                />
              )}

              <div style={{ padding: 10, borderRadius: 9, background: '#09111f', fontSize: '0.82rem' }}>
                <div style={{ fontWeight: 600, marginBottom: 4 }}>{visionResult.summary}</div>
                {visionResult.qr_codes?.length > 0 && (
                  <div className="mono" style={{ color: '#6ee7b7', fontSize: '0.78rem' }}>
                    OpenCV QR Decoded: {visionResult.qr_codes.join(', ')}
                  </div>
                )}
                {visionResult.detections?.length > 0 && (
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginTop: 6 }}>
                    {visionResult.detections.map((d, idx) => (
                      <span key={idx} className={`badge ${d.risk === 'HIGH' ? 'badge-critical' : 'badge-info'}`}>
                        {d.label} ({(d.confidence * 100).toFixed(0)}%)
                      </span>
                    ))}
                  </div>
                )}
              </div>

              <button
                type="button"
                className="btn btn-amber"
                disabled={!canSimulate || simBusy}
                onClick={forwardVisionToTwin}
              >
                <Zap size={15} /> Ingest into {selectedRoom?.name || 'Zone'} & ATPE ({visionResult.recommended_event_type})
              </button>
            </div>
          )}
        </div>

        {/* Manual Security Event Simulator */}
        <form onSubmit={handleSimulate} className="panel" style={{ padding: 20, display: 'grid', gap: 12, alignContent: 'start' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600 }}>
            <Cpu size={18} color="#f59e0b" />
            Digital Twin Event Simulator
          </div>

          <div>
            <label className="label">Target Hospital Zone</label>
            <select className="select" value={roomId} onChange={(e) => setRoomId(e.target.value)}>
              {rooms.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.name} ({r.sensitivityLevel})
                </option>
              ))}
            </select>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 120px', gap: 10 }}>
            <div>
              <label className="label">Event Type</label>
              <select className="select" value={eventType} onChange={(e) => setEventType(e.target.value)}>
                {EVENT_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {t.replace(/_/g, ' ')}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Confidence</label>
              <input
                type="number"
                step="0.01"
                min="0"
                max="1"
                className="input"
                value={confidence}
                onChange={(e) => setConfidence(e.target.value)}
              />
            </div>
          </div>

          <div style={{ display: 'flex', gap: 16, fontSize: '0.84rem' }}>
            <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, cursor: 'pointer' }}>
              <input type="checkbox" checked={cameraEvidence} onChange={(e) => setCameraEvidence(e.target.checked)} />
              Camera Evidence
            </label>
            <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, cursor: 'pointer' }}>
              <input type="checkbox" checked={sensorEvidence} onChange={(e) => setSensorEvidence(e.target.checked)} />
              IoT Sensor Evidence
            </label>
          </div>

          <div>
            <label className="label">Telemetry Description</label>
            <input
              className="input"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional description of camera/sensor observation..."
            />
          </div>

          <button type="submit" className="btn btn-danger" disabled={!canSimulate || simBusy}>
            {eventType === 'FIRE_ALARM' ? <Flame size={15} /> : <ShieldAlert size={15} />}
            {simBusy ? 'Processing...' : 'Trigger Event & Broadcast to Twin'}
          </button>

          {simError && (
            <div style={{ padding: 10, borderRadius: 8, background: 'rgba(239,68,68,0.14)', color: '#fca5a5', fontSize: '0.82rem' }}>
              {simError}
            </div>
          )}

          {simResult && (
            <div style={{ padding: 12, borderRadius: 10, background: '#09111f', border: '1px solid var(--border-strong)', fontSize: '0.82rem', display: 'grid', gap: 4 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <strong>{simResult.roomName} · {simResult.eventType}</strong>
                <span className={`badge badge-${simResult.threatCategory.toLowerCase()}`}>
                  Score {simResult.threatScore} ({simResult.threatCategory})
                </span>
              </div>
              <div style={{ color: 'var(--text-secondary)' }}>{simResult.description}</div>
              <div style={{ color: 'var(--accent)', fontSize: '0.76rem' }}>
                Room Status: {simResult.roomSecurityStatus} {simResult.incidentCreated ? `· Incident #${simResult.incidentId} Opened` : ''}
              </div>
            </div>
          )}
        </form>
      </div>
    </div>
  );
}

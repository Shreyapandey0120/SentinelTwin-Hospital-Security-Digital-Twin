import React, { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  Bell,
  Building2,
  Camera,
  Cpu,
  DoorClosed,
  LogOut,
  QrCode,
  Radio,
  RefreshCw,
  ShieldCheck,
  Users,
  Wifi,
  WifiOff,
} from 'lucide-react';
import { api, clearSession, getStoredToken, getStoredUser } from './api/client';
import { useRealtimeSocket } from './hooks/useWebSocket';
import LoginView from './components/LoginView';
import HospitalTwin3D from './components/HospitalTwin3D';
import VisitorsPanel from './components/VisitorsPanel';
import AccessScannerPanel from './components/AccessScannerPanel';
import IncidentsPanel from './components/IncidentsPanel';
import VisionSimPanel from './components/VisionSimPanel';
import AlertsDrawer from './components/AlertsDrawer';

const TABS = [
  { id: 'twin', label: '3D Digital Twin', icon: Building2 },
  { id: 'scanner', label: 'QR / ID Scanner', icon: QrCode },
  { id: 'visitors', label: 'Visitor Passes', icon: Users },
  { id: 'incidents', label: 'Incidents & ATPE', icon: AlertTriangle },
  { id: 'vision', label: 'YOLO Vision & Sim', icon: Cpu },
];

export default function App() {
  const [user, setUser] = useState(() => (getStoredToken() ? getStoredUser() : null));
  const [activeTab, setActiveTab] = useState('twin');
  const [dashboard, setDashboard] = useState(null);
  const [rooms, setRooms] = useState([]);
  const [selectedRoomId, setSelectedRoomId] = useState(null);
  const [selectedRoomDetail, setSelectedRoomDetail] = useState(null);
  const [visits, setVisits] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [alertsOpen, setAlertsOpen] = useState(false);
  const [toast, setToast] = useState(null);
  const [pulseRoomId, setPulseRoomId] = useState(null);
  const [scannerPrefill, setScannerPrefill] = useState({ token: '', roomId: '' });
  const [loading, setLoading] = useState(false);
  const [sensorReading, setSensorReading] = useState('');
  const [sensorBusyId, setSensorBusyId] = useState(null);
  const [sensorStatus, setSensorStatus] = useState('');

  const pulseTimerRef = React.useRef(null);
  const toastTimerRef = React.useRef(null);

  const loadAll = useCallback(async () => {
    if (!getStoredToken()) return;
    setLoading(true);
    try {
      const [dash, visitList, incidentList, alertList] = await Promise.all([
        api.getDashboard(),
        api.listVisits(),
        api.listIncidents(),
        api.listAlerts(),
      ]);
      setDashboard(dash);
      setRooms(dash.rooms || []);
      setVisits(visitList || []);
      setIncidents(incidentList || []);
      setAlerts(alertList || []);
      setSelectedRoomId((prev) => prev || dash.rooms?.[0]?.id || null);
    } catch (err) {
      if (err.status === 401) {
        clearSession();
        setUser(null);
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (user) {
      loadAll();
    }
  }, [user, loadAll]);

  useEffect(() => {
    if (!user || !selectedRoomId) {
      setSelectedRoomDetail(null);
      return;
    }
    let cancelled = false;
    api
      .getRoom(selectedRoomId)
      .then((detail) => {
        if (!cancelled) setSelectedRoomDetail(detail);
      })
      .catch(() => {});
    return () => {
      cancelled = true;
    };
  }, [user, selectedRoomId, rooms]);

  const handleRealtime = useCallback(
    (_topic, msg) => {
      if (!msg) return;
      if (msg.room) {
        setRooms((prev) => prev.map((r) => (r.id === msg.room.id ? msg.room : r)));
        setPulseRoomId(msg.room.id);
        if (pulseTimerRef.current) clearTimeout(pulseTimerRef.current);
        pulseTimerRef.current = setTimeout(() => setPulseRoomId(null), 3500);
      }
      if (msg.alert) {
        setAlerts((prev) => {
          if (prev.some((a) => a.id === msg.alert.id)) return prev;
          return [msg.alert, ...prev];
        });
        setToast(msg.alert);
        if (toastTimerRef.current) clearTimeout(toastTimerRef.current);
        toastTimerRef.current = setTimeout(() => setToast(null), 6000);
      }
      if (msg.incident) {
        setIncidents((prev) => {
          const exists = prev.some((i) => i.id === msg.incident.id);
          if (exists) {
            return prev.map((i) => (i.id === msg.incident.id ? msg.incident : i));
          }
          return [msg.incident, ...prev];
        });
      }
      api.getDashboard().then((dash) => {
        if (getStoredToken()) setDashboard(dash);
      }).catch(() => {});
    },
    []
  );

  useEffect(() => {
    return () => {
      if (pulseTimerRef.current) clearTimeout(pulseTimerRef.current);
      if (toastTimerRef.current) clearTimeout(toastTimerRef.current);
    };
  }, []);

  const wsConnected = useRealtimeSocket(Boolean(user), handleRealtime);

  const canOperateSensors = user?.role === 'ADMIN' || user?.role === 'SECURITY_OFFICER';

  const handleTriggerSensor = async (sensor) => {
    setSensorBusyId(sensor.id);
    setSensorStatus('');
    try {
      const result = await api.triggerSensor(sensor.id, sensorReading.trim());
      setSensorStatus(
        `${sensor.name}: ${result.eventType} · score ${result.threatScore} (${result.threatCategory})`
      );
      await loadAll();
    } catch (err) {
      setSensorStatus(err.message || 'Sensor trigger failed');
    } finally {
      setSensorBusyId(null);
    }
  };

  const handleLogout = () => {
    clearSession();
    setUser(null);
    setActiveTab('twin');
    setDashboard(null);
    setRooms([]);
    setSelectedRoomId(null);
    setSelectedRoomDetail(null);
    setVisits([]);
    setIncidents([]);
    setAlerts([]);
    setAlertsOpen(false);
    setToast(null);
    setPulseRoomId(null);
    setScannerPrefill({ token: '', roomId: '' });
    setSensorReading('');
    setSensorStatus('');
  };

  const handleMarkAlertRead = async (id) => {
    try {
      const updated = await api.markAlertRead(id);
      setAlerts((prev) => prev.map((a) => (a.id === id ? updated : a)));
    } catch {
      // ignore
    }
  };

  if (!user) {
    return <LoginView onAuthenticated={(u) => setUser(u)} />;
  }

  const unreadCount = alerts.filter((a) => !a.read).length;

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      {/* Top Command Header */}
      <header className="app-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div
            style={{
              width: 36,
              height: 36,
              borderRadius: 10,
              background: 'linear-gradient(135deg, #0ea5e9, #10b981)',
              display: 'grid',
              placeItems: 'center',
            }}
          >
            <ShieldCheck size={20} color="#fff" />
          </div>
          <div>
            <div style={{ fontWeight: 700, fontSize: '1.05rem', letterSpacing: '-0.02em' }}>
              SentinelTwin · {dashboard?.hospitalName || 'Northbridge General Hospital'}
            </div>
            <div style={{ fontSize: '0.74rem', color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 8 }}>
              <span>Signed in as <strong>{user.fullName}</strong></span>
              <span className="badge badge-info" style={{ fontSize: '0.66rem' }}>{user.role}</span>
            </div>
          </div>
        </div>

        {/* Navigation Tabs */}
        <nav style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
          {TABS.map((tab) => {
            const Icon = tab.icon;
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setActiveTab(tab.id)}
                className="btn"
                style={{
                  padding: '8px 13px',
                  fontSize: '0.82rem',
                  borderColor: active ? 'var(--accent)' : 'var(--border)',
                  background: active ? 'rgba(56, 189, 248, 0.16)' : 'transparent',
                  color: active ? '#f8fafc' : 'var(--text-secondary)',
                }}
              >
                <Icon size={15} />
                {tab.label}
                {tab.id === 'incidents' && (dashboard?.openIncidents || 0) > 0 && (
                  <span style={{ background: '#ef4444', color: '#fff', borderRadius: 99, padding: '1px 6px', fontSize: '0.68rem' }}>
                    {dashboard.openIncidents}
                  </span>
                )}
              </button>
            );
          })}
        </nav>

        {/* Right Telemetry Controls */}
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <span
            className={`badge ${wsConnected ? 'badge-active' : 'badge-alert'}`}
            style={{ fontSize: '0.7rem' }}
          >
            {wsConnected ? <Wifi size={12} /> : <WifiOff size={12} />}
            {wsConnected ? 'WS Live' : 'WS Reconnecting'}
          </span>

          <button type="button" className="btn" style={{ padding: '7px 11px' }} onClick={loadAll} disabled={loading}>
            <RefreshCw size={15} />
          </button>

          <button
            type="button"
            className="btn"
            style={{ position: 'relative', padding: '7px 11px' }}
            onClick={() => setAlertsOpen(true)}
          >
            <Bell size={16} />
            {unreadCount > 0 && (
              <span
                style={{
                  position: 'absolute',
                  top: -5,
                  right: -5,
                  background: '#ef4444',
                  color: '#fff',
                  borderRadius: 99,
                  padding: '1px 6px',
                  fontSize: '0.68rem',
                  fontWeight: 700,
                }}
              >
                {unreadCount}
              </span>
            )}
          </button>

          <button type="button" className="btn btn-danger" style={{ padding: '7px 11px' }} onClick={handleLogout}>
            <LogOut size={15} />
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main style={{ flex: 1, maxWidth: 1440, width: '100%', margin: '0 auto', padding: '20px 24px 36px', display: 'grid', gap: 18, alignContent: 'start' }}>
        {/* KPI Strip */}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))', gap: 12 }}>
          <div className="panel" style={{ padding: '14px 16px' }}>
            <div style={{ fontSize: '0.74rem', color: 'var(--text-secondary)', textTransform: 'uppercase' }}>Monitored Zones</div>
            <div style={{ fontSize: '1.55rem', fontWeight: 700, marginTop: 4 }}>{dashboard?.totalRooms ?? rooms.length}</div>
          </div>
          <div className="panel" style={{ padding: '14px 16px' }}>
            <div style={{ fontSize: '0.74rem', color: 'var(--text-secondary)', textTransform: 'uppercase' }}>Active Visitor Passes</div>
            <div style={{ fontSize: '1.55rem', fontWeight: 700, marginTop: 4, color: '#6ee7b7' }}>{dashboard?.activeVisits ?? 0}</div>
          </div>
          <div className="panel" style={{ padding: '14px 16px' }}>
            <div style={{ fontSize: '0.74rem', color: 'var(--text-secondary)', textTransform: 'uppercase' }}>Open Incidents</div>
            <div style={{ fontSize: '1.55rem', fontWeight: 700, marginTop: 4, color: (dashboard?.openIncidents || 0) > 0 ? '#fcd34d' : 'var(--text-primary)' }}>
              {dashboard?.openIncidents ?? 0}
            </div>
          </div>
          <div className="panel" style={{ padding: '14px 16px' }}>
            <div style={{ fontSize: '0.74rem', color: 'var(--text-secondary)', textTransform: 'uppercase' }}>Critical Threats</div>
            <div style={{ fontSize: '1.55rem', fontWeight: 700, marginTop: 4, color: (dashboard?.criticalIncidents || 0) > 0 ? '#fca5a5' : 'var(--text-primary)' }}>
              {dashboard?.criticalIncidents ?? 0}
            </div>
          </div>
        </div>

        {/* Active View */}
        {activeTab === 'twin' && (
          <div style={{ display: 'grid', gap: 18 }}>
            <div className="twin-layout">
              <HospitalTwin3D
                rooms={rooms}
                selectedRoomId={selectedRoomId}
                onSelectRoom={setSelectedRoomId}
                pulseRoomId={pulseRoomId}
              />

              {/* Right Room Digital Twin Inspector */}
              <div className="panel" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 14 }}>
                {!selectedRoomDetail ? (
                  <div style={{ color: 'var(--text-muted)', padding: 24 }}>Select a room in the 3D scene to inspect sensors, cameras, and security status.</div>
                ) : (
                  <>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                      <div>
                        <div style={{ fontSize: '0.72rem', color: 'var(--accent)', textTransform: 'uppercase' }}>
                          {selectedRoomDetail.room.floorName} · {selectedRoomDetail.room.code}
                        </div>
                        <h3 style={{ margin: '2px 0 4px', fontSize: '1.15rem' }}>{selectedRoomDetail.room.name}</h3>
                      </div>
                      <span className={`badge badge-${selectedRoomDetail.room.securityStatus.toLowerCase()}`}>
                        {selectedRoomDetail.room.securityStatus}
                      </span>
                    </div>

                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                      <div style={{ padding: 9, borderRadius: 9, background: '#09111f', fontSize: '0.8rem' }}>
                        <div style={{ color: 'var(--text-muted)', fontSize: '0.7rem' }}>SENSITIVITY</div>
                        <strong>{selectedRoomDetail.room.sensitivityLevel}</strong>
                      </div>
                      <div style={{ padding: 9, borderRadius: 9, background: '#09111f', fontSize: '0.8rem' }}>
                        <div style={{ color: 'var(--text-muted)', fontSize: '0.7rem' }}>ACCESS POLICY</div>
                        <strong>{selectedRoomDetail.room.restricted ? 'Restricted Zone' : 'Open / Public'}</strong>
                      </div>
                    </div>

                    <div>
                      <div style={{ fontSize: '0.74rem', fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase', marginBottom: 6 }}>
                        CCTV Cameras ({selectedRoomDetail.cameras.length})
                      </div>
                      {selectedRoomDetail.cameras.map((cam) => (
                        <div key={cam.id} style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '7px 10px', borderRadius: 8, background: '#09111f', fontSize: '0.8rem', marginBottom: 5 }}>
                          <Camera size={14} color="#38bdf8" />
                          <div style={{ flex: 1 }}>
                            <div style={{ fontWeight: 600 }}>{cam.name}</div>
                            <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>{cam.locationNote}</div>
                          </div>
                          <span className="badge badge-active" style={{ fontSize: '0.64rem' }}>LIVE</span>
                        </div>
                      ))}
                    </div>

                    <div>
                      <div style={{ fontSize: '0.74rem', fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase', marginBottom: 6 }}>
                        IoT Security Sensors ({selectedRoomDetail.sensors.length})
                      </div>
                      <div style={{ display: 'grid', gap: 5 }}>
                        {selectedRoomDetail.sensors.map((sensor) => (
                          <div key={sensor.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, padding: '7px 10px', borderRadius: 8, background: '#09111f', fontSize: '0.8rem' }}>
                            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 7 }}>
                              {sensor.sensorType === 'DOOR' ? <DoorClosed size={14} color="#10b981" /> : <Radio size={14} color="#a78bfa" />}
                              {sensor.name}
                            </span>
                            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                              <span className={`badge ${sensor.active ? 'badge-muted' : 'badge-alert'}`} style={{ fontSize: '0.64rem' }}>
                                {sensor.active ? sensor.sensorType : 'OFFLINE'}
                              </span>
                              <button
                                type="button"
                                className="btn"
                                style={{ padding: '4px 8px', fontSize: '0.72rem' }}
                                disabled={!canOperateSensors || !sensor.active || sensorBusyId === sensor.id}
                                onClick={() => handleTriggerSensor(sensor)}
                              >
                                {sensorBusyId === sensor.id ? 'Sending' : 'Trigger'}
                              </button>
                            </span>
                          </div>
                        ))}
                      </div>
                      <input
                        className="input"
                        value={sensorReading}
                        onChange={(e) => setSensorReading(e.target.value)}
                        placeholder="Optional sensor reading sent with the next trigger"
                        disabled={!canOperateSensors}
                      />
                      {sensorStatus && (
                        <div style={{ fontSize: '0.78rem', color: 'var(--accent)' }}>{sensorStatus}</div>
                      )}
                    </div>

                    <div style={{ marginTop: 'auto', display: 'flex', gap: 8 }}>
                      <button
                        type="button"
                        className="btn btn-primary"
                        style={{ flex: 1, fontSize: '0.8rem' }}
                        onClick={() => {
                          setScannerPrefill({ token: 'ST-RAHUL-2026', roomId: String(selectedRoomDetail.room.id) });
                          setActiveTab('scanner');
                        }}
                      >
                        <QrCode size={14} /> Check Access Here
                      </button>
                      <button
                        type="button"
                        className="btn"
                        style={{ fontSize: '0.8rem' }}
                        onClick={() => setActiveTab('vision')}
                      >
                        Simulate
                      </button>
                    </div>
                  </>
                )}
              </div>
            </div>

            {/* Recent Security Event Telemetry */}
            <div className="panel" style={{ padding: 16 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, marginBottom: 10 }}>
                <Activity size={17} color="#38bdf8" />
                Recent Security Telemetry Feed
              </div>
              <div style={{ display: 'grid', gap: 8 }}>
                {(dashboard?.recentEvents || []).length === 0 ? (
                  <div style={{ color: 'var(--text-muted)', fontSize: '0.84rem' }}>
                    No events yet — try scanning Rahul or Shyam in the QR / ID Scanner tab.
                  </div>
                ) : (
                  dashboard.recentEvents.map((ev) => (
                    <div key={ev.id} style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 8, padding: '9px 12px', borderRadius: 9, background: '#09111f', border: '1px solid var(--border)', fontSize: '0.82rem' }}>
                      <div>
                        <strong>{ev.roomName}</strong> · <span className="mono">{ev.eventType}</span>{' '}
                        <span style={{ color: 'var(--text-muted)' }}>{ev.source}</span>{' '}
                        {ev.cameraName && <span> · {ev.cameraName}</span>}
                        {ev.sensorName && <span> · {ev.sensorName}</span>}
                        {ev.personName && <span style={{ color: 'var(--accent)' }}> ({ev.personName})</span>}
                        <div style={{ fontSize: '0.76rem', color: 'var(--text-secondary)', marginTop: 2 }}>{ev.description}</div>
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <span className={`badge ${ev.authorizationStatus === 'AUTHORIZED' ? 'badge-granted' : 'badge-alert'}`}>
                          {ev.authorizationStatus}
                        </span>
                        <span style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                          {new Date(ev.createdAt).toLocaleTimeString()}
                        </span>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>
        )}

        {activeTab === 'scanner' && (
          <AccessScannerPanel
            rooms={rooms}
            visits={visits}
            userRole={user.role}
            initialToken={scannerPrefill.token}
            initialRoomId={scannerPrefill.roomId}
            onAccessChecked={() => loadAll()}
          />
        )}

        {activeTab === 'visitors' && (
          <VisitorsPanel
            visits={visits}
            rooms={rooms}
            userRole={user.role}
            onRefresh={loadAll}
            onSendToScanner={(token, roomId) => {
              setScannerPrefill({ token, roomId: String(roomId) });
              setActiveTab('scanner');
            }}
          />
        )}

        {activeTab === 'incidents' && (
          <IncidentsPanel incidents={incidents} userRole={user.role} onRefresh={loadAll} />
        )}

        {activeTab === 'vision' && (
          <VisionSimPanel rooms={rooms} userRole={user.role} onEventProcessed={() => loadAll()} />
        )}
      </main>

      <AlertsDrawer
        open={alertsOpen}
        onClose={() => setAlertsOpen(false)}
        alerts={alerts}
        onMarkRead={handleMarkAlertRead}
      />

      {/* Live WebSocket Alert Toast */}
      {toast && (
        <div
          onClick={() => {
            setToast(null);
            setAlertsOpen(true);
          }}
          style={{
            position: 'fixed',
            bottom: 20,
            right: 20,
            maxWidth: 370,
            padding: '14px 16px',
            borderRadius: 12,
            background: '#160d14',
            border: '1px solid rgba(239, 68, 68, 0.65)',
            boxShadow: '0 16px 40px rgba(0,0,0,0.65)',
            cursor: 'pointer',
            zIndex: 70,
          }}
        >
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 4 }}>
            <span style={{ fontWeight: 700, fontSize: '0.88rem', color: '#fca5a5' }}>{toast.title}</span>
            <span className="badge badge-critical">LIVE ALERT</span>
          </div>
          <div style={{ fontSize: '0.8rem', color: '#e2e8f0' }}>{toast.message}</div>
        </div>
      )}
    </div>
  );
}

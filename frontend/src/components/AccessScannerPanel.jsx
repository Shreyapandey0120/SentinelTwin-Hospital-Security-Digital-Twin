import React, { useEffect, useRef, useState } from 'react';
import { Html5Qrcode } from 'html5-qrcode';
import { QrCode, ScanLine, ShieldCheck, ShieldAlert, Camera, Upload, CheckCircle2, XCircle } from 'lucide-react';
import { api } from '../api/client';

export default function AccessScannerPanel({
  rooms,
  visits,
  userRole,
  initialToken,
  initialRoomId,
  onAccessChecked,
}) {
  const canCheckAccess = userRole === 'ADMIN' || userRole === 'SECURITY_OFFICER';
  const [token, setToken] = useState(initialToken || 'ST-RAHUL-2026');
  const [roomId, setRoomId] = useState(initialRoomId ? String(initialRoomId) : '');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [decision, setDecision] = useState(null);
  const [cameraActive, setCameraActive] = useState(false);
  const [visionHint, setVisionHint] = useState('');
  const scannerRef = useRef(null);

  useEffect(() => {
    if (initialToken) setToken(initialToken);
  }, [initialToken]);

  useEffect(() => {
    if (initialRoomId) {
      setRoomId(String(initialRoomId));
    } else if (!roomId && rooms.length > 0) {
      const ward = rooms.find((r) => r.code === 'GENERAL_WARD') || rooms[0];
      setRoomId(String(ward.id));
    }
  }, [initialRoomId, rooms, roomId]);

  useEffect(() => {
    return () => {
      if (scannerRef.current) {
        scannerRef.current.stop().catch(() => {});
        scannerRef.current = null;
      }
    };
  }, []);

  const runCheck = async (overrideToken, overrideRoomId) => {
    const activeToken = (overrideToken ?? token).trim();
    const activeRoomId = Number(overrideRoomId ?? roomId);
    if (!activeToken || !activeRoomId) {
      setError('Provide a QR credential token and select a target hospital room.');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const res = await api.checkAccess({
        credentialToken: activeToken,
        roomId: activeRoomId,
      });
      setDecision(res);
      setToken(activeToken);
      setRoomId(String(activeRoomId));
      onAccessChecked?.(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const toggleLiveCamera = async () => {
    if (cameraActive) {
      try {
        await scannerRef.current?.stop();
      } catch {
        // ignore stop error
      }
      scannerRef.current = null;
      setCameraActive(false);
      return;
    }

    try {
      const html5Qr = new Html5Qrcode('qr-reader-region');
      scannerRef.current = html5Qr;
      setCameraActive(true);
      await html5Qr.start(
        { facingMode: 'environment' },
        { fps: 10, qrbox: { width: 220, height: 220 } },
        async (decodedText) => {
          setToken(decodedText);
          await html5Qr.stop().catch(() => {});
          scannerRef.current = null;
          setCameraActive(false);
          if (canCheckAccess) {
            runCheck(decodedText, roomId);
          }
        },
        () => {}
      );
    } catch (err) {
      setCameraActive(false);
      setError('Camera unavailable in this browser/device. Use QR image upload or manual/preset tokens below.');
    }
  };

  const handleImageUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setError('');
    setVisionHint('');

    try {
      // First try browser Html5Qrcode file scan, fallback to Python OpenCV /vision/analyze
      try {
        const qr = new Html5Qrcode('qr-file-hidden');
        const decoded = await qr.scanFile(file, false);
        setToken(decoded);
        setVisionHint(`Decoded QR locally: ${decoded}`);
        if (canCheckAccess) {
          await runCheck(decoded, roomId);
        }
        return;
      } catch {
        // Fallback to OpenCV QR detector in vision service
      }

      try {
        const formData = new FormData();
        formData.append('file', file);
        const vision = await api.visionAnalyze(formData);
        if (vision.qr_codes?.length > 0) {
          const decoded = vision.qr_codes[0];
          setToken(decoded);
          setVisionHint(`OpenCV QR decoded: ${decoded}`);
          if (canCheckAccess) {
            await runCheck(decoded, roomId);
          }
        } else {
          setError('No QR code detected in the uploaded image.');
        }
      } catch {
        setError('Could not decode QR from image (browser decoder and Vision service both did not find a QR).');
      }
    } finally {
      e.target.value = '';
    }
  };

  const generalWard = rooms.find((r) => r.code === 'GENERAL_WARD');
  const icu = rooms.find((r) => r.code === 'ICU');

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <div>
        <h2 style={{ margin: '0 0 4px', fontSize: '1.15rem' }}>QR Code & ID Card Gate Access Control</h2>
        <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
          Verify visitor QR credentials against room-level permissions and trigger real-time ATPE threat scoring.
        </p>
      </div>

      {!canCheckAccess && (
        <div className="panel" style={{ padding: 14, borderColor: 'rgba(245,158,11,0.4)', color: '#fcd34d', fontSize: '0.85rem' }}>
          Your current role (<strong>{userRole}</strong>) has read-only access here. Sign in as <strong>officer</strong> or <strong>admin</strong> to execute gate access checks.
        </div>
      )}

      {/* One-Click Rahul & Shyam Scenarios */}
      <div className="panel" style={{ padding: 16 }}>
        <div style={{ fontSize: '0.78rem', fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase', marginBottom: 10 }}>
          Preset Access Verification Scenarios (Rahul vs. Shyam)
        </div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
          <button
            type="button"
            className="btn btn-success"
            disabled={!canCheckAccess || loading || !generalWard}
            onClick={() => runCheck('ST-RAHUL-2026', generalWard?.id)}
          >
            <ShieldCheck size={16} />
            1. Rahul (Authorized) → General Ward
          </button>

          <button
            type="button"
            className="btn btn-amber"
            disabled={!canCheckAccess || loading || !icu}
            onClick={() => runCheck('ST-RAHUL-2026', icu?.id)}
          >
            <ShieldAlert size={16} />
            2. Rahul (Restricted Zone) → ICU
          </button>

          <button
            type="button"
            className="btn btn-danger"
            disabled={!canCheckAccess || loading || !icu}
            onClick={() => runCheck('ST-SHYAM-2026', icu?.id)}
          >
            <ShieldAlert size={16} />
            3. Shyam (Unauthorized / Revoked) → ICU
          </button>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 16 }}>
        {/* Left: Scanner Input */}
        <div className="panel" style={{ padding: 20, display: 'grid', gap: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600 }}>
              <ScanLine size={18} color="#38bdf8" />
              Gate Credential Scanner
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              <button type="button" className="btn" style={{ padding: '6px 10px', fontSize: '0.78rem' }} onClick={toggleLiveCamera}>
                <Camera size={14} /> {cameraActive ? 'Stop Cam' : 'Live Cam'}
              </button>
              <label className="btn" style={{ padding: '6px 10px', fontSize: '0.78rem', margin: 0 }}>
                <Upload size={14} /> Upload QR
                <input type="file" accept="image/*" hidden onChange={handleImageUpload} />
              </label>
            </div>
          </div>

          <div
            id="qr-reader-region"
            style={{
              display: cameraActive ? 'block' : 'none',
              borderRadius: 10,
              overflow: 'hidden',
              border: '1px solid var(--border-strong)',
            }}
          />
          <div id="qr-file-hidden" style={{ display: 'none' }} />

          {visionHint && (
            <div style={{ fontSize: '0.78rem', color: '#6ee7b7', background: 'rgba(16,185,129,0.12)', padding: '8px 10px', borderRadius: 8 }}>
              {visionHint}
            </div>
          )}

          <div>
            <label className="label">QR / ID Credential Token</label>
            <input
              className="input mono"
              value={token}
              onChange={(e) => setToken(e.target.value)}
              placeholder="Paste or scan token (e.g. ST-RAHUL-2026)"
            />
          </div>

          <div>
            <label className="label">Quick Select Active/Seeded Pass</label>
            <select
              className="select"
              value=""
              onChange={(e) => {
                if (e.target.value) setToken(e.target.value);
              }}
            >
              <option value="">Choose a visitor pass...</option>
              {visits.map((v) => (
                <option key={v.id} value={v.credentialToken}>
                  {v.visitorName} — {v.credentialToken} ({v.status})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="label">Checkpoint Room / Door</label>
            <select className="select" value={roomId} onChange={(e) => setRoomId(e.target.value)}>
              {rooms.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.name} · {r.sensitivityLevel} {r.restricted ? '(Restricted)' : '(Open)'}
                </option>
              ))}
            </select>
          </div>

          {error && (
            <div style={{ padding: 10, borderRadius: 8, background: 'rgba(239,68,68,0.14)', color: '#fca5a5', fontSize: '0.84rem' }}>
              {error}
            </div>
          )}

          <button
            type="button"
            className="btn btn-primary"
            disabled={!canCheckAccess || loading}
            onClick={() => runCheck()}
          >
            <QrCode size={16} />
            {loading ? 'Verifying Access...' : 'Verify Credential & Evaluate ATPE'}
          </button>
        </div>

        {/* Right: Access Decision & ATPE Breakdown */}
        <div className="panel" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ fontWeight: 600 }}>Access Control Decision & ATPE Output</div>

          {!decision ? (
            <div style={{ flex: 1, display: 'grid', placeItems: 'center', color: 'var(--text-muted)', fontSize: '0.88rem', padding: 32, textAlign: 'center' }}>
              Scan or run a preset scenario on the left to inspect the authorization outcome, ATPE threat score, and live 3D room update.
            </div>
          ) : (
            <>
              <div
                style={{
                  padding: 14,
                  borderRadius: 12,
                  border: `1px solid ${decision.decision === 'ACCESS_GRANTED' ? 'rgba(16,185,129,0.5)' : 'rgba(239,68,68,0.5)'}`,
                  background: decision.decision === 'ACCESS_GRANTED' ? 'rgba(16,185,129,0.12)' : 'rgba(239,68,68,0.12)',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 7, fontWeight: 700, fontSize: '1rem' }}>
                    {decision.decision === 'ACCESS_GRANTED' ? (
                      <CheckCircle2 size={19} color="#10b981" />
                    ) : (
                      <XCircle size={19} color="#ef4444" />
                    )}
                    {decision.decision}
                  </span>
                  <span className="badge badge-info">{decision.reasonCode}</span>
                </div>
                <div style={{ fontSize: '0.86rem', color: 'var(--text-primary)' }}>{decision.message}</div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
                <div style={{ padding: 10, borderRadius: 9, background: '#09111f', border: '1px solid var(--border)' }}>
                  <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>PERSON</div>
                  <div style={{ fontWeight: 600, fontSize: '0.86rem', marginTop: 2 }}>{decision.personName || 'Unknown'}</div>
                </div>
                <div style={{ padding: 10, borderRadius: 9, background: '#09111f', border: '1px solid var(--border)' }}>
                  <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>ROOM STATUS</div>
                  <div style={{ fontWeight: 600, fontSize: '0.86rem', marginTop: 2 }}>{decision.roomSecurityStatus}</div>
                </div>
                <div style={{ padding: 10, borderRadius: 9, background: '#09111f', border: '1px solid var(--border)' }}>
                  <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>ATPE SCORE</div>
                  <div style={{ fontWeight: 700, fontSize: '0.92rem', marginTop: 2 }}>
                    {decision.threatScore} / 100 ({decision.threatCategory})
                  </div>
                </div>
              </div>

              {decision.factors?.length > 0 && (
                <div style={{ display: 'grid', gap: 8 }}>
                  <div style={{ fontSize: '0.74rem', fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase' }}>
                    Explainable ATPE Factors
                  </div>
                  {decision.factors.map((f, idx) => (
                    <div key={idx} style={{ fontSize: '0.78rem' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 3 }}>
                        <span>
                          <strong>{f.factor}</strong> <span style={{ color: 'var(--text-muted)' }}>({f.input})</span>
                        </span>
                        <span className="mono">+{f.contribution.toFixed(1)}</span>
                      </div>
                      <div style={{ height: 5, borderRadius: 99, background: 'rgba(148,163,184,0.15)', overflow: 'hidden' }}>
                        <div
                          style={{
                            width: `${Math.min(100, (f.contribution / 35) * 100)}%`,
                            height: '100%',
                            background: decision.decision === 'ACCESS_GRANTED' ? '#10b981' : '#f59e0b',
                          }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              )}

              <div style={{ fontSize: '0.78rem', color: 'var(--text-secondary)', lineHeight: 1.5, background: '#09111f', padding: 10, borderRadius: 9 }}>
                {decision.explanation}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}

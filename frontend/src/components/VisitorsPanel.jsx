import React, { useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { UserPlus, QrCode, Ban, CheckCircle2, XCircle, Printer, ArrowRight, ShieldCheck, ShieldAlert } from 'lucide-react';
import { api } from '../api/client';

const PURPOSES = ['PATIENT_VISIT', 'CONSULTATION', 'DELIVERY', 'MAINTENANCE', 'INTERVIEW', 'OTHER'];

export default function VisitorsPanel({
  visits,
  rooms,
  userRole,
  onRefresh,
  onSendToScanner,
}) {
  const canManageVisits = userRole === 'ADMIN' || userRole === 'RECEPTIONIST';
  const [statusFilter, setStatusFilter] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [selectedBadge, setSelectedBadge] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [tableError, setTableError] = useState('');

  const [form, setForm] = useState({
    fullName: '',
    phone: '',
    email: '',
    purpose: 'PATIENT_VISIT',
    destinationRoomId: rooms[0]?.id ? String(rooms[0].id) : '',
    additionalRoomIds: [],
    hostName: '',
    validHours: '8',
    notes: '',
  });

  const filteredVisits = statusFilter ? visits.filter((v) => v.status === statusFilter) : visits;
  const rahulVisit = visits.find((v) => v.credentialToken === 'ST-RAHUL-2026' || v.visitorName?.toLowerCase().includes('rahul'));
  const shyamVisit = visits.find((v) => v.credentialToken === 'ST-SHYAM-2026' || v.visitorName?.toLowerCase().includes('shyam'));

  const toggleAdditionalRoom = (roomId) => {
    if (String(roomId) === String(form.destinationRoomId)) return;
    setForm((prev) => {
      const exists = prev.additionalRoomIds.includes(roomId);
      return {
        ...prev,
        additionalRoomIds: exists
          ? prev.additionalRoomIds.filter((id) => id !== roomId)
          : [...prev.additionalRoomIds, roomId],
      };
    });
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      const now = new Date();
      const hours = Math.max(1, Number(form.validHours || 8));
      const startsAt = new Date(now.getTime() - 60 * 1000).toISOString();
      const expiresAt = new Date(now.getTime() + hours * 3600 * 1000).toISOString();

      const created = await api.registerVisit({
        fullName: form.fullName,
        phone: form.phone,
        email: form.email || null,
        purpose: form.purpose,
        destinationRoomId: Number(form.destinationRoomId || rooms[0]?.id),
        startsAt,
        expiresAt,
        additionalRoomIds: form.additionalRoomIds,
        hostName: form.hostName || null,
        notes: form.notes || null,
      });
      setShowModal(false);
      setSelectedBadge(created);
      setForm({
        fullName: '',
        phone: '',
        email: '',
        purpose: 'PATIENT_VISIT',
        destinationRoomId: rooms[0]?.id ? String(rooms[0].id) : '',
        additionalRoomIds: [],
        hostName: '',
        validHours: '8',
        notes: '',
      });
      await onRefresh();
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleRevoke = async (visitId) => {
    setTableError('');
    try {
      await api.revokeVisit(visitId);
      await onRefresh();
    } catch (err) {
      setTableError(err.message || 'Could not revoke visitor pass');
    }
  };

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      {/* Header & Actions */}
      <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
        <div>
          <h2 style={{ margin: '0 0 4px', fontSize: '1.15rem' }}>Visitor Entry & Digital QR Passes</h2>
          <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
            Register hospital visitors, assign zone-level room permissions, and issue/revoke scannable QR ID credentials.
          </p>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <select
            className="select"
            style={{ width: 160 }}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="SCHEDULED">Scheduled</option>
            <option value="REVOKED">Revoked</option>
            <option value="EXPIRED">Expired</option>
          </select>

          <button
            type="button"
            className="btn btn-primary"
            disabled={!canManageVisits}
            title={canManageVisits ? 'Register a new visitor' : 'Requires ADMIN or RECEPTIONIST role'}
            onClick={() => {
              setForm((f) => ({ ...f, destinationRoomId: f.destinationRoomId || String(rooms[0]?.id || '') }));
              setShowModal(true);
            }}
          >
            <UserPlus size={16} />
            Register Visitor
          </button>
        </div>
      </div>

      {/* Featured Demo Visitors: Rahul (Authorized) & Shyam (Unauthorized) */}
      {(rahulVisit || shyamVisit) && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(290px, 1fr))', gap: 14 }}>
          {rahulVisit && (
            <div className="panel" style={{ padding: 16, borderColor: 'rgba(16, 185, 129, 0.35)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 7, marginBottom: 4 }}>
                    <ShieldCheck size={17} color="#10b981" />
                    <span style={{ fontWeight: 600 }}>{rahulVisit.visitorName}</span>
                    <span className="badge badge-active">Authorized Example</span>
                  </div>
                  <div className="mono" style={{ fontSize: '0.78rem', color: 'var(--accent)', marginBottom: 6 }}>
                    Token: {rahulVisit.credentialToken}
                  </div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                    Permitted: {rahulVisit.permissions?.map((p) => p.roomName).join(', ')}
                  </div>
                </div>
                <button type="button" className="btn btn-success" style={{ padding: '6px 10px', fontSize: '0.78rem' }} onClick={() => setSelectedBadge(rahulVisit)}>
                  <QrCode size={14} /> QR Pass
                </button>
              </div>
            </div>
          )}

          {shyamVisit && (
            <div className="panel" style={{ padding: 16, borderColor: 'rgba(239, 68, 68, 0.35)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 7, marginBottom: 4 }}>
                    <ShieldAlert size={17} color="#ef4444" />
                    <span style={{ fontWeight: 600 }}>{shyamVisit.visitorName}</span>
                    <span className="badge badge-revoked">Unauthorized Example</span>
                  </div>
                  <div className="mono" style={{ fontSize: '0.78rem', color: '#fca5a5', marginBottom: 6 }}>
                    Token: {shyamVisit.credentialToken} ({shyamVisit.credentialStatus})
                  </div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                    Revoked visitor credential — scanning triggers ATPE alert.
                  </div>
                </div>
                <button type="button" className="btn btn-danger" style={{ padding: '6px 10px', fontSize: '0.78rem' }} onClick={() => setSelectedBadge(shyamVisit)}>
                  <QrCode size={14} /> QR Pass
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Visits Table */}
      {tableError && (
        <div style={{ padding: 10, borderRadius: 8, background: 'rgba(239,68,68,0.14)', color: '#fca5a5', fontSize: '0.84rem' }}>
          {tableError}
        </div>
      )}
      <div className="panel" style={{ overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.85rem' }}>
          <thead>
            <tr style={{ borderBottom: '1px solid var(--border)', color: 'var(--text-secondary)', textAlign: 'left' }}>
              <th style={{ padding: '12px 14px' }}>Visitor</th>
              <th style={{ padding: '12px 14px' }}>Purpose & Host</th>
              <th style={{ padding: '12px 14px' }}>Destination & Zones</th>
              <th style={{ padding: '12px 14px' }}>Credential Token</th>
              <th style={{ padding: '12px 14px' }}>Status</th>
              <th style={{ padding: '12px 14px', textAlign: 'right' }}>Actions</th>
            </tr>
          </thead>
          <tbody>
            {filteredVisits.length === 0 ? (
              <tr>
                <td colSpan={6} style={{ padding: 24, textAlign: 'center', color: 'var(--text-muted)' }}>
                  No visitor records found.
                </td>
              </tr>
            ) : (
              filteredVisits.map((visit) => (
                <tr key={visit.id} style={{ borderBottom: '1px solid var(--border)' }}>
                  <td style={{ padding: '12px 14px' }}>
                    <div style={{ fontWeight: 600 }}>{visit.visitorName}</div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>{visit.phone}</div>
                  </td>
                  <td style={{ padding: '12px 14px' }}>
                    <div>{visit.purpose.replace('_', ' ')}</div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--text-secondary)' }}>
                      Host: {visit.hostName || '—'}
                    </div>
                  </td>
                  <td style={{ padding: '12px 14px' }}>
                    <div style={{ fontWeight: 500 }}>{visit.destinationRoomName}</div>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 4, marginTop: 4 }}>
                      {visit.permissions?.map((p) => (
                        <span key={p.roomId} className="badge badge-muted" style={{ fontSize: '0.66rem' }}>
                          {p.roomName}
                        </span>
                      ))}
                    </div>
                  </td>
                  <td style={{ padding: '12px 14px' }}>
                    <span className="mono" style={{ fontSize: '0.76rem', color: 'var(--accent)' }}>
                      {visit.credentialToken}
                    </span>
                  </td>
                  <td style={{ padding: '12px 14px' }}>
                    <span className={`badge badge-${visit.status.toLowerCase()}`}>{visit.status}</span>
                  </td>
                  <td style={{ padding: '12px 14px', textAlign: 'right' }}>
                    <div style={{ display: 'inline-flex', gap: 6 }}>
                      <button type="button" className="btn" style={{ padding: '6px 10px', fontSize: '0.76rem' }} onClick={() => setSelectedBadge(visit)}>
                        <QrCode size={14} /> ID / QR
                      </button>
                      {onSendToScanner && (
                        <button
                          type="button"
                          className="btn"
                          style={{ padding: '6px 10px', fontSize: '0.76rem' }}
                          onClick={() => onSendToScanner(visit.credentialToken, visit.destinationRoomId)}
                        >
                          <ArrowRight size={14} /> Scan
                        </button>
                      )}
                      {canManageVisits && visit.status === 'ACTIVE' && (
                        <button
                          type="button"
                          className="btn btn-danger"
                          style={{ padding: '6px 10px', fontSize: '0.76rem' }}
                          onClick={() => handleRevoke(visit.id)}
                        >
                          <Ban size={14} /> Revoke
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* Register Visitor Modal */}
      {showModal && (
        <div className="modal-backdrop" onClick={() => setShowModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <h3 style={{ margin: 0 }}>Register Hospital Visitor</h3>
              <button type="button" className="btn" style={{ padding: '4px 9px' }} onClick={() => setShowModal(false)}>
                Close
              </button>
            </div>

            {error && (
              <div style={{ marginBottom: 12, padding: 10, borderRadius: 8, background: 'rgba(239,68,68,0.15)', color: '#fca5a5', fontSize: '0.84rem' }}>
                {error}
              </div>
            )}

            <form onSubmit={handleRegister} style={{ display: 'grid', gap: 12 }}>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div>
                  <label className="label">Full Name *</label>
                  <input className="input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} placeholder="e.g., Priya Menon" />
                </div>
                <div>
                  <label className="label">Phone *</label>
                  <input className="input" required value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="+91-98..." />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div>
                  <label className="label">Email</label>
                  <input type="email" className="input" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="visitor@example.com" />
                </div>
                <div>
                  <label className="label">Host / Doctor</label>
                  <input className="input" value={form.hostName} onChange={(e) => setForm({ ...form, hostName: e.target.value })} placeholder="Dr. Meera Nair" />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 100px', gap: 10 }}>
                <div>
                  <label className="label">Visit Purpose</label>
                  <select className="select" value={form.purpose} onChange={(e) => setForm({ ...form, purpose: e.target.value })}>
                    {PURPOSES.map((p) => (
                      <option key={p} value={p}>{p.replace('_', ' ')}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label">Destination Room</label>
                  <select className="select" value={form.destinationRoomId} onChange={(e) => setForm({ ...form, destinationRoomId: e.target.value })}>
                    {rooms.map((r) => (
                      <option key={r.id} value={r.id}>{r.name} ({r.sensitivityLevel})</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label">Valid (hrs)</label>
                  <input type="number" min="1" max="72" className="input" value={form.validHours} onChange={(e) => setForm({ ...form, validHours: e.target.value })} />
                </div>
              </div>

              <div>
                <label className="label">Additional Permitted Zones</label>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                  {rooms.map((room) => {
                    const isDestination = String(room.id) === String(form.destinationRoomId);
                    const checked = form.additionalRoomIds.includes(room.id) || isDestination;
                    return (
                      <button
                        key={room.id}
                        type="button"
                        disabled={isDestination}
                        onClick={() => toggleAdditionalRoom(room.id)}
                        className="btn"
                        title={isDestination ? 'Destination room is automatically permitted' : undefined}
                        style={{
                          padding: '5px 10px',
                          fontSize: '0.76rem',
                          borderColor: checked ? 'var(--accent)' : 'var(--border)',
                          background: checked ? 'rgba(56, 189, 248, 0.16)' : 'var(--bg-elevated)',
                        }}
                      >
                        {room.name}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div>
                <label className="label">Notes</label>
                <textarea className="textarea" rows={2} value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} placeholder="Escort or pass instructions..." />
              </div>

              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting ? 'Generating QR Credential...' : 'Issue Visitor QR Pass'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Digital QR ID Card Modal */}
      {selectedBadge && (
        <div className="modal-backdrop" onClick={() => setSelectedBadge(null)}>
          <div className="modal-card" style={{ maxWidth: 440 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
              <div style={{ fontWeight: 700, fontSize: '1.05rem' }}>Digital Visitor ID Card</div>
              <span className={`badge badge-${selectedBadge.status.toLowerCase()}`}>{selectedBadge.status}</span>
            </div>

            <div
              style={{
                padding: 20,
                borderRadius: 14,
                background: 'linear-gradient(145deg, #0b192f, #09111f)',
                border: `1px solid ${selectedBadge.status === 'ACTIVE' ? 'rgba(16,185,129,0.45)' : 'rgba(239,68,68,0.45)'}`,
                display: 'grid',
                justifyItems: 'center',
                gap: 14,
                textAlign: 'center',
              }}
            >
              <div style={{ fontSize: '0.74rem', letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--accent)' }}>
                Northbridge General Hospital · SentinelTwin Pass
              </div>

              <div style={{ padding: 12, background: '#ffffff', borderRadius: 12 }}>
                <QRCodeSVG
                  value={selectedBadge.credentialToken || ''}
                  size={172}
                  level="M"
                  includeMargin={false}
                />
              </div>

              <div>
                <div style={{ fontSize: '1.15rem', fontWeight: 700 }}>{selectedBadge.visitorName}</div>
                <div style={{ fontSize: '0.82rem', color: 'var(--text-secondary)', marginTop: 2 }}>
                  {selectedBadge.purpose.replace('_', ' ')} · Destination: {selectedBadge.destinationRoomName}
                </div>
                <div className="mono" style={{ fontSize: '0.75rem', color: 'var(--accent)', marginTop: 8, wordBreak: 'break-all' }}>
                  {selectedBadge.credentialToken}
                </div>
              </div>

              <div style={{ width: '100%', paddingTop: 10, borderTop: '1px solid var(--border)', fontSize: '0.75rem', color: 'var(--text-secondary)', display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                  {selectedBadge.credentialStatus === 'ACTIVE' ? <CheckCircle2 size={13} color="#10b981" /> : <XCircle size={13} color="#ef4444" />}
                  Credential: {selectedBadge.credentialStatus}
                </span>
                <span>Exp: {new Date(selectedBadge.expiresAt).toLocaleString()}</span>
              </div>
            </div>

            <div style={{ display: 'flex', gap: 8, marginTop: 16 }}>
              {onSendToScanner && (
                <button
                  type="button"
                  className="btn btn-primary"
                  style={{ flex: 1 }}
                  onClick={() => {
                    const tok = selectedBadge.credentialToken;
                    const rId = selectedBadge.destinationRoomId;
                    setSelectedBadge(null);
                    onSendToScanner(tok, rId);
                  }}
                >
                  <QrCode size={15} /> Test in Gate Scanner
                </button>
              )}
              <button type="button" className="btn" onClick={() => window.print()}>
                <Printer size={15} /> Print
              </button>
              <button type="button" className="btn" onClick={() => setSelectedBadge(null)}>
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

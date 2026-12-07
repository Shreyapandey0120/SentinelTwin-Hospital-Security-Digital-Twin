import React, { useEffect, useState } from 'react';
import { AlertTriangle, CheckCircle2, Clock, ShieldCheck } from 'lucide-react';
import { api } from '../api/client';

export default function IncidentsPanel({ incidents, userRole, onRefresh }) {
  const canAct = userRole === 'ADMIN' || userRole === 'SECURITY_OFFICER';
  const [statusFilter, setStatusFilter] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [selectedId, setSelectedId] = useState(null);
  const [detail, setDetail] = useState(null);
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState('');

  const filtered = incidents.filter((inc) => {
    if (statusFilter && inc.status !== statusFilter) return false;
    if (categoryFilter && inc.threatCategory !== categoryFilter) return false;
    return true;
  });

  useEffect(() => {
    if (filtered.length === 0) {
      if (selectedId !== null) setSelectedId(null);
      return;
    }
    if (!selectedId || !filtered.some((inc) => inc.id === selectedId)) {
      setSelectedId(filtered[0].id);
    }
  }, [filtered, selectedId]);

  useEffect(() => {
    if (!selectedId) {
      setDetail(null);
      return;
    }
    let cancelled = false;
    api
      .getIncident(selectedId)
      .then((data) => {
        if (!cancelled) setDetail(data);
      })
      .catch(() => {
        if (!cancelled) setDetail(null);
      });
    return () => {
      cancelled = true;
    };
  }, [selectedId, incidents]);

  const handleAction = async (action) => {
    if (!selectedId) return;
    setBusy(true);
    setActionError('');
    try {
      const updated =
        action === 'ack'
          ? await api.acknowledgeIncident(selectedId, note)
          : await api.resolveIncident(selectedId, note);
      setDetail(updated);
      setNote('');
      await onRefresh();
    } catch (err) {
      setActionError(err.message || 'Incident update failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
        <div>
          <h2 style={{ margin: '0 0 4px', fontSize: '1.15rem' }}>Security Incidents & Explainable ATPE</h2>
          <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
            Inspect prioritized threat factors, acknowledge active alerts, and resolve incidents to restore 3D room status.
          </p>
        </div>

        <div style={{ display: 'flex', gap: 10 }}>
          <select className="select" style={{ width: 155 }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">All Statuses</option>
            <option value="OPEN">Open</option>
            <option value="ACKNOWLEDGED">Acknowledged</option>
            <option value="RESOLVED">Resolved</option>
          </select>
          <select className="select" style={{ width: 155 }} value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
            <option value="">All Severities</option>
            <option value="CRITICAL">Critical</option>
            <option value="HIGH">High</option>
            <option value="MEDIUM">Medium</option>
            <option value="LOW">Low</option>
          </select>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'minmax(290px, 1fr) minmax(340px, 1.3fr)', gap: 16 }}>
        {/* Incident List */}
        <div className="panel" style={{ padding: 12, display: 'grid', gap: 8, maxHeight: 540, overflowY: 'auto', alignContent: 'start' }}>
          {filtered.length === 0 ? (
            <div style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)', fontSize: '0.88rem' }}>
              No incidents match the current filters.
            </div>
          ) : (
            filtered.map((inc) => (
              <button
                key={inc.id}
                type="button"
                onClick={() => setSelectedId(inc.id)}
                style={{
                  textAlign: 'left',
                  padding: 12,
                  borderRadius: 10,
                  border: `1px solid ${selectedId === inc.id ? 'var(--accent)' : 'var(--border)'}`,
                  background: selectedId === inc.id ? 'rgba(56,189,248,0.12)' : '#09111f',
                  color: 'var(--text-primary)',
                  cursor: 'pointer',
                  display: 'grid',
                  gap: 6,
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <span style={{ fontWeight: 600, fontSize: '0.88rem' }}>
                    #{inc.id} · {inc.roomName}
                  </span>
                  <span className={`badge badge-${inc.threatCategory.toLowerCase()}`}>
                    {inc.threatScore} {inc.threatCategory}
                  </span>
                </div>
                <div style={{ fontSize: '0.78rem', color: 'var(--text-secondary)' }}>
                  {inc.eventType.replace(/_/g, ' ')} {inc.personName ? `· ${inc.personName}` : ''}
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span className={`badge badge-${inc.status.toLowerCase()}`}>{inc.status}</span>
                  <span style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                    {new Date(inc.createdAt).toLocaleTimeString()}
                  </span>
                </div>
              </button>
            ))
          )}
        </div>

        {/* Incident Detail & Lifecycle */}
        <div className="panel" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 16 }}>
          {!detail ? (
            <div style={{ flex: 1, display: 'grid', placeItems: 'center', color: 'var(--text-muted)', fontSize: '0.88rem' }}>
              Select an incident to inspect ATPE scoring factors and audit timeline.
            </div>
          ) : (
            <>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12 }}>
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
                    <AlertTriangle size={18} color={detail.incident.threatCategory === 'CRITICAL' ? '#ef4444' : '#f59e0b'} />
                    <span style={{ fontWeight: 700, fontSize: '1.05rem' }}>
                      Incident #{detail.incident.id} · {detail.incident.roomName}
                    </span>
                  </div>
                  <div style={{ fontSize: '0.84rem', color: 'var(--text-secondary)' }}>{detail.incident.description}</div>
                </div>
                <span className={`badge badge-${detail.incident.status.toLowerCase()}`}>{detail.incident.status}</span>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
                <div style={{ padding: 10, borderRadius: 9, background: '#09111f', border: '1px solid var(--border)' }}>
                  <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>ATPE SCORE</div>
                  <div style={{ fontWeight: 700, fontSize: '0.96rem', marginTop: 2 }}>
                    {detail.incident.threatScore} ({detail.incident.threatCategory})
                  </div>
                </div>
                <div style={{ padding: 10, borderRadius: 9, background: '#09111f', border: '1px solid var(--border)' }}>
                  <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>SUBJECT</div>
                  <div style={{ fontWeight: 600, fontSize: '0.86rem', marginTop: 2 }}>{detail.incident.personName || 'N/A'}</div>
                </div>
                <div style={{ padding: 10, borderRadius: 9, background: '#09111f', border: '1px solid var(--border)' }}>
                  <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>ASSIGNED OFFICER</div>
                  <div style={{ fontWeight: 600, fontSize: '0.86rem', marginTop: 2 }}>{detail.incident.assignedOfficer || 'Unassigned'}</div>
                </div>
              </div>

              {/* Factor Breakdown */}
              <div style={{ display: 'grid', gap: 7 }}>
                <div style={{ fontSize: '0.74rem', fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase' }}>
                  ATPE Score Contributions
                </div>
                {detail.factors?.map((f, i) => (
                  <div key={i} style={{ fontSize: '0.78rem', display: 'flex', justifyContent: 'space-between', padding: '6px 10px', borderRadius: 8, background: '#09111f' }}>
                    <span>
                      <strong>{f.factor}</strong> <span style={{ color: 'var(--text-muted)' }}>({f.input})</span>
                    </span>
                    <span className="mono" style={{ color: 'var(--accent)' }}>+{f.contribution.toFixed(1)}</span>
                  </div>
                ))}
              </div>

              <div style={{ fontSize: '0.78rem', color: 'var(--text-secondary)', lineHeight: 1.5, background: '#09111f', padding: 10, borderRadius: 9 }}>
                {detail.explanation}
              </div>

              {/* Lifecycle Controls */}
              {detail.incident.status !== 'RESOLVED' && (
                <div style={{ display: 'grid', gap: 10, paddingTop: 10, borderTop: '1px solid var(--border)' }}>
                  <input
                    className="input"
                    placeholder="Officer response note (optional)..."
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                    disabled={!canAct}
                  />
                  <div style={{ display: 'flex', gap: 10 }}>
                    {detail.incident.status === 'OPEN' && (
                      <button type="button" className="btn btn-amber" disabled={!canAct || busy} onClick={() => handleAction('ack')}>
                        <Clock size={15} /> Acknowledge Incident
                      </button>
                    )}
                    {detail.incident.status === 'ACKNOWLEDGED' && (
                      <button type="button" className="btn btn-success" disabled={!canAct || busy} onClick={() => handleAction('resolve')}>
                        <ShieldCheck size={15} /> Resolve & Clear Room
                      </button>
                    )}
                  </div>
                  {actionError && (
                    <div style={{ padding: 10, borderRadius: 8, background: 'rgba(239,68,68,0.14)', color: '#fca5a5', fontSize: '0.82rem' }}>
                      {actionError}
                    </div>
                  )}
                </div>
              )}

              {/* Audit Timeline */}
              <div style={{ display: 'grid', gap: 8 }}>
                <div style={{ fontSize: '0.74rem', fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase' }}>
                  Audit Timeline
                </div>
                {detail.history?.map((h) => (
                  <div key={h.id} style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.78rem', color: 'var(--text-secondary)', borderLeft: '2px solid var(--accent)', paddingLeft: 10 }}>
                    <div>
                      <strong style={{ color: 'var(--text-primary)' }}>{h.toStatus}</strong> — {h.note} ({h.actorName})
                    </div>
                    <span style={{ color: 'var(--text-muted)', whiteSpace: 'nowrap', marginLeft: 8 }}>
                      {new Date(h.createdAt).toLocaleTimeString()}
                    </span>
                  </div>
                ))}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}

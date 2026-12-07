import React from 'react';
import { Bell, Check, X } from 'lucide-react';

export default function AlertsDrawer({ open, onClose, alerts, onMarkRead }) {
  if (!open) return null;

  return (
    <div className="modal-backdrop" style={{ justifyContent: 'flex-end', padding: 0 }} onClick={onClose}>
      <div
        onClick={(e) => e.stopPropagation()}
        style={{
          width: '100%',
          maxWidth: 420,
          height: '100vh',
          background: 'var(--bg-panel)',
          borderLeft: '1px solid var(--border-strong)',
          padding: 20,
          display: 'flex',
          flexDirection: 'column',
          gap: 14,
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, fontSize: '1.05rem' }}>
            <Bell size={18} color="#38bdf8" />
            Real-Time Security Alerts
          </div>
          <button type="button" className="btn" style={{ padding: '6px 9px' }} onClick={onClose}>
            <X size={16} />
          </button>
        </div>

        <div style={{ flex: 1, overflowY: 'auto', display: 'grid', gap: 10, alignContent: 'start' }}>
          {alerts.length === 0 ? (
            <div style={{ padding: 32, textAlign: 'center', color: 'var(--text-muted)', fontSize: '0.88rem' }}>
              No alerts recorded yet.
            </div>
          ) : (
            alerts.map((alert) => (
              <div
                key={alert.id}
                style={{
                  padding: 12,
                  borderRadius: 11,
                  background: alert.read ? '#09111f' : 'rgba(239, 68, 68, 0.09)',
                  border: `1px solid ${alert.read ? 'var(--border)' : 'rgba(239, 68, 68, 0.38)'}`,
                  display: 'grid',
                  gap: 6,
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span style={{ fontWeight: 600, fontSize: '0.86rem' }}>{alert.title}</span>
                  <span className={`badge badge-${alert.severity.toLowerCase()}`}>{alert.severity}</span>
                </div>
                <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', lineHeight: 1.45 }}>
                  {alert.message}
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 2 }}>
                  <span style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                    {new Date(alert.createdAt).toLocaleString()}
                  </span>
                  {!alert.read && (
                    <button
                      type="button"
                      className="btn"
                      style={{ padding: '4px 8px', fontSize: '0.72rem' }}
                      onClick={() => onMarkRead(alert.id)}
                    >
                      <Check size={12} /> Mark Read
                    </button>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}

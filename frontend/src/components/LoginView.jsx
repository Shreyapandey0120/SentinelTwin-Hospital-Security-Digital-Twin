import React, { useState } from 'react';
import { ShieldCheck, Lock, UserCheck, Eye } from 'lucide-react';
import { api, storeSession } from '../api/client';

const DEMO_ACCOUNTS = [
  {
    username: 'admin',
    password: 'Admin@123',
    role: 'ADMIN',
    label: 'System Admin',
    scope: 'Full control: visitors, access checks, incidents, simulation',
  },
  {
    username: 'officer',
    password: 'Officer@123',
    role: 'SECURITY_OFFICER',
    label: 'Security Officer',
    scope: 'QR gate checks, CCTV/YOLO events, acknowledge & resolve incidents',
  },
  {
    username: 'receptionist',
    password: 'Reception@123',
    role: 'RECEPTIONIST',
    label: 'Reception Desk',
    scope: 'Visitor registration, QR badge issuance, visit revocation',
  },
];

export default function LoginView({ onAuthenticated }) {
  const [username, setUsername] = useState('officer');
  const [password, setPassword] = useState('Officer@123');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      const result = await api.login(username, password);
      storeSession(result);
      onAuthenticated({
        username: result.username,
        fullName: result.fullName,
        role: result.role,
      });
    } catch (err) {
      setError(err.message || 'Authentication failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'grid',
        placeItems: 'center',
        padding: 24,
      }}
    >
      <div
        className="panel"
        style={{
          width: '100%',
          maxWidth: 920,
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(310px, 1fr))',
          overflow: 'hidden',
        }}
      >
        {/* Left Hero Column */}
        <div
          style={{
            padding: 32,
            background: 'linear-gradient(155deg, rgba(14,165,233,0.18), rgba(16,185,129,0.06))',
            borderRight: '1px solid var(--border)',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'space-between',
            gap: 24,
          }}
        >
          <div>
            <div style={{ display: 'inline-flex', alignItems: 'center', gap: 10, marginBottom: 18 }}>
              <div
                style={{
                  width: 40,
                  height: 40,
                  borderRadius: 11,
                  background: 'linear-gradient(135deg, #0ea5e9, #10b981)',
                  display: 'grid',
                  placeItems: 'center',
                }}
              >
                <ShieldCheck size={22} color="#fff" />
              </div>
              <div>
                <div style={{ fontSize: '1.25rem', fontWeight: 700, letterSpacing: '-0.02em' }}>SentinelTwin</div>
                <div style={{ fontSize: '0.76rem', color: 'var(--accent)' }}>Hospital Security Digital Twin</div>
              </div>
            </div>

            <h1 style={{ fontSize: '1.55rem', lineHeight: 1.25, margin: '0 0 12px' }}>
              Intelligent Clinical Access & Real-Time 3D Threat Monitoring
            </h1>
            <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', lineHeight: 1.55, margin: 0 }}>
              Monitor Northbridge General Hospital in 3D, issue QR visitor credentials, enforce zone-level
              permissions, and respond to explainable ATPE & YOLO/OpenCV security alerts in real time.
            </p>
          </div>

          <div style={{ display: 'grid', gap: 10 }}>
            <div style={{ fontSize: '0.74rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase' }}>
              Quick Role-Based Sign-In Profiles
            </div>
            {DEMO_ACCOUNTS.map((acc) => (
              <button
                key={acc.username}
                type="button"
                onClick={() => {
                  setUsername(acc.username);
                  setPassword(acc.password);
                  setError('');
                }}
                style={{
                  textAlign: 'left',
                  padding: '10px 12px',
                  borderRadius: 10,
                  border: `1px solid ${username === acc.username ? 'var(--accent)' : 'var(--border)'}`,
                  background: username === acc.username ? 'rgba(56, 189, 248, 0.12)' : 'rgba(7, 13, 23, 0.55)',
                  color: 'var(--text-primary)',
                  cursor: 'pointer',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 4 }}>
                  <span style={{ fontWeight: 600, fontSize: '0.86rem' }}>{acc.label}</span>
                  <span className="badge badge-info">{acc.role}</span>
                </div>
                <div style={{ fontSize: '0.76rem', color: 'var(--text-secondary)' }}>{acc.scope}</div>
              </button>
            ))}
          </div>
        </div>

        {/* Right Form Column */}
        <form onSubmit={handleSubmit} style={{ padding: 32, display: 'flex', flexDirection: 'column', justifyContent: 'center', gap: 18 }}>
          <div>
            <h2 style={{ margin: '0 0 6px', fontSize: '1.25rem' }}>Operator Sign In</h2>
            <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.85rem' }}>
              Authenticate with your JWT hospital security role.
            </p>
          </div>

          {error && (
            <div
              style={{
                padding: '10px 12px',
                borderRadius: 9,
                background: 'rgba(239, 68, 68, 0.14)',
                border: '1px solid rgba(239, 68, 68, 0.38)',
                color: '#fca5a5',
                fontSize: '0.85rem',
              }}
            >
              {error}
            </div>
          )}

          <div>
            <label className="label" htmlFor="login-username">Username</label>
            <div style={{ position: 'relative' }}>
              <input
                id="login-username"
                className="input"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="admin / officer / receptionist"
                required
              />
            </div>
          </div>

          <div>
            <label className="label" htmlFor="login-password">Password</label>
            <input
              id="login-password"
              type="password"
              className="input"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
              required
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={loading} style={{ width: '100%', padding: '11px 16px' }}>
            <Lock size={16} />
            {loading ? 'Authenticating...' : 'Sign In to SentinelTwin'}
          </button>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, paddingTop: 6, borderTop: '1px solid var(--border)' }}>
            <div style={{ fontSize: '0.76rem', color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 6 }}>
              <UserCheck size={14} color="#10b981" />
              Demo Authorized: Rahul
            </div>
            <div style={{ fontSize: '0.76rem', color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 6 }}>
              <Eye size={14} color="#f59e0b" />
              Demo Denied: Shyam
            </div>
          </div>
        </form>
      </div>
    </div>
  );
}

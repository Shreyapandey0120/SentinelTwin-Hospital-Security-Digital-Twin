const TOKEN_KEY = 'sentineltwin_token';
const USER_KEY = 'sentineltwin_user';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser() {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function storeSession(loginResponse) {
  localStorage.setItem(TOKEN_KEY, loginResponse.token);
  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      username: loginResponse.username,
      fullName: loginResponse.fullName,
      role: loginResponse.role,
    })
  );
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

async function request(path, options = {}) {
  const token = getStoredToken();
  const headers = {
    ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
    ...(options.headers || {}),
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(path, {
    ...options,
    headers,
  });

  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const err = await response.json();
      if (err?.message) {
        message = err.message;
      }
      if (err?.fields) {
        const details = Object.entries(err.fields)
          .map(([k, v]) => `${k}: ${v}`)
          .join(', ');
        if (details) message = `${message} (${details})`;
      }
    } catch {
      // ignore non-json body
    }
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }

  if (response.status === 204) return null;
  return response.json();
}

export const api = {
  health: () => request('/api/health'),
  login: (username, password) =>
    request('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }),
  me: () => request('/api/auth/me'),
  getHospital: () => request('/api/hospital'),
  getRooms: () => request('/api/rooms'),
  getRoom: (id) => request(`/api/rooms/${id}`),
  getDashboard: () => request('/api/dashboard'),

  listVisits: (status) => {
    const query = status ? `?status=${encodeURIComponent(status)}` : '';
    return request(`/api/visits${query}`);
  },
  registerVisit: (payload) =>
    request('/api/visits', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  revokeVisit: (id) =>
    request(`/api/visits/${id}/revoke`, {
      method: 'POST',
    }),

  checkAccess: (payload) =>
    request('/api/access/check', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  listEvents: () => request('/api/events'),
  simulateEvent: (payload) =>
    request('/api/events/simulate', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  ingestVision: (payload) =>
    request('/api/vision/ingest', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  triggerSensor: (sensorId, reading) =>
    request(`/api/sensors/${sensorId}/trigger`, {
      method: 'POST',
      body: JSON.stringify(reading ? { reading } : {}),
    }),

  listIncidents: (status, category) => {
    const params = new URLSearchParams();
    if (status) params.set('status', status);
    if (category) params.set('category', category);
    const qs = params.toString();
    return request(`/api/incidents${qs ? `?${qs}` : ''}`);
  },
  getIncident: (id) => request(`/api/incidents/${id}`),
  acknowledgeIncident: (id, note) =>
    request(`/api/incidents/${id}/acknowledge`, {
      method: 'POST',
      body: JSON.stringify({ note }),
    }),
  resolveIncident: (id, note) =>
    request(`/api/incidents/${id}/resolve`, {
      method: 'POST',
      body: JSON.stringify({ note }),
    }),

  listAlerts: () => request('/api/alerts'),
  markAlertRead: (id) =>
    request(`/api/alerts/${id}/read`, {
      method: 'POST',
    }),

  // Vision service proxied via /vision -> localhost:8001
  visionHealth: () => request('/vision/health'),
  visionAnalyze: (formData) =>
    request('/vision/analyze', {
      method: 'POST',
      body: formData,
    }),
  visionSampleFrame: (scenario) =>
    request(`/vision/sample-frame?scenario=${encodeURIComponent(scenario)}`, {
      method: 'POST',
    }),
};

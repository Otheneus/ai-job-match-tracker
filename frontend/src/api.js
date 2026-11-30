// Tiny fetch wrapper. Errors from the API are RFC 9457 ProblemDetail JSON.
async function request(method, path, body) {
  const res = await fetch(path, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    const msg = data?.detail || data?.title || `HTTP ${res.status}`;
    throw new Error(msg);
  }
  return data;
}

export const api = {
  llm: () => request('GET', '/api/llm'),
  analyze: (jobText, cvText) => request('POST', '/api/analyses', { jobText, cvText }),
  analyses: () => request('GET', '/api/analyses'),
  analysis: (id) => request('GET', `/api/analyses/${id}`),
  deleteAnalysis: (id) => request('DELETE', `/api/analyses/${id}`),

  applications: (status) => request('GET', '/api/applications' + (status ? `?status=${status}` : '')),
  application: (id) => request('GET', `/api/applications/${id}`),
  stats: () => request('GET', '/api/applications/stats'),
  createApplication: (body) => request('POST', '/api/applications', body),
  updateApplication: (id, body) => request('PUT', `/api/applications/${id}`, body),
  changeStatus: (id, status, note) => request('PATCH', `/api/applications/${id}/status`, { status, note }),
  deleteApplication: (id) => request('DELETE', `/api/applications/${id}`),
};

export const STATUSES = ['APPLIED', 'TEST', 'INTERVIEW', 'OFFER', 'REJECTED'];

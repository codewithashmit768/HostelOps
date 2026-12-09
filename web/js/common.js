/* Shared helpers for the login page and the dashboard. */

class ApiError extends Error {
  constructor(message, field, status) {
    super(message);
    this.field = field;
    this.status = status;
  }
}

/** Calls the Java backend. GET when data is omitted, POST (form encoded) otherwise. */
async function api(path, data) {
  const options = data === undefined ? {} : {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams(data),
  };
  let res;
  try {
    res = await fetch('/api' + path, options);
  } catch (e) {
    throw new ApiError('Cannot reach the server. Is the Java app running?', null, 0);
  }
  const json = await res.json().catch(() => ({ ok: false, error: 'Bad response from server' }));
  if (!json.ok) {
    if (res.status === 401 && !path.startsWith('/login') && location.pathname !== '/' && !location.pathname.endsWith('index.html')) {
      location.href = '/';
    }
    throw new ApiError(json.error || 'Request failed', json.field, res.status);
  }
  return json.data;
}

/** Escape text before putting it in innerHTML (prevents HTML injection). */
function esc(value) {
  return String(value ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

const ICONS = {
  home: '<path d="M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>',
  alert: '<path d="M12 9v4M12 17h.01"/><path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  plusCircle: '<circle cx="12" cy="12" r="9"/><path d="M12 8v8M8 12h8"/>',
  minusCircle: '<circle cx="12" cy="12" r="9"/><path d="M8 12h8"/>',
  shirt: '<path d="M20.4 6.6 16 4a4 4 0 0 1-8 0L3.6 6.6a1 1 0 0 0-.4 1.3l1.6 3a1 1 0 0 0 1.2.5L8 11v9a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1v-9l2 .4a1 1 0 0 0 1.2-.5l1.6-3a1 1 0 0 0-.4-1.3z"/>',
  megaphone: '<path d="m3 11 18-5v12L3 14v-3z"/><path d="M11.6 16.8a3 3 0 1 1-5.8-1.6"/>',
  users: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8"/>',
  chart: '<path d="M3 3v18h18"/><path d="M7 15v2M11 11v6M15 7v10M19 12v5"/>',
  bell: '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.9 1.9 0 0 0 3.4 0"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>',
  wrench: '<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.8-3.8a6 6 0 0 1-7.9 7.9l-6.9 6.9a2.1 2.1 0 0 1-3-3l6.9-6.9a6 6 0 0 1 7.9-7.9z"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  checkCircle: '<circle cx="12" cy="12" r="9"/><path d="m8 12 3 3 5-6"/>',
  x: '<path d="M18 6 6 18M6 6l12 12"/>',
  menu: '<path d="M4 6h16M4 12h16M4 18h16"/>',
  flame: '<path d="M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.4-.5-2-1-3-1.1-2.1-.2-4 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.2.4-2.3 1-3.3.3 1.7 1.5 2.8 2.5 2.8z"/>',
  star: '<path d="m12 2 3.1 6.3 6.9 1-5 4.9 1.2 6.8L12 17.8 5.8 21l1.2-6.8-5-4.9 6.9-1z"/>',
  download: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3"/>',
  inbox: '<path d="M22 12h-6l-2 3h-4l-2-3H2"/><path d="M5.5 5.1 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.5-6.9A2 2 0 0 0 16.8 4H7.2a2 2 0 0 0-1.7 1.1z"/>',
  chevL: '<path d="m15 18-6-6 6-6"/>',
  chevR: '<path d="m9 18 6-6-6-6"/>',
  droplet: '<path d="M12 2.7s-6 6.6-6 11.3a6 6 0 0 0 12 0C18 9.3 12 2.7 12 2.7z"/>',
  zap: '<path d="M13 2 3 14h9l-1 8 10-12h-9z"/>',
  sparkle: '<path d="M12 3v4M12 17v4M3 12h4M17 12h4M5.6 5.6l2.8 2.8M15.6 15.6l2.8 2.8M5.6 18.4l2.8-2.8M15.6 8.4l2.8-2.8"/>',
  wifi: '<path d="M5 12.6a10 10 0 0 1 14 0M8.5 16.1a5 5 0 0 1 7 0M2 8.8a15 15 0 0 1 20 0M12 20h.01"/>',
  chair: '<path d="M6 19v2M18 19v2M5 11h14v4H5zM7 11V5a2 2 0 0 1 2-2h6a2 2 0 0 1 2 2v6M5 15v4h14v-4"/>',
  utensils: '<path d="M3 2v7a2 2 0 0 0 2 2h2a2 2 0 0 0 2-2V2M6 11v11M21 15V2a5 5 0 0 0-5 5v6a2 2 0 0 0 2 2h3zm0 0v7"/>',
  dots: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  building: '<path d="M4 21V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v16M16 9h2a2 2 0 0 1 2 2v10M8 7h4M8 11h4M8 15h4M2 21h20"/>',
  trash: '<path d="M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>',
  pin: '<path d="M12 17v5M5 17h14l-1.7-2.6a2 2 0 0 1-.3-1.1V6a2 2 0 0 0-2-2H9a2 2 0 0 0-2 2v7.3a2 2 0 0 1-.3 1.1z"/>',
  refresh: '<path d="M21 12a9 9 0 0 1-15.5 6.2L3 16M3 12a9 9 0 0 1 15.5-6.2L21 8M21 3v5h-5M3 21v-5h5"/>',
};

function icon(name, cls = '') {
  return `<svg class="i ${cls}" viewBox="0 0 24 24" aria-hidden="true">${ICONS[name] || ''}</svg>`;
}

const CATEGORY_ICON = {
  PLUMBING: 'droplet', ELECTRICAL: 'zap', CLEANING: 'sparkle', WATER_SUPPLY: 'droplet',
  INTERNET: 'wifi', FURNITURE: 'chair', MESS: 'utensils', OTHER: 'dots',
};

function toast(message, type = '') {
  let box = document.querySelector('.toasts');
  if (!box) {
    box = document.createElement('div');
    box.className = 'toasts';
    document.body.appendChild(box);
  }
  const t = document.createElement('div');
  t.className = 'toast ' + type;
  t.innerHTML = icon(type === 'error' ? 'alert' : 'checkCircle') + `<span>${esc(message)}</span>`;
  box.appendChild(t);
  setTimeout(() => t.remove(), 4200);
}

/** Shows a server validation error next to the right input (matched by data-field). */
function showFormError(form, err) {
  form.querySelectorAll('.invalid').forEach(el => el.classList.remove('invalid'));
  const box = form.querySelector('.form-error');
  if (box) {
    box.textContent = err.message;
    box.classList.remove('hidden');
  } else {
    toast(err.message, 'error');
  }
  if (err.field) {
    const input = form.querySelector(`[data-field="${err.field}"]`);
    if (input) {
      input.classList.add('invalid');
      input.focus();
    }
  }
}

function clearFormError(form) {
  form.querySelectorAll('.invalid').forEach(el => el.classList.remove('invalid'));
  const box = form.querySelector('.form-error');
  if (box) box.classList.add('hidden');
}

function formData(form) {
  return Object.fromEntries(new FormData(form).entries());
}

/* ----- dates ----- */
function parseDate(s) { return s ? new Date(s) : null; }

function timeAgo(s) {
  const d = parseDate(s);
  if (!d) return '';
  const sec = Math.round((Date.now() - d.getTime()) / 1000);
  if (sec < 0) {
    const ahead = -sec;
    if (ahead < 3600) return 'in ' + Math.max(1, Math.round(ahead / 60)) + ' min';
    if (ahead < 86400) return 'in ' + Math.round(ahead / 3600) + ' h';
    return 'in ' + Math.round(ahead / 86400) + ' days';
  }
  if (sec < 60) return 'just now';
  if (sec < 3600) return Math.round(sec / 60) + ' min ago';
  if (sec < 86400) return Math.round(sec / 3600) + ' h ago';
  if (sec < 86400 * 2) return 'yesterday';
  if (sec < 86400 * 7) return Math.round(sec / 86400) + ' days ago';
  return fmtDate(s);
}

function fmtDate(s) {
  const d = parseDate(s);
  return d ? d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '';
}

function fmtDateTime(s) {
  const d = parseDate(s);
  return d ? d.toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }) : '';
}

function isoDate(d) {
  const z = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}`;
}

function label(value) {
  return String(value ?? '').replace(/_/g, ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase());
}

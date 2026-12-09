/* =====================================================================
   HostelOps dashboard (single page app). One file, three roles:
   STUDENT, WARDEN and STAFF each get their own menu and screens.
   All data comes from the Java backend through api() in common.js.
   ===================================================================== */

const state = { me: null, meta: null, staff: null, laundryDate: new Date() };
const $view = document.getElementById('view');

const NAV = {
  STUDENT: [
    ['dashboard', 'home', 'Dashboard'],
    ['raise', 'plusCircle', 'Raise complaint'],
    ['complaints', 'list', 'My complaints'],
    ['laundry', 'shirt', 'Laundry booking'],
    ['announcements', 'megaphone', 'Announcements'],
  ],
  WARDEN: [
    ['dashboard', 'home', 'Dashboard'],
    ['complaints', 'wrench', 'Complaints'],
    ['queue', 'flame', 'Priority queue'],
    ['laundry', 'shirt', 'Laundry'],
    ['announcements', 'megaphone', 'Announcements'],
    ['staff', 'users', 'Staff'],
    ['reports', 'chart', 'Reports'],
  ],
  STAFF: [
    ['dashboard', 'home', 'Dashboard'],
    ['tasks', 'wrench', 'My tasks'],
    ['announcements', 'megaphone', 'Announcements'],
  ],
};

// mirrors ComplaintStatus.canMoveTo() in Java
const TRANSITIONS = {
  OPEN: ['ASSIGNED', 'REJECTED'],
  ASSIGNED: ['IN_PROGRESS', 'ASSIGNED', 'REJECTED'],
  IN_PROGRESS: ['RESOLVED', 'ASSIGNED'],
  RESOLVED: ['CLOSED', 'IN_PROGRESS'],
  CLOSED: [], REJECTED: [],
};

const STATUS_ORDER = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REJECTED'];
const STATUS_COLORS = { OPEN: '#2f6fde', ASSIGNED: '#e0a030', IN_PROGRESS: '#6d4aff', RESOLVED: '#3cb878', CLOSED: '#1f7a4f', REJECTED: '#d64545' };

// =====================================================================  boot

(async function init() {
  document.getElementById('logoMark').innerHTML = icon('building');
  document.getElementById('bellBtn').innerHTML = icon('bell');
  document.getElementById('menuBtn').innerHTML = icon('menu');
  document.getElementById('searchIcon').innerHTML = icon('search');
  document.getElementById('logoutBtn').innerHTML = icon('logout') + 'Log out';
  try {
    [state.me, state.meta] = await Promise.all([api('/me'), api('/meta')]);
  } catch (e) {
    location.href = '/';
    return;
  }
  const me = state.me;
  document.getElementById('meAvatar').textContent = me.initials;
  document.getElementById('topAvatar').textContent = me.initials;
  document.getElementById('topAvatar').title = me.name;
  document.getElementById('meName').textContent = me.name;
  document.getElementById('meSub').textContent = me.subtitle;
  document.getElementById('storageTag').textContent = 'Storage: ' + me.storage;
  document.getElementById('nav').innerHTML =
    `<div class="nav-label">${esc(me.roleLabel)}</div>` +
    NAV[me.role].map(([key, ic, text]) => `<a href="#/${key}" data-page="${key}">${icon(ic)}<span>${text}</span></a>`).join('');

  document.getElementById('logoutBtn').onclick = async () => {
    await api('/logout', {});
    location.href = '/';
  };
  document.getElementById('menuBtn').onclick = () => document.getElementById('sidebar').classList.toggle('open');
  document.getElementById('searchInput').addEventListener('keydown', e => {
    if (e.key === 'Enter') {
      const page = me.role === 'STAFF' ? 'tasks' : 'complaints';
      location.hash = `#/${page}?q=${encodeURIComponent(e.target.value.trim())}`;
    }
  });
  setupNotifications();
  window.addEventListener('hashchange', route);
  route();
})();

// =====================================================================  routing

function parseHash() {
  const raw = location.hash.replace(/^#\/?/, '') || 'dashboard';
  const [page, qs] = raw.split('?');
  return { page, params: Object.fromEntries(new URLSearchParams(qs || '')) };
}

async function route() {
  const { page, params } = parseHash();
  const nav = NAV[state.me.role];
  const entry = nav.find(n => n[0] === page) || nav[0];
  document.querySelectorAll('#nav a').forEach(a => a.classList.toggle('active', a.dataset.page === entry[0]));
  document.getElementById('crumb').innerHTML = `${icon(entry[1])}<b>${entry[2]}</b>`;
  document.getElementById('sidebar').classList.remove('open');
  $view.innerHTML = '<div class="loading"><div class="spinner"></div></div>';
  const fn = VIEWS[state.me.role][entry[0]];
  try {
    await fn(params);
  } catch (err) {
    $view.innerHTML = `<div class="card empty">${icon('alert')}<p>${esc(err.message)}</p></div>`;
  }
}

function reload() { route(); }

// =====================================================================  shared UI pieces

function pageHead(title, subtitle, actions = '') {
  return `<div class="page-head"><div><h1>${esc(title)}</h1>${subtitle ? `<p>${esc(subtitle)}</p>` : ''}</div>
          <div class="row" style="flex:0 0 auto;gap:10px">${actions}</div></div>`;
}

function stat(labelText, value, ic, color, opts = {}) {
  const cls = ['stat', opts.link ? 'link' : '', opts.active ? 'active' : ''].join(' ');
  const click = opts.link ? `onclick="location.hash='${opts.link}'"` : '';
  return `<div class="${cls}" ${click}>
      <div class="ico ${color}">${icon(ic)}</div>
      <div class="label">${esc(labelText)}</div>
      <div class="value">${esc(value)}</div>
      ${opts.hint ? `<div class="hint">${esc(opts.hint)}</div>` : ''}
    </div>`;
}

function pill(value, text) {
  return `<span class="pill ${esc(value)}">${esc(text || label(value))}</span>`;
}

function emptyBox(text, ic = 'inbox') {
  return `<div class="empty">${icon(ic)}<div>${esc(text)}</div></div>`;
}

function complaintItem(c) {
  return `<div class="item ${c.escalated && ['OPEN', 'ASSIGNED', 'IN_PROGRESS'].includes(c.status) ? 'escalated' : ''}" data-id="${c.id}">
      <div style="min-width:0">
        <span class="tagline">${esc(c.categoryLabel)}</span>
        <h4>${esc(c.title)}</h4>
        <div class="meta">#${c.id} &middot; Room ${esc(c.roomNo)} &middot; ${timeAgo(c.createdAt)}
          ${c.assignedToName ? ' &middot; ' + esc(c.assignedToName) : ''}</div>
      </div>
      <div class="right">
        ${pill(c.status)}
        <div>${c.escalated ? '<span class="pill esc">Escalated</span> ' : ''}${pill(c.priority)}</div>
      </div>
    </div>`;
}

function bindItems(root) {
  root.querySelectorAll('.item[data-id], tr[data-id]').forEach(el =>
    el.addEventListener('click', e => {
      if (e.target.closest('button, select, a')) return;
      openComplaint(+el.dataset.id);
    }));
}

function announcementsHtml(list, canDelete = false) {
  if (!list.length) return emptyBox('No announcements yet', 'megaphone');
  return list.map(a => `<div class="ann">
      <span class="ann-type ${esc(a.type)}">${esc(label(a.type))}</span>
      ${a.pinned ? `<span class="pill tag">${icon('pin')} Pinned</span>` : ''}
      <h4>${esc(a.title)}</h4>
      <p>${esc(a.message)}</p>
      <div class="foot"><span>${esc(a.postedByName || '')} &middot; ${timeAgo(a.createdAt)}</span>
        ${canDelete ? `<button class="btn danger sm" data-del="${a.id}">${icon('trash')}Delete</button>` : ''}</div>
    </div>`).join('');
}

function filterChips(counts, active, base) {
  const keys = ['ALL', ...STATUS_ORDER];
  return `<div class="chips">${keys.map(k => {
    const n = k === 'ALL' ? Object.values(counts).reduce((a, b) => a + b, 0) : (counts[k] || 0);
    if (k !== 'ALL' && !n && k === 'REJECTED') return '';
    const href = k === 'ALL' ? `#/${base}` : `#/${base}?status=${k}`;
    return `<a class="chip ${active === k ? 'active' : ''}" href="${href}">${k === 'ALL' ? 'All' : label(k)}<span class="n">${n}</span></a>`;
  }).join('')}</div>`;
}

function countBy(list, key) {
  return list.reduce((m, x) => (m[x[key]] = (m[x[key]] || 0) + 1, m), {});
}

// ----- drawer / modal -----

function openDrawer(html) {
  closeOverlays();
  const overlay = document.createElement('div');
  overlay.className = 'overlay';
  overlay.onclick = closeOverlays;
  const drawer = document.createElement('aside');
  drawer.className = 'drawer';
  drawer.innerHTML = html;
  document.body.append(overlay, drawer);
  drawer.querySelectorAll('[data-close]').forEach(b => b.onclick = closeOverlays);
  return drawer;
}

function openModal(html) {
  closeOverlays();
  const overlay = document.createElement('div');
  overlay.className = 'overlay';
  overlay.onclick = closeOverlays;
  const modal = document.createElement('div');
  modal.className = 'modal';
  modal.innerHTML = html;
  document.body.append(overlay, modal);
  modal.querySelectorAll('[data-close]').forEach(b => b.onclick = closeOverlays);
  return modal;
}

function closeOverlays() {
  document.querySelectorAll('.overlay, .drawer, .modal').forEach(el => el.remove());
}
document.addEventListener('keydown', e => { if (e.key === 'Escape') closeOverlays(); });

/** Runs an API action, shows a toast, reloads the page. Returns true on success. */
async function act(promise, success) {
  try {
    await promise;
    toast(success, 'success');
    refreshBell();
    return true;
  } catch (err) {
    toast(err.message, 'error');
    return false;
  }
}

// =====================================================================  notifications

function setupNotifications() {
  const bell = document.getElementById('bellBtn');
  const box = document.getElementById('notifBox');
  bell.onclick = async e => {
    e.stopPropagation();
    if (!box.classList.contains('hidden')) {
      box.classList.add('hidden');
      return;
    }
    const data = await api('/notifications');
    box.innerHTML = `<header><b>Notifications</b>
        <button class="btn soft sm" id="markRead">Mark all read</button></header>
        <div class="list">${data.items.length ? data.items.map(n =>
          `<div class="notif ${n.read ? '' : 'unread'}">${esc(n.message)}<time>${timeAgo(n.createdAt)}</time></div>`).join('')
          : emptyBox('You are all caught up', 'bell')}</div>`;
    box.classList.remove('hidden');
    document.getElementById('markRead').onclick = async ev => {
      ev.stopPropagation();
      await api('/notifications/read', {});
      box.querySelectorAll('.notif').forEach(n => n.classList.remove('unread'));
      refreshBell();
    };
  };
  box.onclick = e => e.stopPropagation();
  document.addEventListener('click', () => box.classList.add('hidden'));
  refreshBell();
  setInterval(refreshBell, 20000);
}

async function refreshBell() {
  try {
    const data = await api('/notifications');
    const bell = document.getElementById('bellBtn');
    bell.querySelector('.badge-dot')?.remove();
    if (data.unread > 0) {
      bell.insertAdjacentHTML('beforeend', `<span class="badge-dot">${data.unread > 9 ? '9+' : data.unread}</span>`);
    }
  } catch (e) { /* ignore */ }
}

// =====================================================================  complaint drawer (all roles)

async function openComplaint(id) {
  const { complaint: c, history, suggestedStaff } = await api('/complaints/' + id);
  const role = state.me.role;
  const active = ['OPEN', 'ASSIGNED', 'IN_PROGRESS'].includes(c.status);

  const timeline = history.map(h => `<div class="tl ${h.updatedByName === 'System' ? 'sys' : ''}">
      <div class="t">${fmtDateTime(h.createdAt)} &middot; ${esc(h.updatedByName)}</div>
      <p>${pill(h.status)} ${esc(h.note || '')}</p></div>`).join('');

  let actions = '';
  if (role === 'STUDENT' && c.status === 'RESOLVED') {
    actions = `
      <div class="section-title">Was it fixed? Rate the work</div>
      <form id="rateForm">
        <div class="stars" id="stars">${[1, 2, 3, 4, 5].map(n => `<button type="button" data-v="${n}">&#9733;</button>`).join('')}</div>
        <input type="hidden" name="rating" data-field="rating">
        <div class="field" style="margin-top:10px"><textarea class="input" name="comment" placeholder="Optional comment" style="min-height:64px"></textarea></div>
        <div class="row"><button class="btn success" type="submit">${icon('check')}Close complaint</button>
          <button class="btn danger" type="button" id="reopenBtn">Not fixed - reopen</button></div>
      </form>`;
  } else if (role === 'WARDEN' && active) {
    const staff = state.staff || (state.staff = await api('/staff'));
    const statusOptions = (TRANSITIONS[c.status] || []).filter(s => s !== 'ASSIGNED');
    actions = `
      <div class="section-title">Assign maintenance staff</div>
      ${suggestedStaff ? `<div class="suggest">${icon('sparkle')} Suggested: <b>${esc(suggestedStaff.name)}</b> (same specialisation, lowest workload)</div>` : ''}
      <div class="row">
        <select class="input" id="staffSel">${!c.assignedTo && !suggestedStaff ? '<option value="">Choose staff member...</option>' : ''}${staff.map(s => `<option value="${s.id}" ${(c.assignedTo ? c.assignedTo === s.id : suggestedStaff && suggestedStaff.id === s.id) ? 'selected' : ''}>
          ${esc(s.name)} - ${esc(s.specializationLabel)} (${s.active} active)</option>`).join('')}</select>
        <button class="btn" id="assignBtn" style="flex:0 0 auto">${c.assignedTo ? 'Reassign' : 'Assign'}</button>
      </div>
      <div class="section-title">Priority</div>
      <div class="row">
        <select class="input" id="prioSel">${state.meta.priorities.map(p => `<option value="${p.value}" ${p.value === c.priority ? 'selected' : ''}>${label(p.value)} (SLA ${p.slaHours}h)</option>`).join('')}</select>
        <button class="btn soft" id="prioBtn" style="flex:0 0 auto">Update</button>
      </div>
      ${statusOptions.length ? `<div class="section-title">Change status</div>
      <div class="row">
        <select class="input" id="statusSel">${statusOptions.map(s => `<option value="${s}">${label(s)}</option>`).join('')}</select>
        <input class="input" id="statusNote" placeholder="Note (required to reject)">
        <button class="btn soft" id="statusBtn" style="flex:0 0 auto">Apply</button>
      </div>` : ''}`;
  } else if (role === 'WARDEN' && c.status === 'RESOLVED') {
    actions = `<div class="section-title">Waiting for student feedback</div>
      <div class="row"><button class="btn soft" id="wClose">Close now</button>
      <button class="btn danger" id="wReopen">Reopen</button></div>`;
  } else if (role === 'STAFF' && c.status === 'ASSIGNED') {
    actions = `<div class="section-title">Your action</div>
      <button class="btn" id="startBtn">${icon('wrench')}Accept &amp; start work</button>`;
  } else if (role === 'STAFF' && c.status === 'IN_PROGRESS') {
    actions = `<div class="section-title">Finish the task</div>
      <form id="resolveForm">
        <div class="field"><textarea class="input" name="note" data-field="resolution remarks" placeholder="What did you fix? (required)"></textarea></div>
        <button class="btn success" type="submit">${icon('check')}Mark resolved</button>
      </form>`;
  }

  const drawer = openDrawer(`
    <header>
      <div>
        <div class="muted small">Complaint #${c.id} &middot; ${esc(c.categoryLabel)}</div>
        <h3 style="margin:4px 0 8px">${esc(c.title)}</h3>
        ${pill(c.status)} ${pill(c.priority)} ${c.escalated ? '<span class="pill esc">Escalated</span>' : ''}
        ${c.overdue ? '<span class="pill URGENT">Overdue</span>' : ''}
      </div>
      <button class="icon-btn" data-close>${icon('x')}</button>
    </header>
    <div class="body">
      <div class="kv">
        <div><span>Room</span><b>${esc(c.roomNo)}</b></div>
        <div><span>Raised by</span><b>${esc(c.studentName)}</b></div>
        <div><span>Assigned to</span><b>${esc(c.assignedToName || 'Not assigned yet')}</b></div>
        <div><span>Raised</span><b>${fmtDateTime(c.createdAt)}</b></div>
        <div><span>${active ? 'Due by (SLA)' : 'Resolved'}</span><b>${active ? fmtDateTime(c.dueAt) : (c.resolvedAt ? fmtDateTime(c.resolvedAt) : '-')}</b></div>
        <div><span>Rating</span><b>${c.rating ? '&#9733;'.repeat(c.rating) + ` (${c.rating}/5)` : '-'}</b></div>
      </div>
      <div class="desc">${esc(c.description)}</div>
      ${c.remarks ? `<div class="section-title">Staff remarks</div><div class="desc">${esc(c.remarks)}</div>` : ''}
      ${c.feedback ? `<div class="section-title">Student feedback</div><div class="desc">${esc(c.feedback)}</div>` : ''}
      ${actions}
      <div class="section-title">History</div>
      <div class="timeline">${timeline}</div>
    </div>`);

  const after = async ok => { if (ok) { closeOverlays(); state.staff = null; reload(); } };
  const $ = sel => drawer.querySelector(sel);

  // student: rating
  if ($('#rateForm')) {
    let rating = 0;
    drawer.querySelectorAll('#stars button').forEach(b => b.onclick = () => {
      rating = +b.dataset.v;
      $('[name=rating]').value = rating;
      drawer.querySelectorAll('#stars button').forEach(x => x.classList.toggle('on', +x.dataset.v <= rating));
    });
    $('#rateForm').onsubmit = async e => {
      e.preventDefault();
      if (!rating) return toast('Tap a star to rate first', 'error');
      after(await act(api(`/complaints/${c.id}/feedback`, { rating, comment: e.target.comment.value }), 'Thanks! Complaint closed.'));
    };
    $('#reopenBtn').onclick = () => {
      const m = openModal(`<h3>Reopen complaint #${c.id}</h3><p class="muted small">Tell staff what is still wrong.</p>
        <form id="rf"><div class="field"><textarea class="input" name="reason" required minlength="5"></textarea></div>
        <div class="actions"><button type="button" class="btn ghost" data-close>Cancel</button><button class="btn danger">Reopen</button></div></form>`);
      m.querySelector('#rf').onsubmit = async e => {
        e.preventDefault();
        after(await act(api(`/complaints/${c.id}/reopen`, { reason: e.target.reason.value }), 'Complaint reopened'));
      };
    };
  }
  // warden
  if ($('#assignBtn')) $('#assignBtn').onclick = async () =>
    !$('#staffSel').value ? toast('Choose a staff member first', 'error') : after(await act(api(`/complaints/${c.id}/assign`, { staffId: $('#staffSel').value }), 'Staff assigned and notified'));
  if ($('#prioBtn')) $('#prioBtn').onclick = async () =>
    after(await act(api(`/complaints/${c.id}/priority`, { priority: $('#prioSel').value }), 'Priority updated'));
  if ($('#statusBtn')) $('#statusBtn').onclick = async () =>
    after(await act(api(`/complaints/${c.id}/status`, { status: $('#statusSel').value, note: $('#statusNote').value }), 'Status updated'));
  if ($('#wClose')) $('#wClose').onclick = async () =>
    after(await act(api(`/complaints/${c.id}/status`, { status: 'CLOSED', note: 'Closed by warden' }), 'Complaint closed'));
  if ($('#wReopen')) $('#wReopen').onclick = async () =>
    after(await act(api(`/complaints/${c.id}/status`, { status: 'IN_PROGRESS', note: 'Reopened by warden' }), 'Complaint reopened'));
  // staff
  if ($('#startBtn')) $('#startBtn').onclick = async () =>
    after(await act(api(`/complaints/${c.id}/status`, { status: 'IN_PROGRESS', note: 'Accepted, work started' }), 'Task started'));
  if ($('#resolveForm')) $('#resolveForm').onsubmit = async e => {
    e.preventDefault();
    try {
      await api(`/complaints/${c.id}/status`, { status: 'RESOLVED', note: e.target.note.value });
      toast('Marked as resolved. The student has been notified.', 'success');
      after(true);
    } catch (err) {
      showFormError(e.target, err);
    }
  };
}

// =====================================================================  STUDENT

async function studentDashboard() {
  const [s, complaints, anns, laundry] = await Promise.all([
    api('/dashboard'), api('/complaints'), api('/announcements'), api('/laundry/mine')]);
  const upcoming = laundry.filter(b => b.status === 'BOOKED' && b.bookingDate >= isoDate(new Date())).slice(0, 3);
  $view.innerHTML = `
    <div class="hero">
      <div><h2>Hi ${esc(state.me.name.split(' ')[0])}, what needs fixing?</h2>
        <p>${esc(state.me.subtitle)} &middot; complaints go straight to the warden.</p></div>
      <div class="row" style="flex:0 0 auto">
        <a class="btn white" href="#/raise">${icon('plus')}Raise complaint</a>
        <a class="btn ghost" href="#/laundry">${icon('shirt')}Book laundry</a>
      </div>
    </div>
    <div class="stats">
      ${stat('Pending', s.pending, 'clock', 'blue', { link: '#/complaints?status=OPEN', hint: 'open, assigned or in progress' })}
      ${stat('In progress', s.inProgress, 'wrench', 'purple', { link: '#/complaints?status=IN_PROGRESS' })}
      ${stat('Resolved', s.resolved, 'checkCircle', 'green', { link: '#/complaints?status=CLOSED' })}
      ${stat('Waiting for your rating', s.toRate, 'star', 'amber', { link: '#/complaints?status=RESOLVED' })}
      ${stat('Upcoming laundry', s.upcomingLaundry, 'shirt', 'purple', { link: '#/laundry' })}
    </div>
    <div class="grid two">
      <div class="card">
        <div class="card-head"><h3>My recent complaints</h3><a href="#/complaints" class="small">View all</a></div>
        <div class="items" id="recent">${complaints.length ? complaints.slice(0, 5).map(complaintItem).join('') : emptyBox('No complaints yet. Everything working? Great!')}</div>
      </div>
      <div class="grid" style="align-content:start">
        <div class="card">
          <div class="card-head"><h3>Announcements</h3><a href="#/announcements" class="small">All</a></div>
          ${announcementsHtml(anns.slice(0, 3))}
        </div>
        <div class="card">
          <div class="card-head"><h3>My laundry slots</h3><a href="#/laundry" class="small">Book</a></div>
          ${upcoming.length ? upcoming.map(b => `<div class="ann"><b>${fmtDate(b.bookingDate)}</b> &middot; ${esc(b.slotLabel)}
            <div class="foot"><span>${esc(b.serviceLabel)}</span>${pill(b.status)}</div></div>`).join('') : emptyBox('No upcoming bookings', 'shirt')}
        </div>
      </div>
    </div>`;
  bindItems($view);
}

async function studentRaise() {
  const cats = state.meta.categories;
  $view.innerHTML = pageHead('Raise a complaint', 'Room ' + state.me.roomNo + ' is added automatically.') + `
    <form class="card" id="raiseForm" style="max-width:820px" novalidate>
      <div class="form-error hidden"></div>
      <div class="field"><label>Category</label>
        <div class="cat-grid" data-field="category">${cats.map(c => `
          <div class="cat-tile" data-v="${c.value}"><div class="bubble">${icon(CATEGORY_ICON[c.value] || 'dots')}</div>${esc(c.label)}</div>`).join('')}</div>
        <input type="hidden" name="category">
      </div>
      <div class="field"><label>Short title</label>
        <input class="input" name="title" data-field="title" maxlength="120" placeholder="e.g. Bathroom tap leaking continuously"></div>
      <div class="field"><label>Describe the problem</label>
        <textarea class="input" name="description" data-field="description" maxlength="1000" placeholder="Where exactly, since when, anything that was tried..."></textarea>
        <span class="muted small"><span id="descCount">0</span>/1000 &middot; at least 10 characters</span></div>
      <div class="field"><label>How urgent is it?</label>
        <div class="segmented">${state.meta.priorities.map((p, i) => `
          <input type="radio" name="priority" id="p${i}" value="${p.value}" ${p.value === 'MEDIUM' ? 'checked' : ''}>
          <label for="p${i}"><b>${label(p.value)}</b><span>fix within ${p.slaHours}h</span></label>`).join('')}</div>
      </div>
      <div class="row" style="justify-content:flex-end;flex:none;gap:10px;display:flex">
        <a class="btn ghost" href="#/dashboard" style="flex:none">Cancel</a>
        <button class="btn" type="submit" style="flex:none">${icon('check')}Submit complaint</button>
      </div>
    </form>`;
  const form = document.getElementById('raiseForm');
  form.querySelectorAll('.cat-tile').forEach(t => t.onclick = () => {
    form.querySelectorAll('.cat-tile').forEach(x => x.classList.toggle('selected', x === t));
    form.category.value = t.dataset.v;
  });
  form.description.oninput = () => document.getElementById('descCount').textContent = form.description.value.length;
  form.onsubmit = async e => {
    e.preventDefault();
    clearFormError(form);
    if (!form.category.value) return showFormError(form, new ApiError('Choose a category', 'category'));
    try {
      const c = await api('/complaints', formData(form));
      toast(`Complaint #${c.id} registered. The warden has been notified.`, 'success');
      location.hash = '#/complaints';
    } catch (err) {
      showFormError(form, err);
    }
  };
}

async function complaintList(params, base, title, subtitle) {
  const all = await api('/complaints' + (params.q ? '?q=' + encodeURIComponent(params.q) : ''));
  const status = params.status || 'ALL';
  const list = status === 'ALL' ? all : all.filter(c => c.status === status);
  $view.innerHTML = pageHead(title, params.q ? `Search: "${params.q}"` : subtitle,
      state.me.role === 'STUDENT' ? `<a class="btn" href="#/raise">${icon('plus')}New complaint</a>` : '') +
    filterChips(countBy(all, 'status'), status, base) +
    `<div class="items">${list.length ? list.map(complaintItem).join('') : `<div class="card">${emptyBox('Nothing here')}</div>`}</div>`;
  bindItems($view);
}

async function announcementsView() {
  const list = await api('/announcements');
  $view.innerHTML = pageHead('Announcements', 'Water and power outages, maintenance and events') +
    `<div class="card" style="max-width:860px">${announcementsHtml(list)}</div>`;
}

// ----- laundry (student books, warden watches) -----

async function laundryView() {
  const role = state.me.role;
  const week = await api('/laundry/week?date=' + isoDate(state.laundryDate));
  const today = isoDate(new Date());
  const cap = week.capacity;
  const cells = [];
  week.days.forEach(d => {
    const dt = new Date(d.date + 'T00:00');
    cells.push(`<div class="head ${d.date === today ? 'today' : ''}"><div class="dname">${d.day.slice(0, 3)}</div><div class="dnum">${dt.getDate()}</div></div>`);
  });
  for (let s = 0; s < 5; s++) {
    week.days.forEach(d => {
      const slot = d.slots[s];
      let cls = 'free', body = icon('plusCircle'), note = `${slot.free} of ${cap} free`;
      if (slot.past) { cls = 'past'; body = ''; note = 'closed'; }
      else if (slot.myBookingId) { cls = 'mine'; body = icon('minusCircle'); note = 'your booking'; }
      else if (slot.free <= 0) { cls = 'full'; body = icon('x'); note = 'full'; }
      if (role !== 'STUDENT') { cls += ' readonly'; body = ''; }
      const dots = Array.from({ length: cap }, (_, i) => `<span class="${i < slot.booked ? 'used' : ''}"></span>`).join('');
      cells.push(`<button class="slot ${cls}" data-date="${d.date}" data-slot="${slot.slot}" data-label="${slot.label}" data-mine="${slot.myBookingId || ''}">
        <span>${slot.label}</span>${body}<div class="dots">${dots}</div><small>${note}</small></button>`);
    });
  }
  const ws = new Date(week.weekStart + 'T00:00'), we = new Date(week.weekEnd + 'T00:00');
  const range = `${ws.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })} - ${we.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })}`;

  let below = '';
  if (role === 'STUDENT') {
    const mine = await api('/laundry/mine');
    below = `<div class="card"><div class="card-head"><h3>My bookings</h3></div>
      ${mine.length ? `<table><thead><tr><th>Date</th><th>Slot</th><th>Service</th><th>Status</th><th></th></tr></thead><tbody>
      ${mine.map(b => `<tr><td>${fmtDate(b.bookingDate)}</td><td>${esc(b.slotLabel)}</td><td>${esc(b.serviceLabel)}
        ${b.deliveryBy ? `<div class="sub">delivery by ${fmtDateTime(b.deliveryBy)}</div>` : ''}</td><td>${pill(b.status)}</td>
        <td>${b.status === 'BOOKED' ? `<button class="btn danger sm" data-cancel="${b.id}">Cancel</button>` : ''}</td></tr>`).join('')}
      </tbody></table>` : emptyBox('No bookings yet. Tap a green slot above.', 'shirt')}</div>`;
  } else {
    const from = week.weekStart, to = week.weekEnd;
    const all = await api(`/laundry/all?from=${from}&to=${to}`);
    below = `<div class="table-wrap"><div class="toolbar"><b>Bookings this week</b><div style="flex:1"></div>
      <a class="btn ghost sm" href="/api/laundry/export">${icon('download')}Export CSV</a></div>
      ${all.length ? `<table><thead><tr><th>#</th><th>Student</th><th>Room</th><th>Date</th><th>Slot</th><th>Service</th><th>Status</th><th>Update</th></tr></thead><tbody>
      ${all.map(b => `<tr><td>${b.id}</td><td>${esc(b.studentName)}</td><td>${esc(b.roomNo)}</td><td>${fmtDate(b.bookingDate)}</td>
        <td>${esc(b.slotLabel)}</td><td>${esc(b.serviceLabel)}</td><td>${pill(b.status)}</td>
        <td>${['BOOKED', 'PICKED_UP'].includes(b.status) ? `<select class="input" data-lstatus="${b.id}" style="padding:6px 8px">
          <option value="">Choose...</option>
          ${b.serviceType === 'PICKUP_DELIVERY' && b.status === 'BOOKED' ? '<option value="PICKED_UP">Picked up</option>' : ''}
          ${b.serviceType === 'PICKUP_DELIVERY' ? '<option value="DELIVERED">Delivered</option>' : '<option value="COMPLETED">Completed</option>'}
          ${b.status === 'BOOKED' ? '<option value="CANCELLED">Cancel</option>' : ''}</select>` : ''}</td></tr>`).join('')}
      </tbody></table>` : emptyBox('No bookings in this week', 'shirt')}</div>`;
  }

  $view.innerHTML = pageHead(role === 'STUDENT' ? 'Laundry booking' : 'Laundry', `${cap} washing machines per 3-hour slot`,
      `<div class="week-nav"><button class="icon-btn" id="prevW">${icon('chevL')}</button><b>${range}</b>
       <button class="icon-btn" id="nextW">${icon('chevR')}</button>
       <button class="btn ghost sm" id="todayW">This week</button></div>`) +
    `<div class="laundry">${cells.join('')}</div>
     <div class="laundry-legend"><span><i style="background:var(--slot-free)"></i>Available</span>
       <span><i style="background:var(--primary)"></i>Your booking</span>
       <span><i style="background:var(--slot-full)"></i>Full</span><span><i style="background:#c9c9cf"></i>Past</span>
       <span>Dots = machines (dark = booked)</span></div>` + below;

  document.getElementById('prevW').onclick = () => { state.laundryDate.setDate(state.laundryDate.getDate() - 7); reload(); };
  document.getElementById('nextW').onclick = () => { state.laundryDate.setDate(state.laundryDate.getDate() + 7); reload(); };
  document.getElementById('todayW').onclick = () => { state.laundryDate = new Date(); reload(); };

  if (role === 'STUDENT') {
    $view.querySelectorAll('.slot.free').forEach(btn => btn.onclick = () => bookModal(btn.dataset));
    $view.querySelectorAll('.slot.mine').forEach(btn => btn.onclick = () => cancelModal(btn.dataset.mine));
    $view.querySelectorAll('[data-cancel]').forEach(btn => btn.onclick = () => cancelModal(btn.dataset.cancel));
  } else {
    $view.querySelectorAll('[data-lstatus]').forEach(sel => sel.onchange = async () => {
      if (!sel.value) return;
      const id = sel.dataset.lstatus;
      const ok = sel.value === 'CANCELLED'
        ? await act(api(`/laundry/${id}/cancel`, {}), 'Booking cancelled')
        : await act(api(`/laundry/${id}/status`, { status: sel.value }), 'Laundry status updated');
      if (ok) reload();
    });
  }
}

function bookModal(d) {
  const day = new Date(d.date + 'T00:00').toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' });
  const m = openModal(`<h3>Book laundry slot</h3><p class="muted">${esc(day)}, ${esc(d.label)}</p>
    <form id="bf"><div class="segmented" style="margin:16px 0">
      ${state.meta.serviceTypes.map((t, i) => `<input type="radio" name="serviceType" id="st${i}" value="${t.value}" ${i === 0 ? 'checked' : ''}>
        <label for="st${i}"><b>${esc(t.label)}</b><span>${t.value === 'PICKUP_DELIVERY' ? 'collected in this slot, returned next day' : 'use a machine yourself'}</span></label>`).join('')}
    </div>
    <div class="actions"><button type="button" class="btn ghost" data-close>Cancel</button><button class="btn">${icon('check')}Confirm booking</button></div></form>`);
  m.querySelector('#bf').onsubmit = async e => {
    e.preventDefault();
    const ok = await act(api('/laundry', { date: d.date, slot: d.slot, serviceType: e.target.serviceType.value }), 'Slot booked');
    if (ok) { closeOverlays(); reload(); }
  };
}

function cancelModal(id) {
  const m = openModal(`<h3>Cancel this booking?</h3><p class="muted">The machine will be freed for other students.</p>
    <div class="actions"><button class="btn ghost" data-close>Keep it</button><button class="btn danger" id="cc">Cancel booking</button></div>`);
  m.querySelector('#cc').onclick = async () => {
    if (await act(api(`/laundry/${id}/cancel`, {}), 'Booking cancelled')) { closeOverlays(); reload(); }
  };
}

// =====================================================================  WARDEN

async function wardenDashboard() {
  const [s, queue, anns] = await Promise.all([api('/dashboard'), api('/complaints/queue'), api('/announcements')]);
  const st = s.byStatus;
  const cats = state.meta.categories;
  const maxTrend = Math.max(1, ...s.trend.map(t => Math.max(t.raised, t.resolved)));
  $view.innerHTML = pageHead('Maintenance requests', `${s.students} students · ${s.newToday} new today · ${s.laundryToday} laundry bookings today`,
      `<a class="btn ghost" href="/api/complaints/export">${icon('download')}Export</a>
       <a class="btn" href="#/complaints">${icon('wrench')}Manage complaints</a>`) + `
    <div class="stats">
      ${stat('New / open', st.OPEN, 'inbox', 'blue', { link: '#/complaints?status=OPEN', active: st.OPEN > 0, hint: 'waiting to be assigned' })}
      ${stat('Assigned', st.ASSIGNED, 'users', 'amber', { link: '#/complaints?status=ASSIGNED' })}
      ${stat('In progress', st.IN_PROGRESS, 'wrench', 'purple', { link: '#/complaints?status=IN_PROGRESS' })}
      ${stat('Escalated', s.escalated, 'flame', 'red', { link: '#/queue', hint: s.overdue + ' overdue' })}
      ${stat('Resolved', st.RESOLVED, 'checkCircle', 'green', { link: '#/complaints?status=RESOLVED', hint: 'awaiting rating' })}
      ${stat('Closed', st.CLOSED, 'check', 'green', { link: '#/complaints?status=CLOSED', hint: 'avg rating ' + s.avgRating + '/5' })}
    </div>
    <div class="grid two">
      <div class="grid" style="align-content:start">
        <div class="table-wrap">
          <div class="toolbar"><b>Needs attention</b><span class="muted small">PriorityQueue order: urgent first, then oldest</span>
            <div style="flex:1"></div><a class="small" href="#/queue">Full queue</a></div>
          ${queue.length ? `<table><thead><tr><th>Title</th><th>Priority</th><th>Unit</th><th>Assigned to</th><th>Due</th></tr></thead><tbody>
          ${queue.slice(0, 6).map(c => `<tr class="clickable" data-id="${c.id}">
            <td><div class="title">${esc(c.title)}</div><div class="sub">#${c.id} &middot; ${esc(c.categoryLabel)}</div></td>
            <td>${pill(c.priority)} ${c.escalated ? '<span class="pill esc">Esc</span>' : ''}</td>
            <td><div class="unit"><div class="room">${esc(c.roomNo)}</div><div><div>${esc(c.studentName)}</div><div class="sub">${esc(c.roomNo)}</div></div></div></td>
            <td>${c.assignedToName ? esc(c.assignedToName) : '<span class="muted">--</span>'}</td>
            <td class="${c.overdue ? '' : 'muted'}" style="${c.overdue ? 'color:var(--red);font-weight:500' : ''}">${c.overdue ? 'Overdue' : timeAgo(c.dueAt)}</td></tr>`).join('')}
          </tbody></table>` : emptyBox('No pending complaints. All clear!', 'checkCircle')}
        </div>
        <div class="card"><div class="card-head"><h3>Last 7 days</h3>
          <div class="legend"><span><i style="background:var(--primary)"></i>Raised</span><span><i style="background:#4cb86b"></i>Resolved</span></div></div>
          <div class="trend">${s.trend.map(t => `<div class="day"><div class="cols">
            <div class="col" style="height:${t.raised / maxTrend * 100}%" title="${t.raised} raised"></div>
            <div class="col res" style="height:${t.resolved / maxTrend * 100}%" title="${t.resolved} resolved"></div></div>
            <div class="lbl">${new Date(t.date + 'T00:00').toLocaleDateString('en-IN', { weekday: 'short' })}</div></div>`).join('')}</div>
        </div>
      </div>
      <div class="grid" style="align-content:start">
        <div class="card"><div class="card-head"><h3>Open by category</h3></div>
          <div class="bubbles">${cats.map(c => {
            const n = s.activeByCategory[c.value] || 0;
            return `<div class="bubble-cell" onclick="location.hash='#/complaints?category=${c.value}'">
              <div class="circle ${n > 0 ? 'hot' : ''}">${String(n).padStart(2, '0')}</div>${esc(c.label)}</div>`;
          }).join('')}</div>
        </div>
        <div class="card"><div class="card-head"><h3>Recent announcements</h3><a class="small" href="#/announcements">Post</a></div>
          ${announcementsHtml(anns.slice(0, 2))}</div>
      </div>
    </div>`;
  bindItems($view);
}

async function wardenComplaints(params) {
  const qs = new URLSearchParams();
  ['status', 'category', 'q'].forEach(k => params[k] && qs.set(k, params[k]));
  const [list, all] = await Promise.all([api('/complaints?' + qs), api('/complaints')]);
  const counts = countBy(all, 'status');
  $view.innerHTML = pageHead('Complaints', 'Click a row to assign staff, change priority or update status',
      `<a class="btn ghost" href="/api/complaints/export">${icon('download')}Export CSV</a>`) +
    filterChips(counts, params.status || 'ALL', 'complaints') + `
    <div class="table-wrap">
      <form class="toolbar" id="filterForm">
        <label class="search">${icon('search')}<input name="q" value="${esc(params.q || '')}" placeholder="Search title, room, student, #id"></label>
        <select class="input" name="category"><option value="">All categories</option>
          ${state.meta.categories.map(c => `<option value="${c.value}" ${params.category === c.value ? 'selected' : ''}>${esc(c.label)}</option>`).join('')}</select>
        <input type="hidden" name="status" value="${esc(params.status || '')}">
        <button class="btn soft sm">Filter</button>
        ${params.q || params.category ? `<a class="small" href="#/complaints${params.status ? '?status=' + params.status : ''}">Clear</a>` : ''}
        <div style="flex:1"></div><span class="muted small">${list.length} result(s)</span>
      </form>
      ${list.length ? `<table><thead><tr><th>Title</th><th>Priority</th><th>Unit</th><th>Assigned to</th><th>Category</th><th>Status</th><th>Last updated</th><th></th></tr></thead><tbody>
      ${list.map(c => `<tr class="clickable" data-id="${c.id}">
        <td><div class="title">${esc(c.title)}</div><div class="sub">#${c.id}${c.overdue ? ' &middot; <span style="color:var(--red)">overdue</span>' : ''}</div></td>
        <td>${pill(c.priority)} ${c.escalated ? '<span class="pill esc">Esc</span>' : ''}</td>
        <td><div class="unit"><div class="room">${esc(c.roomNo)}</div><div><div>${esc(c.studentName)}</div><div class="sub">Room ${esc(c.roomNo)}</div></div></div></td>
        <td>${c.assignedToName ? esc(c.assignedToName) : '<span class="muted">--</span>'}</td>
        <td>${esc(c.categoryLabel)}</td>
        <td>${pill(c.status)}</td>
        <td><div>${fmtDateTime(c.updatedAt)}</div><div class="sub">${timeAgo(c.updatedAt)}</div></td>
        <td><button class="icon-btn" title="Manage">${icon('dots')}</button></td></tr>`).join('')}
      </tbody></table>` : emptyBox('No complaints match these filters')}
    </div>`;
  document.getElementById('filterForm').onsubmit = e => {
    e.preventDefault();
    const p = new URLSearchParams(Object.entries(formData(e.target)).filter(([, v]) => v));
    location.hash = '#/complaints' + (p.toString() ? '?' + p : '');
  };
  $view.querySelectorAll('tr[data-id] .icon-btn').forEach(b => b.onclick = () => openComplaint(+b.closest('tr').dataset.id));
  bindItems($view);
}

async function wardenQueue() {
  const queue = await api('/complaints/queue');
  $view.innerHTML = pageHead('Priority queue',
      'Built with java.util.PriorityQueue: URGENT first, then oldest. Complaints past their SLA are escalated automatically by a background thread.') +
    `<div class="items">${queue.length ? queue.map((c, i) => complaintItem(c).replace('<div style="min-width:0">',
      `<div style="display:flex;gap:14px;align-items:center;min-width:0"><b class="muted" style="width:22px">${i + 1}</b><div style="min-width:0">`)
      .replace('<div class="right">', `</div><div class="right"><span class="small ${c.overdue ? '' : 'muted'}" style="${c.overdue ? 'color:var(--red)' : ''}">${c.overdue ? 'Overdue' : 'Due ' + timeAgo(c.dueAt)}</span>`))
      .join('') : `<div class="card">${emptyBox('Queue is empty', 'checkCircle')}</div>`}</div>`;
  bindItems($view);
}

async function wardenAnnouncements() {
  const list = await api('/announcements');
  $view.innerHTML = pageHead('Announcements', 'Every post notifies all students and staff') + `
    <div class="grid" style="grid-template-columns:minmax(280px,380px) 1fr;align-items:start">
      <form class="card" id="annForm" novalidate>
        <h3 style="margin-bottom:14px">New announcement</h3>
        <div class="form-error hidden"></div>
        <div class="field"><label>Type</label><select class="input" name="type">
          ${state.meta.announcementTypes.map(t => `<option value="${t}">${label(t)}</option>`).join('')}</select></div>
        <div class="field"><label>Title</label><input class="input" name="title" data-field="title" placeholder="e.g. Water supply shutdown on Saturday"></div>
        <div class="field"><label>Message</label><textarea class="input" name="message" data-field="message" placeholder="Timing, affected blocks, what students should do"></textarea></div>
        <label class="check" style="margin-bottom:14px"><input type="checkbox" name="pinned" value="true"> Pin to top</label>
        <button class="btn block">${icon('megaphone')}Post &amp; notify</button>
      </form>
      <div class="card"><div class="card-head"><h3>Posted (${list.length})</h3></div><div id="annList">${announcementsHtml(list, true)}</div></div>
    </div>`;
  const form = document.getElementById('annForm');
  form.onsubmit = async e => {
    e.preventDefault();
    clearFormError(form);
    try {
      await api('/announcements', formData(form));
      toast('Announcement posted', 'success');
      reload();
    } catch (err) { showFormError(form, err); }
  };
  $view.querySelectorAll('[data-del]').forEach(b => b.onclick = async () => {
    if (confirm('Delete this announcement?') && await act(api(`/announcements/${b.dataset.del}/delete`, {}), 'Deleted')) reload();
  });
}

async function wardenStaff() {
  const staff = await api('/staff');
  state.staff = staff;
  const maxLoad = Math.max(1, ...staff.map(s => s.active));
  $view.innerHTML = pageHead('Maintenance staff', 'Workload is used to suggest who should get the next complaint',
      `<button class="btn" id="addStaff">${icon('plus')}Add staff</button>`) +
    `<div class="staff-grid">${staff.map(s => `<div class="staff-card">
      <div class="top"><div class="avatar">${esc(s.initials)}</div><div><b>${esc(s.name)}</b>
        <div class="muted small">${esc(s.specializationLabel)} &middot; ${esc(s.phone)}</div></div></div>
      <div class="nums"><div><b>${s.active}</b><span>Active</span></div><div><b>${s.completed}</b><span>Done</span></div>
        <div><b>${s.avgRating || '-'}</b><span>Rating</span></div></div>
      <div class="load" title="Current workload"><div style="width:${s.active / maxLoad * 100}%"></div></div>
    </div>`).join('')}</div>`;
  document.getElementById('addStaff').onclick = () => {
    const m = openModal(`<h3>Add maintenance staff</h3><p class="muted small">They log in with this email and password.</p>
      <form id="sf" novalidate><div class="form-error hidden"></div>
        <div class="field"><label>Full name</label><input class="input" name="name" data-field="name"></div>
        <div class="row"><div class="field"><label>Email</label><input class="input" name="email" data-field="email"></div>
          <div class="field"><label>Phone</label><input class="input" name="phone" data-field="phone" maxlength="10"></div></div>
        <div class="row"><div class="field"><label>Specialisation</label><select class="input" name="specialization">
          ${state.meta.categories.map(c => `<option value="${c.value}">${esc(c.label)}</option>`).join('')}</select></div>
          <div class="field"><label>Password</label><input class="input" name="password" data-field="password" type="password"></div></div>
        <div class="actions"><button type="button" class="btn ghost" data-close>Cancel</button><button class="btn">Create account</button></div>
      </form>`);
    const f = m.querySelector('#sf');
    f.onsubmit = async e => {
      e.preventDefault();
      try {
        await api('/staff', formData(f));
        toast('Staff account created', 'success');
        closeOverlays();
        reload();
      } catch (err) { showFormError(f, err); }
    };
  };
}

async function wardenReports() {
  const s = await api('/dashboard');
  const total = s.total || 1;
  let acc = 0;
  const stops = STATUS_ORDER.map(k => {
    const from = acc / total * 360;
    acc += s.byStatus[k] || 0;
    return `${STATUS_COLORS[k]} ${from}deg ${acc / total * 360}deg`;
  }).join(',');
  const cats = Object.entries(s.byCategory);
  const maxCat = Math.max(1, ...cats.map(([, n]) => n));
  $view.innerHTML = pageHead('Reports', 'Numbers come from SQL GROUP BY queries and Java streams',
      `<a class="btn ghost" href="/api/laundry/export">${icon('download')}Laundry CSV</a>
       <a class="btn" href="/api/complaints/export">${icon('download')}Complaints CSV</a>`) + `
    <div class="stats">
      ${stat('Resolution rate', s.resolutionRate + '%', 'checkCircle', 'green', { hint: 'resolved or closed / total' })}
      ${stat('Avg. resolution time', s.avgResolutionHours + ' h', 'clock', 'blue')}
      ${stat('Student satisfaction', s.avgRating + ' / 5', 'star', 'amber')}
      ${stat('Total complaints', s.total, 'list', 'purple')}
      ${stat('Escalated (active)', s.escalated, 'flame', 'red')}
    </div>
    <div class="grid half">
      <div class="card"><div class="card-head"><h3>Complaints by category</h3></div>
        <div class="bars">${cats.map(([k, n]) => `<div class="bar-row"><span>${esc(label(k))}</span>
          <div class="bar-track"><div class="bar-fill" style="width:${n / maxCat * 100}%"></div></div><b>${n}</b></div>`).join('')}</div></div>
      <div class="card"><div class="card-head"><h3>Status breakdown</h3></div>
        <div class="donut-wrap"><div class="donut" style="background:conic-gradient(${stops})"><div class="center"><div><b>${s.total}</b>complaints</div></div></div>
        <div class="donut-legend">${STATUS_ORDER.map(k => `<div><i style="background:${STATUS_COLORS[k]}"></i>${label(k)} <b>${s.byStatus[k]}</b></div>`).join('')}</div></div></div>
    </div>
    <div class="table-wrap" style="margin-top:18px"><div class="toolbar"><b>Staff performance</b></div>
      <table><thead><tr><th>Staff</th><th>Specialisation</th><th>Active tasks</th><th>Completed</th><th>Avg rating</th></tr></thead><tbody>
      ${s.staffWorkload.map(w => `<tr><td><div class="unit"><div class="avatar" style="width:32px;height:32px">${esc(w.initials)}</div>${esc(w.name)}</div></td>
        <td>${esc(w.specializationLabel)}</td><td>${w.active}</td><td>${w.completed}</td><td>${w.avgRating || '-'}</td></tr>`).join('')}
      </tbody></table></div>`;
}

// =====================================================================  STAFF

async function staffDashboard() {
  const [s, tasks, anns] = await Promise.all([api('/dashboard'), api('/complaints'), api('/announcements')]);
  const open = tasks.filter(t => ['ASSIGNED', 'IN_PROGRESS'].includes(t.status))
    .sort((a, b) => ({ URGENT: 0, HIGH: 1, MEDIUM: 2, LOW: 3 }[a.priority] - { URGENT: 0, HIGH: 1, MEDIUM: 2, LOW: 3 }[b.priority]));
  $view.innerHTML = `
    <div class="hero"><div><h2>Hello ${esc(state.me.name.split(' ')[0])}</h2>
      <p>${esc(state.me.subtitle)} &middot; you have ${open.length} open task(s)</p></div>
      <a class="btn white" href="#/tasks">${icon('wrench')}Open my tasks</a></div>
    <div class="stats">
      ${stat('To start', s.toStart, 'inbox', 'amber', { link: '#/tasks?status=ASSIGNED' })}
      ${stat('In progress', s.inProgress, 'wrench', 'purple', { link: '#/tasks?status=IN_PROGRESS' })}
      ${stat('Completed', s.completed, 'checkCircle', 'green', { link: '#/tasks?status=CLOSED' })}
      ${stat('Overdue', s.overdue, 'clock', 'red')}
      ${stat('My rating', s.avgRating + ' / 5', 'star', 'amber')}
    </div>
    <div class="grid two">
      <div class="card"><div class="card-head"><h3>Open tasks (most urgent first)</h3></div>
        <div class="items">${open.length ? open.map(complaintItem).join('') : emptyBox('No open tasks. Nice work!', 'checkCircle')}</div></div>
      <div class="card"><div class="card-head"><h3>Announcements</h3></div>${announcementsHtml(anns.slice(0, 3))}</div>
    </div>`;
  bindItems($view);
}

// =====================================================================  view table

const VIEWS = {
  STUDENT: {
    dashboard: studentDashboard,
    raise: studentRaise,
    complaints: p => complaintList(p, 'complaints', 'My complaints', 'Tap a complaint to see its progress'),
    laundry: laundryView,
    announcements: announcementsView,
  },
  WARDEN: {
    dashboard: wardenDashboard,
    complaints: wardenComplaints,
    queue: wardenQueue,
    laundry: laundryView,
    announcements: wardenAnnouncements,
    staff: wardenStaff,
    reports: wardenReports,
  },
  STAFF: {
    dashboard: staffDashboard,
    tasks: p => complaintList(p, 'tasks', 'My tasks', 'Accept a task, then mark it resolved with remarks'),
    announcements: announcementsView,
  },
};

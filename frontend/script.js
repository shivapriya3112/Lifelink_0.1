'use strict';
const $ = (s, r = document) => r.querySelector(s);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmt = d => (d ? new Date(d).toLocaleString() : '');
const badge = s => `<span class="badge s-${esc(s)}">${esc(String(s).replace('_', ' '))}</span>`;

/* ---------- API helper (session cookie + CSRF token) ---------- */

/* ---------- API helper (session cookie + CSRF token) ---------- */
const API_BASE = 'http://127.0.0.1:8080/api';

async function api(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' };

  if (method !== 'GET') {
    const csrfResponse = await fetch(`${API_BASE}/auth/csrf`, {
      credentials: 'include',
      headers: { Accept: 'application/json' }
    });

    if (!csrfResponse.ok) {
      throw new Error('Could not obtain CSRF token. Check the backend API.');
    }

    const t = await csrfResponse.json();
    headers[t.headerName] = t.token;
  }

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    credentials: 'include',
    body: body !== undefined ? JSON.stringify(body) : undefined
  });

  let data = null;
  try {
    data = await res.json();
  } catch (e) {
    throw new Error('The server returned HTML instead of JSON. Check the API URL.');
  }

  if (!res.ok) {
    const err = new Error(data.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.errors = data.errors || {};
    throw err;
  }

  return data;
}


/* ---------- UI helpers ---------- */
function banner(text, type = 'err') {
  const el = $('#msg'); if (!el) return;
  el.className = 'alert ' + type; el.textContent = text || ''; el.hidden = !text;
}
function formData(f) {
  const o = {};
  for (const el of f.elements) { if (el.name) o[el.name] = el.type === 'checkbox' ? el.checked : el.value.trim(); }
  return o;
}
function showErr(f, errs = {}) {
  for (const [k, v] of Object.entries(errs)) { const e = f.querySelector(`[data-err="${k}"]`); if (e) e.textContent = v; }
}
function onSubmit(f, handler) {
  f.addEventListener('submit', async e => {
    e.preventDefault();
    f.querySelectorAll('[data-err]').forEach(x => (x.textContent = '')); banner('');
    const btn = f.querySelector('button[type=submit]'); btn.disabled = true;
    try { await handler(formData(f)); }
    catch (err) { showErr(f, err.errors); banner(err.message); window.scrollTo(0, 0); }
    finally { btn.disabled = false; }
  });
}
const nullIfEmpty = v => (v === '' ? null : v);

async function getMe() { try { return await api('/auth/me'); } catch (e) { return null; } }

function renderNav(me) {
  const links = [['index.html', 'Home'], ['search-donors.html', 'Find donors']];
  if (me && me.role === 'MEMBER') links.push(['dashboard.html', 'Dashboard'], ['request-blood.html', 'Request blood'], ['donor-register.html', 'Donor profile']);
  if (me && me.role === 'ADMIN') links.push(['admin.html', 'Admin']);
  const here = location.pathname.split('/').pop() || 'index.html';
  const right = me
    ? `<span class="who">${esc(me.fullName)}</span><button id="logout" class="btn small ghost">Log out</button>`
    : '<a class="btn small ghost" href="login.html">Log in</a><a class="btn small" href="register.html">Register</a>';
  $('#nav').innerHTML = `<div class="wrap bar"><a class="brand" href="index.html">Life<b>Link</b></a>
    <nav>${links.map(l => `<a href="${l[0]}" class="${l[0] === here ? 'on' : ''}">${l[1]}</a>`).join('')}</nav>
    <div class="right">${right}</div></div>`;
  const lo = $('#logout');
  if (lo) lo.addEventListener('click', async () => { try { await api('/auth/logout', { method: 'POST' }); } catch (e) { /* ignore */ } location.href = 'index.html'; });
}

const pages = {};
document.addEventListener('DOMContentLoaded', async () => {
  const me = await getMe();
  renderNav(me);
  const guard = document.body.dataset.guard;
  if (guard === 'member' && !me) return location.replace('login.html');
  if (guard === 'member' && me.role === 'ADMIN') return location.replace('admin.html');
  if (guard === 'admin' && (!me || me.role !== 'ADMIN')) return location.replace('admin-login.html');
  document.body.classList.remove('guarded');
  const init = pages[document.body.dataset.page];
  if (init) init(me);
});

/* ---------- auth pages ---------- */
pages.register = () => onSubmit($('#form'), async d => {
  if (d.password !== d.confirm) throw Object.assign(new Error('Passwords do not match.'), { errors: { confirm: 'Passwords do not match.' } });
  await api('/auth/register', { method: 'POST', body: { fullName: d.fullName, email: d.email, phone: d.phone, password: d.password, consent: d.consent } });
  await api('/auth/login', { method: 'POST', body: { email: d.email, password: d.password } });
  location.href = 'dashboard.html';
});
pages.login = () => onSubmit($('#form'), async d => {
  const u = await api('/auth/login', { method: 'POST', body: { email: d.email, password: d.password } });
  location.href = u.role === 'ADMIN' ? 'admin.html' : 'dashboard.html';
});
pages['admin-login'] = () => onSubmit($('#form'), async d => {
  const u = await api('/auth/login', { method: 'POST', body: { email: d.email, password: d.password } });
  if (u.role !== 'ADMIN') { await api('/auth/logout', { method: 'POST' }); throw new Error('This account is not an administrator account.'); }
  location.href = 'admin.html';
});

/* ---------- donor profile ---------- */
pages['donor-register'] = async () => {
  const f = $('#form');
  try {
    const p = await api('/donors/profile/me');
    for (const el of f.elements) {
      if (!el.name || p[el.name] === undefined || p[el.name] === null) continue;
      if (el.type === 'checkbox') el.checked = !!p[el.name]; else el.value = p[el.name];
    }
    $('#title').textContent = 'Edit your donor profile';
  } catch (e) { /* no profile yet */ }
  onSubmit(f, async d => {
    await api('/donors/profile', { method: 'POST', body: {
      age: d.age === '' ? null : Number(d.age), gender: d.gender, bloodGroup: d.bloodGroup, city: d.city,
      availability: d.availability, donatedBefore: d.donatedBefore === '' ? null : d.donatedBefore === 'true',
      lastDonationDate: nullIfEmpty(d.lastDonationDate), consentToContact: d.consentToContact } });
    location.href = 'dashboard.html';
  });
};

/* ---------- blood request ---------- */
pages['request-blood'] = () => onSubmit($('#form'), async d => {
  const r = await api('/requests', { method: 'POST', body: {
    bloodGroup: d.bloodGroup, unitsRequired: d.unitsRequired === '' ? null : Number(d.unitsRequired), urgency: d.urgency,
    hospitalName: d.hospitalName, hospitalCity: d.hospitalCity, contactNumber: d.contactNumber, additionalInformation: d.additionalInformation } });
  $('#form').reset();
  banner(`Request ${r.reference} submitted. An administrator will review it; track it on your dashboard.`, 'ok');
  window.scrollTo(0, 0);
});

/* ---------- search ---------- */
pages['search-donors'] = () => {
  const f = $('#form'), out = $('#results');
  const q = new URLSearchParams(location.search);
  for (const el of f.elements) if (el.name && q.get(el.name)) el.value = q.get(el.name);
  async function run() {
    const p = new URLSearchParams();
    const d = formData(f);
    for (const k of ['bloodGroup', 'city', 'availability']) if (d[k]) p.set(k, d[k]);
    out.innerHTML = '<p class="muted">Searching…</p>';
    try {
      const list = await api('/donors/search?' + p);
      out.innerHTML = list.length
        ? list.map(x => `<div class="card donor"><div><h3>${esc(x.name)}</h3><span class="muted">${esc(x.city)} · ${esc(x.availability.replace('_', ' ').toLowerCase())}</span></div><span class="bg">${esc(x.bloodGroup)}</span></div>`).join('')
        : '<p>No donors match these filters. Try a different city or leave the blood group blank.</p>';
    } catch (err) { out.innerHTML = ''; banner(err.message); }
  }
  f.addEventListener('submit', e => { e.preventDefault(); banner(''); run(); });
  if ([...q.keys()].length) run();
};

/* ---------- member dashboard ---------- */
pages.dashboard = me => {
  $('#hello').textContent = 'Welcome, ' + me.fullName;
  loadProfile(); loadNotes(); loadMine();
  $('#notes').addEventListener('click', async e => {
    const li = e.target.closest('li.unread'); if (!li) return;
    await api('/notifications/' + li.dataset.id + '/read', { method: 'PUT' }); loadNotes();
  });
  $('#readall').addEventListener('click', async () => { await api('/notifications/read-all', { method: 'PUT' }); loadNotes(); });
  $('#mine').addEventListener('click', async e => {
    const id = e.target.dataset.cancel; if (!id) return;
    if (!confirm('Cancel this request?')) return;
    try { await api(`/requests/${id}/cancel`, { method: 'PUT' }); loadMine(); } catch (err) { banner(err.message); }
  });
};
async function loadProfile() {
  const box = $('#profile');
  try {
    const p = await api('/donors/profile/me');
    const visible = p.consentToContact && p.profileStatus === 'ACTIVE';
    box.innerHTML = `<dl class="kv"><dt>Blood group</dt><dd>${esc(p.bloodGroup)}</dd><dt>City</dt><dd>${esc(p.city)}</dd>
      <dt>Age</dt><dd>${esc(p.age)}</dd><dt>In donor search</dt><dd>${visible ? 'Yes' : 'No'}</dd></dl>
      <label>Availability<select id="avail">${['AVAILABLE', 'UNAVAILABLE', 'TEMPORARILY_UNAVAILABLE']
        .map(a => `<option value="${a}" ${a === p.availability ? 'selected' : ''}>${a.replace('_', ' ').toLowerCase()}</option>`).join('')}</select></label>
      <a class="btn small ghost" href="donor-register.html">Edit profile</a>`;
    $('#avail').addEventListener('change', async e => {
      try { await api('/donors/profile', { method: 'POST', body: { ...p, availability: e.target.value } }); banner('Availability updated.', 'ok'); }
      catch (err) { banner(err.message); }
    });
  } catch (err) {
    box.innerHTML = err.status === 404
      ? '<p>You have not created a donor profile yet.</p><a class="btn small" href="donor-register.html">Become a donor</a>'
      : `<p class="muted">${esc(err.message)}</p>`;
  }
}
async function loadNotes() {
  const list = await api('/notifications/me');
  $('#unread').textContent = list.filter(n => !n.read).length;
  $('#notes').innerHTML = list.length
    ? list.map(n => `<li class="${n.read ? '' : 'unread'}" data-id="${n.id}">${esc(n.message)}<small>${fmt(n.createdAt)}</small></li>`).join('')
    : '<li class="muted">No notifications yet.</li>';
}
async function loadMine() {
  const list = await api('/requests/my');
  $('#mine').innerHTML = list.length ? list.map(r => `<article class="card req">
    <div class="row"><strong>${esc(r.reference)}</strong>${badge(r.status)}</div>
    <p>${esc(r.unitsRequired)} unit(s) of <b>${esc(r.bloodGroup)}</b>, ${esc(r.urgency.toLowerCase())}, at ${esc(r.hospitalName)}, ${esc(r.hospitalCity)}</p>
    ${r.adminRemark ? `<p class="remark">Admin remark: ${esc(r.adminRemark)}</p>` : ''}
    <ol class="timeline">${r.history.map(h => `<li>${badge(h.newStatus)} ${fmt(h.createdAt)}${h.remarks ? ' · ' + esc(h.remarks) : ''}</li>`).join('')}</ol>
    ${r.status === 'PENDING' ? `<button class="btn small danger" data-cancel="${r.id}">Cancel request</button>` : ''}</article>`).join('')
    : '<p class="muted">You have not made any requests yet. <a href="request-blood.html">Request blood</a></p>';
}

/* ---------- admin ---------- */
pages.admin = () => {
  let page = 0, dPage = 0, pending = null;
  const dlg = $('#dlg'), remark = $('#remark');
  async function stats() {
    const s = await api('/admin/stats');
    $('#stats').innerHTML = [['Members', s.members], ['Donors', s.donors], ['Requests', s.requests], ['Pending', s.pending],
      ['Approved', s.approved], ['Rejected', s.rejected], ['Fulfilled', s.fulfilled], ['Cancelled', s.cancelled]]
      .map(x => `<div class="stat"><b>${x[1]}</b>${x[0]}</div>`).join('');
  }
  async function reqs() {
    const st = $('#statusFilter').value;
    const p = await api(`/admin/requests?page=${page}&size=10${st ? '&status=' + st : ''}`);
    $('#reqBody').innerHTML = p.content.length ? p.content.map(r => `<tr>
      <td>${esc(r.reference)}<br><small class="muted">${fmt(r.createdAt)}</small></td>
      <td>${esc(r.requesterName)}<br><small class="muted">${esc(r.requesterEmail)}</small></td>
      <td>${esc(r.unitsRequired)} × <b>${esc(r.bloodGroup)}</b><br>${esc(r.urgency)}</td>
      <td>${esc(r.hospitalName)}, ${esc(r.hospitalCity)}<br><small class="muted">${esc(r.contactNumber)}</small>
        ${r.additionalInformation ? `<br><small>${esc(r.additionalInformation)}</small>` : ''}</td>
      <td>${badge(r.status)}${r.adminRemark ? `<br><small>${esc(r.adminRemark)}</small>` : ''}</td>
      <td>${r.status === 'PENDING' ? `<button class="btn small" data-act="approve" data-id="${r.id}">Approve</button> <button class="btn small danger" data-act="reject" data-id="${r.id}">Reject</button>` : ''}
        ${r.status === 'APPROVED' ? `<button class="btn small" data-act="fulfill" data-id="${r.id}">Mark fulfilled</button>` : ''}</td></tr>`).join('')
      : '<tr><td colspan="6" class="muted">No requests found.</td></tr>';
    $('#pageInfo').textContent = `Page ${p.totalPages ? page + 1 : 0} of ${p.totalPages}`;
    $('#prev').disabled = page <= 0; $('#next').disabled = page + 1 >= p.totalPages;
  }
  async function donors() {
    const p = await api(`/admin/donors?page=${dPage}&size=10`);
    $('#donorBody').innerHTML = p.content.length ? p.content.map(d => `<tr><td>${esc(d.fullName)}<br><small class="muted">${esc(d.email)}</small></td>
      <td>${esc(d.bloodGroup)}</td><td>${esc(d.city)}</td><td>${esc(d.availability.replace('_', ' ').toLowerCase())}</td>
      <td>${badge(d.profileStatus)}</td><td><button class="btn small ghost" data-donor="${d.id}" data-to="${d.profileStatus === 'ACTIVE' ? 'deactivate' : 'activate'}">${d.profileStatus === 'ACTIVE' ? 'Deactivate' : 'Activate'}</button></td></tr>`).join('')
      : '<tr><td colspan="6" class="muted">No donor profiles yet.</td></tr>';
    $('#dPageInfo').textContent = `Page ${p.totalPages ? dPage + 1 : 0} of ${p.totalPages}`;
    $('#dPrev').disabled = dPage <= 0; $('#dNext').disabled = dPage + 1 >= p.totalPages;
  }
  const refresh = () => Promise.all([stats(), reqs(), donors()]).catch(e => banner(e.message));
  $('#statusFilter').addEventListener('change', () => { page = 0; reqs(); });
  $('#prev').addEventListener('click', () => { page--; reqs(); });
  $('#next').addEventListener('click', () => { page++; reqs(); });
  $('#dPrev').addEventListener('click', () => { dPage--; donors(); });
  $('#dNext').addEventListener('click', () => { dPage++; donors(); });
  $('#reqBody').addEventListener('click', e => {
    const b = e.target.closest('button[data-act]'); if (!b) return;
    pending = { id: b.dataset.id, act: b.dataset.act };
    $('#dlgTitle').textContent = { approve: 'Approve this request', reject: 'Reject this request', fulfill: 'Mark as fulfilled' }[pending.act];
    $('#dlgHint').textContent = pending.act === 'reject' ? 'A reason is required and is shown to the requester.' : 'Optional remark shown to the requester.';
    remark.value = ''; $('#dlgErr').textContent = ''; dlg.showModal();
  });
  $('#dlgCancel').addEventListener('click', () => dlg.close());
  $('#dlgOk').addEventListener('click', async () => {
    if (pending.act === 'reject' && !remark.value.trim()) { $('#dlgErr').textContent = 'Enter a reason before rejecting.'; return; }
    try { await api(`/admin/requests/${pending.id}/${pending.act}`, { method: 'PUT', body: { remark: remark.value.trim() } }); dlg.close(); refresh(); }
    catch (err) { $('#dlgErr').textContent = err.message; }
  });
  $('#donorBody').addEventListener('click', async e => {
    const b = e.target.closest('button[data-donor]'); if (!b) return;
    try { await api(`/admin/donors/${b.dataset.donor}/${b.dataset.to}`, { method: 'PUT' }); donors(); } catch (err) { banner(err.message); }
  });
  refresh();
};

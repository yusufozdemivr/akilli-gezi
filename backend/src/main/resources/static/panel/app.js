/* Akıllı Gezi web paneli: acenta, rehber, tarih uzmanı ve yönetici ekranları. Bağımlılıksız. */
'use strict';

const API = '/api/v1';
const DEMO_PASSWORD = 'Demo1234!';
const DEMO_ACCOUNTS = [
  ['acenta@demo.com', 'Acenta (doğrulanmış)'], ['acenta2@demo.com', 'Acenta (doğrulanmamış)'],
  ['uzman@demo.com', 'Tarih uzmanı 1'], ['uzman2@demo.com', 'Tarih uzmanı 2'],
  ['rehber@demo.com', 'Rehber'], ['admin@demo.com', 'Yönetici'],
];

const LABELS = {
  category: { RELIGIOUS: 'Dini yapı', PALACE: 'Saray', MUSEUM: 'Müze', BAZAAR: 'Çarşı', MONUMENT: 'Anıt', CISTERN: 'Sarnıç' },
  era: { ROMAN: 'Roma', BYZANTINE: 'Bizans', GENOESE: 'Ceneviz', OTTOMAN: 'Osmanlı', REPUBLIC: 'Cumhuriyet' },
  placeStatus: { DRAFT: ['Taslak', 'grey'], IN_REVIEW: ['İncelemede', 'gold'], CHANGES_REQUESTED: ['Revizyon istendi', 'bad'], PUBLISHED: ['Yayında', 'ok'], REJECTED: ['Reddedildi', 'bad'] },
  tourStatus: { DRAFT: ['Taslak', 'grey'], PUBLISHED: ['Yayında', 'ok'] },
  bookingStatus: { PENDING_PAYMENT: ['Ödeme bekliyor', 'gold'], CONFIRMED: ['Onaylı', 'ok'], EXPIRED: ['Süresi doldu', 'grey'], CANCELLED: ['İptal', 'grey'], REFUNDED: ['İade edildi', 'grey'], COMPLETED: ['Tamamlandı', ''] },
  sourceType: { PRIMARY: 'Birincil', PEER_REVIEWED: 'Hakemli', INSTITUTIONAL: 'Kurumsal', OTHER: 'Diğer' },
  decision: { APPROVE: 'Onay', REQUEST_CHANGES: 'Revizyon', REJECT: 'Ret' },
};
const LANGS = ['tr', 'en', 'de', 'fr', 'es', 'ar'];

// ------------------------------------------------------------------ durum
const state = { token: null, user: null, tab: null, cache: {} };
try { state.token = localStorage.getItem('ag_token'); state.user = JSON.parse(localStorage.getItem('ag_user') || 'null'); } catch (e) { /* depolama yok */ }

function saveSession() {
  try {
    if (state.token) { localStorage.setItem('ag_token', state.token); localStorage.setItem('ag_user', JSON.stringify(state.user)); }
    else { localStorage.removeItem('ag_token'); localStorage.removeItem('ag_user'); }
  } catch (e) { /* depolama yok */ }
}

// ------------------------------------------------------------------ yardımcılar
const $app = document.getElementById('app');
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const chip = (map, key) => { const [t, c] = map[key] || [key, 'grey']; return `<span class="chip ${c}">${esc(t)}</span>`; };
const money = (v, cur) => `${Number(v).toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ${esc(cur)}`;
const dt = (s) => s ? new Date(s).toLocaleString('tr-TR', { dateStyle: 'medium', timeStyle: 'short' }) : '–';
const opts = (map, sel) => Object.entries(map).map(([k, v]) => `<option value="${k}" ${k === sel ? 'selected' : ''}>${esc(v)}</option>`).join('');

let toastTimer;
function toast(msg, isError) {
  const t = document.getElementById('toast');
  t.textContent = msg; t.className = 'toast' + (isError ? ' error' : ''); t.hidden = false;
  clearTimeout(toastTimer); toastTimer = setTimeout(() => { t.hidden = true; }, 4500);
}

async function api(path, { method = 'GET', body } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (state.token) headers.Authorization = 'Bearer ' + state.token;
  const res = await fetch(API + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  if (res.status === 401 && state.token) { logout(); throw new Error('Oturum süresi doldu, tekrar giriş yapın'); }
  if (res.status === 204) return null;
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) throw new Error((data && data.message) || `HTTP ${res.status}`);
  return data;
}

/** Bir işlemi çalıştırır, hatayı toast ile gösterir, başarıda isteğe bağlı mesaj ve yeniden çizim yapar. */
async function run(fn, okMsg) {
  try { await fn(); if (okMsg) toast(okMsg); await render(); } catch (e) { toast(e.message, true); }
}

function logout() { state.token = null; state.user = null; state.tab = null; saveSession(); render(); }

// ------------------------------------------------------------------ giriş
function renderLogin() {
  document.getElementById('who').innerHTML = '';
  $app.innerHTML = `
    <div class="login card">
      <p class="eyebrow">Panel girişi</p>
      <h2>Acenta, rehber, uzman ve yönetici</h2>
      <form id="loginForm">
        <div class="field"><label>E-posta</label><input name="email" type="email" required></div>
        <div class="field"><label>Şifre</label><input name="password" type="password" required></div>
        <button class="btn" type="submit">Giriş yap</button>
      </form>
      <div class="sub">
        <p class="muted small">Demo hesapları (şifre: ${DEMO_PASSWORD})</p>
        <div class="demo-list">${DEMO_ACCOUNTS.map(([e, l]) => `<button class="btn ghost sm" data-act="demoLogin" data-email="${e}">${esc(l)}</button>`).join('')}</div>
      </div>
    </div>`;
  document.getElementById('loginForm').addEventListener('submit', (ev) => {
    ev.preventDefault();
    const f = new FormData(ev.target);
    login(f.get('email'), f.get('password'));
  });
}

async function login(email, password) {
  try {
    const r = await api('/auth/login', { method: 'POST', body: { email, password } });
    state.token = r.token; state.user = r.user; state.tab = null; saveSession();
    await render();
  } catch (e) { toast(e.message, true); }
}

// ------------------------------------------------------------------ ana çizim
const ROLE_TABS = {
  AGENCY_ADMIN: [['tours', 'Turlar'], ['newTour', 'Yeni tur'], ['guides', 'Rehberler'], ['agency', 'Acenta bilgisi']],
  GUIDE: [['guideSessions', 'Seanslarım']],
  EXPERT: [['queue', 'İnceleme kuyruğu'], ['mine', 'İçeriklerim'], ['newPlace', 'Yeni içerik']],
  ADMIN: [['stats', 'Özet'], ['agencies', 'Acentalar'], ['adminGuides', 'Rehberler'], ['experts', 'Uzman ekle']],
};
const ROLE_NAMES = { AGENCY_ADMIN: 'Acenta', GUIDE: 'Rehber', EXPERT: 'Tarih uzmanı', ADMIN: 'Yönetici', TOURIST: 'Turist' };

async function render() {
  if (!state.token) return renderLogin();
  const u = state.user;
  document.getElementById('who').innerHTML = `<span>${esc(u.fullName)} · ${esc(ROLE_NAMES[u.role])}</span><button class="btn ghost sm" style="color:#f3eee3;border-color:#f3eee3" data-act="logout">Çıkış</button>`;
  const tabs = ROLE_TABS[u.role];
  if (!tabs) {
    $app.innerHTML = `<div class="card"><h2>Turist hesabı</h2><p>Turist arayüzü Flutter mobil uygulamasıdır. Bu panel acenta, rehber, uzman ve yöneticiler içindir.</p></div>`;
    return;
  }
  if (!state.tab || !tabs.some(([k]) => k === state.tab)) state.tab = tabs[0][0];
  const nav = `<nav class="tabs">${tabs.map(([k, l]) => `<button class="${k === state.tab ? 'active' : ''}" data-act="tab" data-tab="${k}">${esc(l)}</button>`).join('')}</nav>`;
  $app.innerHTML = nav + '<div id="view"><p class="muted">Yükleniyor…</p></div>';
  const view = document.getElementById('view');
  try { view.innerHTML = await VIEWS[state.tab](); bindForms(); } catch (e) { view.innerHTML = `<div class="card"><p>${esc(e.message)}</p></div>`; }
}

// ================================================================== ACENTA
const VIEWS = {};

VIEWS.tours = async () => {
  const tours = await api('/agency/tours');
  if (!tours.length) return '<div class="card"><p>Henüz tur yok. “Yeni tur” sekmesinden ekleyin.</p></div>';
  const open = state.cache.openTour;
  const parts = [];
  for (const t of tours) {
    let sessionsHtml = '';
    if (open === t.id) sessionsHtml = await sessionsBlock(t);
    parts.push(`
      <div class="card">
        <div class="card-head">
          <div>
            <h3>${esc(t.title)} ${chip(LABELS.tourStatus, t.status)}</h3>
            <p class="muted small">${esc(t.city)} · ${t.durationMin} dk · ${money(t.basePrice, t.currency)} · Diller: ${esc(t.languages.join(', ').toUpperCase())} · ${t.sessionCount} seans</p>
            <p class="small">${t.places.map((p) => `${p.seq}. ${esc(p.title)}`).join(' → ')}</p>
          </div>
          <div class="row">
            ${t.status === 'DRAFT'
              ? `<button class="btn sm" data-act="publishTour" data-id="${t.id}">Yayınla</button>`
              : `<button class="btn ghost sm" data-act="unpublishTour" data-id="${t.id}">Yayından kaldır</button>`}
            <button class="btn ghost sm" data-act="editTour" data-id="${t.id}">Düzenle</button>
            <button class="btn ghost sm" data-act="toggleSessions" data-id="${t.id}">${open === t.id ? 'Seansları gizle' : 'Seanslar'}</button>
          </div>
        </div>
        ${sessionsHtml}
      </div>`);
  }
  state.cache.tours = tours;
  return parts.join('');
};

async function sessionsBlock(tour) {
  const [sessions, guides] = await Promise.all([api(`/agency/tours/${tour.id}/sessions`), api('/agency/guides')]);
  const verifiedGuides = guides.filter((g) => g.verified);
  const rows = sessions.map(async (s) => `
    <tr>
      <td>${dt(s.startAt)}</td>
      <td>${s.seatsReserved} / ${s.capacity}<br><span class="muted small">${s.confirmedParticipants} onaylı kişi</span></td>
      <td>${esc(s.guideName || '—')}</td>
      <td>${s.completed ? '<span class="chip">Tamamlandı</span>' : (s.canComplete ? `<button class="btn sm" data-act="completeSession" data-id="${s.id}">Katılımı onayla</button>` : '<span class="muted small">Planlandı</span>')}
          <button class="btn ghost sm" data-act="showBookings" data-id="${s.id}">Rezervasyonlar</button></td>
    </tr>
    ${state.cache.openSession === s.id ? `<tr><td colspan="4" id="bookings-${s.id}">${await bookingsTable(s.id)}</td></tr>` : ''}`);
  return `
    <div class="sub">
      <h3>Seanslar</h3>
      ${sessions.length ? `<table><tr><th>Başlangıç</th><th>Doluluk</th><th>Rehber</th><th>İşlem</th></tr>${(await Promise.all(rows)).join('')}</table>` : '<p class="muted">Seans yok.</p>'}
      <form class="sub" data-form="newSession" data-tour="${tour.id}">
        <div class="grid4">
          <div class="field"><label>Başlangıç</label><input name="startAt" type="datetime-local" required></div>
          <div class="field"><label>Kapasite</label><input name="capacity" type="number" min="1" max="200" value="15" required></div>
          <div class="field"><label>Rehber (doğrulanmış)</label><select name="guideId"><option value="">— Sonra atanacak —</option>${verifiedGuides.map((g) => `<option value="${g.id}">${esc(g.fullName)}</option>`).join('')}</select></div>
          <div class="field"><label>&nbsp;</label><button class="btn" type="submit">Seans ekle</button></div>
        </div>
      </form>
    </div>`;
}

async function bookingsTable(sessionId) {
  const list = await api(`/agency/sessions/${sessionId}/bookings`);
  if (!list.length) return '<p class="muted small">Bu seansta rezervasyon yok.</p>';
  return `<table><tr><th>Kod</th><th>Turist</th><th>Kişi</th><th>Tutar</th><th>Durum</th></tr>${list.map((b) => `
    <tr><td>${esc(b.code)}</td><td>${esc(b.touristName)} ${b.countryCode ? `<span class="muted small">(${esc(b.countryCode)})</span>` : ''}</td>
    <td>${b.participants}</td><td>${money(b.totalAmount, b.currency)}</td><td>${chip(LABELS.bookingStatus, b.status)}</td></tr>`).join('')}</table>`;
}

VIEWS.newTour = async () => tourForm(state.cache.editTour || null);

async function tourForm(tour) {
  const places = await api('/places?lang=tr');
  const selected = tour ? tour.places.map((p) => p.placeId) : [];
  state.cache.pickOrder = [...selected];
  const langs = tour ? tour.languages : ['tr', 'en'];
  return `
    <form class="card" data-form="tour" data-id="${tour ? tour.id : ''}">
      <h2>${tour ? 'Turu düzenle' : 'Yeni tur'}</h2>
      <div class="field"><label>Başlık</label><input name="title" required maxlength="160" value="${esc(tour?.title)}"></div>
      <div class="field"><label>Açıklama</label><textarea name="description" required maxlength="3000">${esc(tour?.description)}</textarea></div>
      <div class="grid4">
        <div class="field"><label>Şehir</label><input name="city" required value="${esc(tour?.city || 'İstanbul')}"></div>
        <div class="field"><label>Kişi başı fiyat</label><input name="basePrice" type="number" min="0" step="0.01" required value="${esc(tour?.basePrice ?? '')}"></div>
        <div class="field"><label>Para birimi</label><select name="currency">${['TRY', 'EUR', 'USD'].map((c) => `<option ${c === (tour?.currency || 'TRY') ? 'selected' : ''}>${c}</option>`).join('')}</select></div>
        <div class="field"><label>Süre (dk)</label><input name="durationMin" type="number" min="15" max="1440" required value="${esc(tour?.durationMin ?? 180)}"></div>
      </div>
      <div class="field"><label>Tur dilleri</label><div class="checks">${LANGS.map((l) => `<label><input type="checkbox" name="lang" value="${l}" ${langs.includes(l) ? 'checked' : ''}>${l.toUpperCase()}</label>`).join('')}</div></div>
      <div class="field"><label>Güzergâh (işaretleme sırası = ziyaret sırası; yalnızca uzman onaylı mekânlar)</label>
        <div class="place-picker">${places.map((p) => `
          <label><input type="checkbox" data-pick="${p.id}" ${selected.includes(p.id) ? 'checked' : ''}>
            <span class="order-badge" id="ord-${p.id}">${selected.includes(p.id) ? selected.indexOf(p.id) + 1 : ''}</span>
            ${esc(p.title)} <span class="muted small">· ${esc(LABELS.category[p.category] || p.category)} · ${esc(LABELS.era[p.era] || p.era)}</span></label>`).join('')}
        </div>
      </div>
      <div class="row"><button class="btn" type="submit">${tour ? 'Kaydet' : 'Taslak olarak oluştur'}</button>
        ${tour ? '<button class="btn ghost" type="button" data-act="cancelEdit">Vazgeç</button>' : ''}</div>
      <p class="muted small">Tur, yalnızca acentanız yönetici tarafından doğrulandıktan sonra yayınlanabilir.</p>
    </form>`;
}

VIEWS.guides = async () => {
  const guides = await api('/agency/guides');
  return `
    <table><tr><th>Ad</th><th>E-posta</th><th>Belge no</th><th>Diller</th><th>Durum</th></tr>
    ${guides.map((g) => `<tr><td>${esc(g.fullName)}</td><td>${esc(g.email)}</td><td>${esc(g.licenseNo)}</td><td>${esc(g.languages.join(', ').toUpperCase())}</td>
      <td>${g.verified ? '<span class="chip ok">Doğrulanmış</span>' : '<span class="chip gold">Doğrulama bekliyor</span>'}</td></tr>`).join('')}
    </table>
    <form class="card sub" data-form="newGuide">
      <h3>Rehber ekle</h3>
      <div class="grid3">
        <div class="field"><label>Ad soyad</label><input name="fullName" required></div>
        <div class="field"><label>E-posta</label><input name="email" type="email" required></div>
        <div class="field"><label>Geçici şifre</label><input name="password" minlength="8" required></div>
        <div class="field"><label>Rehber belge no</label><input name="licenseNo" required></div>
        <div class="field" style="grid-column: span 2"><label>Diller</label><div class="checks">${LANGS.map((l) => `<label><input type="checkbox" name="lang" value="${l}" ${l === 'tr' ? 'checked' : ''}>${l.toUpperCase()}</label>`).join('')}</div></div>
      </div>
      <button class="btn" type="submit">Ekle</button>
      <p class="muted small">Rehber, yönetici belgeyi doğrulayana kadar seanslara atanamaz.</p>
    </form>`;
};

VIEWS.agency = async () => {
  const a = await api('/agency/me');
  return `<div class="card"><h2>${esc(a.name)}</h2>
    <p>TÜRSAB belge no: <b>${esc(a.tursabLicenseNo)}</b></p>
    <p>${a.verified ? `<span class="chip ok">Lisans doğrulandı</span> <span class="muted small">${dt(a.verifiedAt)}</span>` : '<span class="chip gold">Yönetici doğrulaması bekleniyor: tur yayınlanamaz</span>'}</p>
    <p class="muted small">${a.guides.length} rehber kayıtlı.</p></div>`;
};

// ================================================================== REHBER
VIEWS.guideSessions = async () => {
  const list = await api('/guide/sessions');
  if (!list.length) return '<div class="card"><p>Size atanmış seans yok.</p></div>';
  return `<table><tr><th>Tur</th><th>Başlangıç</th><th>Onaylı kişi</th><th>İşlem</th></tr>
    ${list.map((s) => `<tr><td>${esc(s.tourTitle)}</td><td>${dt(s.startAt)}</td><td>${s.confirmedParticipants}</td>
      <td>${s.completed ? '<span class="chip">Tamamlandı</span>' : (s.canComplete ? `<button class="btn sm" data-act="completeSession" data-id="${s.id}">Katılımı onayla</button>` : '<span class="muted small">Planlandı</span>')}</td></tr>`).join('')}
  </table>`;
};

// ================================================================== UZMAN
function placeView(p, withReview) {
  const tr = p.translations.find((t) => t.lang === 'tr') || p.translations[0] || {};
  const en = p.translations.find((t) => t.lang === 'en');
  return `
    <div class="card">
      <div class="card-head">
        <div><h3>${esc(tr.title)} ${chip(LABELS.placeStatus, p.status)}</h3>
          <p class="muted small">${esc(p.slug)} · sürüm ${p.version} · ${esc(LABELS.category[p.category] || p.category)} · ${esc(LABELS.era[p.era] || p.era)} · yazar: ${esc(p.authorName)} · ${p.latitude.toFixed(4)}, ${p.longitude.toFixed(4)} · yarıçap ${p.geofenceRadiusM} m</p></div>
        ${withReview ? '' : `<div class="row">
          ${['DRAFT', 'CHANGES_REQUESTED'].includes(p.status) ? `<button class="btn sm" data-act="submitPlace" data-id="${p.id}">İncelemeye gönder</button>` : ''}
          ${p.status !== 'IN_REVIEW' ? `<button class="btn ghost sm" data-act="editPlace" data-id="${p.id}">Düzenle</button>` : ''}
        </div>`}
      </div>
      <p><b>Özet:</b> ${esc(tr.summary)}</p>
      <div class="body-text">${esc(tr.body)}</div>
      ${en ? `<p class="small sub"><b>EN:</b> ${esc(en.title)} — ${esc(en.summary)}</p>` : '<p class="muted small sub">İngilizce çeviri yok.</p>'}
      <div class="sub"><b>Kaynaklar</b>${p.sources.length ? `<ul>${p.sources.map((s) => `<li>${esc(s.citation)} <span class="chip ${['PRIMARY', 'PEER_REVIEWED'].includes(s.sourceType) ? 'ok' : 'grey'}">${esc(LABELS.sourceType[s.sourceType])}</span> ${s.url ? `<a href="${esc(s.url)}" target="_blank" rel="noopener">bağlantı</a>` : ''}</li>`).join('')}</ul>` : '<p class="muted small">Kaynak yok.</p>'}</div>
      ${p.reviews.length ? `<div class="sub"><b>İnceleme geçmişi</b><ul>${p.reviews.map((r) => `<li>${esc(LABELS.decision[r.decision])} · ${esc(r.expertName)} · sürüm ${r.placeVersion} · ${dt(r.reviewedAt)}${r.comment ? ` — “${esc(r.comment)}”` : ''}</li>`).join('')}</ul></div>` : ''}
      ${withReview ? `
        <form class="sub" data-form="review" data-id="${p.id}">
          <div class="field"><label>Gerekçe (revizyon ve ret için zorunlu)</label><textarea name="comment" maxlength="1000"></textarea></div>
          <div class="row">
            <button class="btn" type="submit" data-decision="APPROVE">Onayla ve yayınla</button>
            <button class="btn warn" type="submit" data-decision="REQUEST_CHANGES">Revizyon iste</button>
            <button class="btn danger" type="submit" data-decision="REJECT">Reddet</button>
          </div>
        </form>` : ''}
    </div>`;
}

VIEWS.queue = async () => {
  const list = await api('/expert/places/review-queue');
  if (!list.length) return '<div class="card"><p>İncelenecek içerik yok. Kendi yazdığınız içerikler bu kuyrukta görünmez (dört göz ilkesi).</p></div>';
  return list.map((p) => placeView(p, true)).join('');
};

VIEWS.mine = async () => {
  const list = await api('/expert/places/mine');
  if (!list.length) return '<div class="card"><p>Henüz içerik yazmadınız.</p></div>';
  return list.map((p) => placeView(p, false)).join('');
};

VIEWS.newPlace = async () => placeForm(state.cache.editPlace || null);

function sourceRow(s = {}) {
  return `<div class="grid3 source-row">
    <div class="field"><label>Atıf</label><input name="s_citation" value="${esc(s.citation)}" placeholder="Yazar, eser, yıl, sayfa"></div>
    <div class="field"><label>URL (isteğe bağlı)</label><input name="s_url" value="${esc(s.url)}"></div>
    <div class="field"><label>Tür</label><select name="s_type">${opts(LABELS.sourceType, s.sourceType || 'PEER_REVIEWED')}</select></div>
  </div>`;
}

function placeForm(p) {
  const tr = p?.translations.find((t) => t.lang === 'tr') || {};
  const en = p?.translations.find((t) => t.lang === 'en') || {};
  const sources = p?.sources?.length ? p.sources : [{}];
  return `
    <form class="card" data-form="place" data-id="${p ? p.id : ''}">
      <h2>${p ? 'İçeriği düzenle' : 'Yeni mekân içeriği'}</h2>
      ${p?.status === 'PUBLISHED' ? '<p class="chip gold">Yayındaki içerik düzenlenirse sürüm artar ve yeniden incelemeye girmesi gerekir.</p>' : ''}
      <div class="grid4">
        <div class="field"><label>Slug</label><input name="slug" required pattern="[a-z0-9\\-]{3,120}" value="${esc(p?.slug)}" placeholder="kucuk-ayasofya"></div>
        <div class="field"><label>Kategori</label><select name="category">${opts(LABELS.category, p?.category)}</select></div>
        <div class="field"><label>Dönem</label><select name="era">${opts(LABELS.era, p?.era)}</select></div>
        <div class="field"><label>Ziyaret süresi (dk)</label><input name="visitMin" type="number" min="5" max="480" value="${esc(p?.visitMin ?? 30)}"></div>
        <div class="field"><label>Enlem</label><input name="latitude" type="number" step="0.000001" required value="${esc(p?.latitude ?? '')}"></div>
        <div class="field"><label>Boylam</label><input name="longitude" type="number" step="0.000001" required value="${esc(p?.longitude ?? '')}"></div>
        <div class="field"><label>Geofence yarıçapı (m)</label><input name="geofenceRadiusM" type="number" min="30" max="1000" value="${esc(p?.geofenceRadiusM ?? 150)}"></div>
      </div>
      <h3 class="sub">Türkçe (zorunlu)</h3>
      <div class="field"><label>Başlık</label><input name="tr_title" required value="${esc(tr.title)}"></div>
      <div class="field"><label>Özet (bildirimde ve rotada gösterilir)</label><textarea name="tr_summary" required maxlength="600">${esc(tr.summary)}</textarea></div>
      <div class="field"><label>Metin</label><textarea name="tr_body" required maxlength="6000" style="min-height:140px">${esc(tr.body)}</textarea></div>
      <h3 class="sub">İngilizce (isteğe bağlı)</h3>
      <div class="field"><label>Title</label><input name="en_title" value="${esc(en.title)}"></div>
      <div class="field"><label>Summary</label><textarea name="en_summary" maxlength="600">${esc(en.summary)}</textarea></div>
      <div class="field"><label>Body</label><textarea name="en_body" maxlength="6000">${esc(en.body)}</textarea></div>
      <h3 class="sub">Kaynaklar</h3>
      <p class="muted small">İncelemeye göndermek için en az bir birincil veya hakemli kaynak gerekir.</p>
      <div id="sources">${sources.map(sourceRow).join('')}</div>
      <div class="row"><button class="btn ghost sm" type="button" data-act="addSource">+ Kaynak</button></div>
      <div class="row sub"><button class="btn" type="submit">${p ? 'Kaydet' : 'Taslak olarak kaydet'}</button>
        ${p ? '<button class="btn ghost" type="button" data-act="cancelEdit">Vazgeç</button>' : ''}</div>
    </form>`;
}

// ================================================================== YÖNETİCİ
VIEWS.stats = async () => {
  const s = await api('/admin/stats');
  const b = s.bookingsByStatus;
  const cards = [['Kullanıcı', s.users], ['Turist', s.tourists], ['Yayındaki mekân', s.placesPublished], ['İncelemede', s.placesInReview],
    ['Yayındaki tur', s.toursPublished], ['Onaylı rez.', b.CONFIRMED], ['Tamamlanan rez.', b.COMPLETED], ['Brüt ciro', money(s.grossRevenueTRY, 'TRY')]];
  return `<div class="grid4">${cards.map(([l, v]) => `<div class="stat"><span class="muted small">${l}</span><b>${v}</b></div>`).join('')}</div>
    <div class="card sub"><h3>Rezervasyon durumları</h3><p>${Object.entries(b).map(([k, v]) => `${chip(LABELS.bookingStatus, k)} ${v}`).join(' &nbsp; ')}</p></div>`;
};

VIEWS.agencies = async () => {
  const list = await api('/admin/agencies');
  return `<table><tr><th>Acenta</th><th>TÜRSAB no</th><th>Sahibi</th><th>Tur</th><th>Durum</th><th></th></tr>
    ${list.map((a) => `<tr><td>${esc(a.name)}</td><td>${esc(a.tursabLicenseNo)}</td><td>${esc(a.ownerName)}<br><span class="muted small">${esc(a.ownerEmail)}</span></td><td>${a.tourCount}</td>
      <td>${a.verified ? '<span class="chip ok">Doğrulanmış</span>' : '<span class="chip gold">Bekliyor</span>'}</td>
      <td>${a.verified ? `<button class="btn ghost sm" data-act="verifyAgency" data-id="${a.id}" data-v="false">Doğrulamayı kaldır</button>` : `<button class="btn sm" data-act="verifyAgency" data-id="${a.id}" data-v="true">Lisansı doğrula</button>`}</td></tr>`).join('')}
  </table><p class="muted small">Gerçek sistemde doğrulama TÜRSAB belge sorgusu ile yapılır.</p>`;
};

VIEWS.adminGuides = async () => {
  const list = await api('/admin/guides');
  return `<table><tr><th>Rehber</th><th>Acenta</th><th>Belge no</th><th>Diller</th><th>Durum</th><th></th></tr>
    ${list.map((g) => `<tr><td>${esc(g.fullName)}<br><span class="muted small">${esc(g.email)}</span></td><td>${esc(g.agencyName || 'Serbest')}</td><td>${esc(g.licenseNo)}</td><td>${esc(g.languages.toUpperCase())}</td>
      <td>${g.verified ? '<span class="chip ok">Doğrulanmış</span>' : '<span class="chip gold">Bekliyor</span>'}</td>
      <td>${g.verified ? `<button class="btn ghost sm" data-act="verifyGuide" data-id="${g.id}" data-v="false">Kaldır</button>` : `<button class="btn sm" data-act="verifyGuide" data-id="${g.id}" data-v="true">Doğrula</button>`}</td></tr>`).join('')}
  </table>`;
};

VIEWS.experts = async () => `
  <form class="card" data-form="newExpert">
    <h2>Tarih uzmanı hesabı oluştur</h2>
    <div class="grid3">
      <div class="field"><label>Ad soyad / unvan</label><input name="fullName" required></div>
      <div class="field"><label>E-posta</label><input name="email" type="email" required></div>
      <div class="field"><label>Geçici şifre</label><input name="password" minlength="8" required></div>
    </div>
    <button class="btn" type="submit">Oluştur</button>
  </form>`;

// ------------------------------------------------------------------ eylemler (tıklama)
const ACTIONS = {
  demoLogin: (d) => login(d.email, DEMO_PASSWORD),
  logout: () => logout(),
  tab: (d) => { state.tab = d.tab; state.cache.editTour = null; state.cache.editPlace = null; render(); },
  publishTour: (d) => run(() => api(`/agency/tours/${d.id}/publish`, { method: 'POST' }), 'Tur yayınlandı'),
  unpublishTour: (d) => run(() => api(`/agency/tours/${d.id}/unpublish`, { method: 'POST' }), 'Tur yayından kaldırıldı'),
  toggleSessions: (d) => { const id = Number(d.id); state.cache.openTour = state.cache.openTour === id ? null : id; state.cache.openSession = null; render(); },
  showBookings: (d) => { const id = Number(d.id); state.cache.openSession = state.cache.openSession === id ? null : id; render(); },
  editTour: (d) => { state.cache.editTour = state.cache.tours.find((t) => t.id === Number(d.id)); state.tab = 'newTour'; render(); },
  cancelEdit: () => { state.cache.editTour = null; state.cache.editPlace = null; state.tab = state.user.role === 'EXPERT' ? 'mine' : 'tours'; render(); },
  completeSession: (d) => run(async () => { const r = await api(`/sessions/${d.id}/complete`, { method: 'POST' }); toast(`${r.completedBookings} rezervasyon tamamlandı`); }),
  submitPlace: (d) => run(() => api(`/expert/places/${d.id}/submit`, { method: 'POST' }), 'İncelemeye gönderildi'),
  editPlace: (d) => run(async () => { state.cache.editPlace = await api(`/expert/places/${d.id}`); state.tab = 'newPlace'; }),
  addSource: () => document.getElementById('sources').insertAdjacentHTML('beforeend', sourceRow()),
  verifyAgency: (d) => run(() => api(`/admin/agencies/${d.id}/verify?verified=${d.v}`, { method: 'POST' }), 'Güncellendi'),
  verifyGuide: (d) => run(() => api(`/admin/guides/${d.id}/verify?verified=${d.v}`, { method: 'POST' }), 'Güncellendi'),
};

document.addEventListener('click', (ev) => {
  const el = ev.target.closest('[data-act]');
  if (el && ACTIONS[el.dataset.act]) { ev.preventDefault(); ACTIONS[el.dataset.act](el.dataset, el); }
});

// Rota seçicide işaretleme sırasını izle
document.addEventListener('change', (ev) => {
  const id = ev.target.dataset && ev.target.dataset.pick;
  if (!id) return;
  const n = Number(id);
  const order = state.cache.pickOrder || [];
  const i = order.indexOf(n);
  if (ev.target.checked && i < 0) order.push(n);
  if (!ev.target.checked && i >= 0) order.splice(i, 1);
  state.cache.pickOrder = order;
  document.querySelectorAll('[id^="ord-"]').forEach((b) => { const pid = Number(b.id.slice(4)); const k = order.indexOf(pid); b.textContent = k >= 0 ? k + 1 : ''; });
});

// ------------------------------------------------------------------ formlar
let lastSubmitter = null;
document.addEventListener('click', (ev) => { if (ev.target.matches('button[type="submit"]')) lastSubmitter = ev.target; }, true);

const FORMS = {
  newSession: (f, form) => api(`/agency/tours/${form.dataset.tour}/sessions`, { method: 'POST', body: {
    startAt: f.get('startAt'), capacity: Number(f.get('capacity')), guideId: f.get('guideId') ? Number(f.get('guideId')) : null } })
    .then(() => toast('Seans eklendi')),

  tour: async (f, form) => {
    const body = {
      title: f.get('title'), description: f.get('description'), city: f.get('city'), basePrice: Number(f.get('basePrice')),
      currency: f.get('currency'), durationMin: Number(f.get('durationMin')), languages: f.getAll('lang'), placeIds: state.cache.pickOrder || [],
    };
    if (!body.languages.length) throw new Error('En az bir tur dili seçin');
    const id = form.dataset.id;
    await api(id ? `/agency/tours/${id}` : '/agency/tours', { method: id ? 'PUT' : 'POST', body });
    toast(id ? 'Tur güncellendi' : 'Tur taslak olarak oluşturuldu');
    state.cache.editTour = null; state.tab = 'tours';
  },

  newGuide: (f) => api('/agency/guides', { method: 'POST', body: {
    fullName: f.get('fullName'), email: f.get('email'), password: f.get('password'), licenseNo: f.get('licenseNo'), languages: f.getAll('lang') } })
    .then(() => toast('Rehber eklendi; yönetici doğrulaması bekleniyor')),

  place: async (f, form) => {
    const translations = [{ lang: 'tr', title: f.get('tr_title'), summary: f.get('tr_summary'), body: f.get('tr_body') }];
    if (f.get('en_title') || f.get('en_summary') || f.get('en_body')) {
      if (!f.get('en_title') || !f.get('en_summary') || !f.get('en_body')) throw new Error('İngilizce çeviri için üç alanı da doldurun ya da hepsini boş bırakın');
      translations.push({ lang: 'en', title: f.get('en_title'), summary: f.get('en_summary'), body: f.get('en_body') });
    }
    const cit = f.getAll('s_citation'), url = f.getAll('s_url'), typ = f.getAll('s_type');
    const sources = cit.map((c, i) => ({ citation: c.trim(), url: url[i] || null, sourceType: typ[i] })).filter((s) => s.citation);
    const body = {
      slug: f.get('slug'), category: f.get('category'), era: f.get('era'), latitude: Number(f.get('latitude')), longitude: Number(f.get('longitude')),
      geofenceRadiusM: Number(f.get('geofenceRadiusM')), visitMin: Number(f.get('visitMin')), translations, sources,
    };
    const id = form.dataset.id;
    await api(id ? `/expert/places/${id}` : '/expert/places', { method: id ? 'PUT' : 'POST', body });
    toast(id ? 'İçerik kaydedildi (taslak)' : 'Taslak oluşturuldu');
    state.cache.editPlace = null; state.tab = 'mine';
  },

  review: (f, form) => {
    const decision = lastSubmitter && lastSubmitter.dataset.decision;
    return api(`/expert/places/${form.dataset.id}/reviews`, { method: 'POST', body: { decision, comment: f.get('comment') || null } })
      .then(() => toast('Karar kaydedildi: ' + LABELS.decision[decision]));
  },

  newExpert: (f) => api('/admin/experts', { method: 'POST', body: { fullName: f.get('fullName'), email: f.get('email'), password: f.get('password') } })
    .then(() => toast('Uzman hesabı oluşturuldu')),
};

function bindForms() {
  document.querySelectorAll('form[data-form]').forEach((form) => {
    form.addEventListener('submit', (ev) => {
      ev.preventDefault();
      const handler = FORMS[form.dataset.form];
      run(() => handler(new FormData(form), form));
    });
  });
}

render();

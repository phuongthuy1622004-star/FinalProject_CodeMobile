/* =====================================================
   ROOFI Admin Dashboard — Application Logic
   API Base: http://localhost:3003
   ===================================================== */

'use strict';

// ── State ──────────────────────────────────────────────
const state = {
  apiBase: 'http://localhost:3003',
  products: [],
  orders: [],
  users: [],
  blogs: [],
  reviews: [],
  currentOrderId: null,
  currentPage: 'dashboard',
};

// ── Helpers ────────────────────────────────────────────
const $ = id => document.getElementById(id);

function fmt(n) {
  if (n === undefined || n === null || n === '') return '—';
  return Number(n).toLocaleString('vi-VN') + ' ₫';
}

function fmtDate(str) {
  if (!str) return '—';
  try {
    return new Intl.DateTimeFormat('vi-VN', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    }).format(new Date(str));
  } catch { return str; }
}

function orderStatusBadge(s) {
  const map = {
    pending:   { cls: 'badge-warning',  label: '⏳ Chờ xác nhận' },
    confirmed: { cls: 'badge-info',     label: '✅ Đã xác nhận'  },
    shipping:  { cls: 'badge-accent',   label: '🚚 Đang giao'    },
    delivered: { cls: 'badge-success',  label: '📦 Đã giao'      },
    cancelled: { cls: 'badge-danger',   label: '❌ Đã hủy'       },
  };
  const d = map[s] || { cls: 'badge-muted', label: s || '—' };
  return `<span class="badge ${d.cls}">${d.label}</span>`;
}

function roleBadge(r) {
  return r === 'admin'
    ? '<span class="badge badge-accent">👑 Admin</span>'
    : '<span class="badge badge-muted">👤 User</span>';
}

function activeBadge(v) {
  return v !== false
    ? '<span class="badge badge-success">● Hoạt động</span>'
    : '<span class="badge badge-danger">● Đã khóa</span>';
}

function starsHtml(n) {
  const r = Math.round(Number(n) || 0);
  return '★'.repeat(r) + '☆'.repeat(Math.max(0, 5 - r));
}

function escHtml(str) {
  if (!str) return '';
  return String(str).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}

// ── Toast ──────────────────────────────────────────────
function toast(msg, type = 'info') {
  const icons = { success: '✅', error: '❌', info: 'ℹ️', warning: '⚠️' };
  const el = document.createElement('div');
  el.className = `toast ${type}`;
  el.innerHTML = `<span>${icons[type] || 'ℹ️'}</span><span>${msg}</span>`;
  $('toast-container').appendChild(el);
  setTimeout(() => {
    el.style.animation = 'toastOut 0.3s ease forwards';
    setTimeout(() => el.remove(), 300);
  }, 3500);
}

// ── API ────────────────────────────────────────────────
async function api(path, opts = {}) {
  try {
    const res = await fetch(state.apiBase + path, {
      headers: { 'Content-Type': 'application/json', ...opts.headers },
      ...opts,
      body: opts.body ? JSON.stringify(opts.body) : undefined,
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || `HTTP ${res.status}`);
    return data;
  } catch (err) {
    throw err;
  }
}

// ── Server Status ──────────────────────────────────────
async function checkServer() {
  const dot  = $('status-dot');
  const text = $('status-text');
  text.textContent = 'Đang kết nối...';
  dot.className = 'status-dot';
  try {
    const r = await fetch(state.apiBase + '/', { signal: AbortSignal.timeout(4000) });
    if (r.ok) {
      dot.className = 'status-dot online';
      text.textContent = 'Đã kết nối';
      return true;
    }
    throw new Error('not ok');
  } catch {
    dot.className = 'status-dot offline';
    text.textContent = 'Mất kết nối';
    return false;
  }
}

async function reconnect() {
  state.apiBase = $('api-base-url').value.trim().replace(/\/$/, '');
  const ok = await checkServer();
  if (ok) {
    toast('Kết nối thành công!', 'success');
    loadAll();
  } else {
    toast('Không thể kết nối đến server. Kiểm tra lại URL và đảm bảo server đang chạy.', 'error');
  }
}

// ── Navigation ─────────────────────────────────────────
function navigate(page) {
  state.currentPage = page;

  document.querySelectorAll('.nav-item').forEach(el => el.classList.remove('active'));
  const navEl = $(`nav-${page}`);
  if (navEl) navEl.classList.add('active');

  document.querySelectorAll('.page').forEach(el => el.classList.remove('active'));
  const pageEl = $(`page-${page}`);
  if (pageEl) pageEl.classList.add('active');

  const titles = {
    dashboard: 'Dashboard',
    products:  'Quản lý Sản phẩm',
    orders:    'Quản lý Đơn hàng',
    users:     'Quản lý Người dùng',
    blogs:     'Quản lý Blog',
    reviews:   'Quản lý Đánh giá',
  };
  $('page-title').textContent = titles[page] || page;

  // Close sidebar on mobile
  if (window.innerWidth <= 768) {
    $('sidebar').classList.remove('open');
  }
}

function toggleSidebar() {
  $('sidebar').classList.toggle('open');
}

// ── Modals ─────────────────────────────────────────────
function openModal(id) {
  const el = $(id);
  if (el) { el.classList.add('open'); el.style.display = 'flex'; }
}

function closeModal(id) {
  const el = $(id);
  if (el) { el.classList.remove('open'); el.style.display = 'none'; }
}

// Close modal on backdrop click
document.addEventListener('click', e => {
  if (e.target.classList.contains('modal-overlay') && e.target.classList.contains('open')) {
    e.target.classList.remove('open');
    e.target.style.display = 'none';
  }
});

// ── Load All Data ──────────────────────────────────────
async function loadAll() {
  await Promise.allSettled([
    loadProducts(),
    loadOrders(),
    loadUsers(),
    loadBlogs(),
    loadReviews(),
  ]);
  renderDashboard();
}

// ============================================================
// PRODUCTS
// ============================================================
async function loadProducts() {
  try {
    const res = await api('/products');
    state.products = res.data || [];
    renderProducts(state.products);
    $('count-products').textContent = state.products.length;
  } catch (err) {
    $('products-body').innerHTML = `<tr><td colspan="8" class="loading-cell">❌ Lỗi: ${escHtml(err.message)}</td></tr>`;
    $('count-products').textContent = '?';
  }
}

function categoryLabel(id) {
  const map = {
    casual: '👕 Casual', streetwear: '🧥 Streetwear', hobo: '🧳 Hobo',
    minimal: '✂️ Minimal', accessories: '👓 Phụ kiện', shoes: '👟 Giày'
  };
  return map[id] || id || '—';
}

function renderProducts(list) {
  const tbody = $('products-body');
  if (!list.length) {
    tbody.innerHTML = '<tr><td colspan="8" class="loading-cell">Chưa có sản phẩm nào</td></tr>';
    return;
  }

  tbody.innerHTML = list.map(p => {
    const img = Array.isArray(p.Images) && p.Images.length
      ? `<img class="thumb" src="${escHtml(p.Images[0])}" alt="" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'" /><div class="thumb-placeholder" style="display:none">📦</div>`
      : `<div class="thumb-placeholder">📦</div>`;
    const active = p.IsActive !== false
      ? '<span class="badge badge-success">● Kích hoạt</span>'
      : '<span class="badge badge-muted">● Ẩn</span>';
    return `
      <tr>
        <td>${img}</td>
        <td><code style="font-size:0.78rem;color:var(--accent-light)">${escHtml(p.ProductId)}</code></td>
        <td>
          <div style="font-weight:600;max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${escHtml(p.ProductName)}</div>
          ${p.IsFeatured ? '<span class="badge badge-warning" style="margin-top:4px">⭐ Nổi bật</span>' : ''}
        </td>
        <td>
          <div style="font-weight:700;color:var(--accent-light)">${fmt(p.Price)}</div>
          ${p.OriginalPrice && p.OriginalPrice !== p.Price ? `<div style="font-size:0.75rem;color:var(--text-muted);text-decoration:line-through">${fmt(p.OriginalPrice)}</div>` : ''}
        </td>
        <td>
          <span style="font-weight:600;color:${p.StockQuantity > 0 ? 'var(--success)' : 'var(--danger)'}">${p.StockQuantity ?? 0}</span>
        </td>
        <td><span class="badge badge-muted">${categoryLabel(p.CategoryId)}</span></td>
        <td>
          <div class="stars" style="font-size: 0.8rem">${starsHtml(avgRating)}</div>
          <div style="font-size: 0.72rem; color: var(--text-muted)">${avgRating} (${productReviews.length})</div>
        </td>
        <td>${active}</td>
        <td>
          <div class="action-btns">
            <button class="btn-icon btn-icon-edit" onclick="editProduct('${escHtml(p.ProductId)}')" title="Sửa">✏️</button>
            <button class="btn-icon btn-icon-delete" onclick="confirmDelete('product','${escHtml(p.ProductId)}')" title="Xóa">🗑️</button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

function filterProducts() {
  const q = $('product-search').value.toLowerCase();
  const filtered = state.products.filter(p =>
    (p.ProductName || '').toLowerCase().includes(q) ||
    (p.ProductId   || '').toLowerCase().includes(q) ||
    (p.CategoryId  || '').toLowerCase().includes(q)
  );
  renderProducts(filtered);
}

function editProduct(id) {
  const p = state.products.find(x => x.ProductId === id);
  if (!p) return;
  $('product-modal-title').textContent = 'Sửa sản phẩm';
  $('product-id-field').value       = id;
  $('product-ProductId').value      = p.ProductId || '';
  $('product-ProductId').disabled   = true;
  $('product-CategoryId').value     = p.CategoryId || '';
  $('product-ProductName').value    = p.ProductName || '';
  $('product-OriginalPrice').value  = p.OriginalPrice ?? '';
  $('product-Price').value          = p.Price ?? '';
  $('product-StockQuantity').value  = p.StockQuantity ?? '';
  $('product-IsActive').value       = String(p.IsActive !== false);
  $('product-IsFeatured').value     = String(!!p.IsFeatured);
  $('product-Images').value         = Array.isArray(p.Images) ? p.Images.join('\n') : '';
  $('product-Description').value    = p.Description || '';
  openModal('product-modal');
}

function openAddProduct() {
  $('product-modal-title').textContent = 'Thêm sản phẩm';
  $('product-id-field').value = '';
  $('product-ProductId').disabled = false;
  ['ProductId','CategoryId','ProductName','OriginalPrice','Price','StockQuantity','Images','Description'].forEach(f => {
    $(`product-${f}`).value = '';
  });
  $('product-IsActive').value = 'true';
  $('product-IsFeatured').value = 'false';
  openModal('product-modal');
}

async function saveProduct() {
  const editId = $('product-id-field').value;
  const body = {
    ProductId:     $('product-ProductId').value.trim(),
    CategoryId:    $('product-CategoryId').value.trim(),
    ProductName:   $('product-ProductName').value.trim(),
    OriginalPrice: Number($('product-OriginalPrice').value) || 0,
    Price:         Number($('product-Price').value) || 0,
    StockQuantity: Number($('product-StockQuantity').value) || 0,
    IsActive:      $('product-IsActive').value === 'true',
    IsFeatured:    $('product-IsFeatured').value === 'true',
    Images:        $('product-Images').value.split('\n').map(s => s.trim()).filter(Boolean),
    Description:   $('product-Description').value.trim(),
  };

  if (!body.ProductName) { toast('Vui lòng nhập tên sản phẩm', 'warning'); return; }

  try {
    if (editId) {
      await api(`/products/${editId}`, { method: 'PUT', body });
      toast('Cập nhật sản phẩm thành công!', 'success');
    } else {
      if (!body.ProductId) { toast('Vui lòng nhập Product ID', 'warning'); return; }
      await api('/products', { method: 'POST', body });
      toast('Thêm sản phẩm thành công!', 'success');
    }
    closeModal('product-modal');
    await loadProducts();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

// Fix the "+" button
document.getElementById('nav-products') && (() => {})();
// Will wire via onclick in HTML directly

// ============================================================
// ORDERS
// ============================================================
async function loadOrders() {
  try {
    const res = await api('/orders');
    state.orders = res.data || [];
    renderOrders(state.orders);
    $('count-orders').textContent = state.orders.length;
    const revenue = state.orders
      .filter(o => o.Status !== 'cancelled')
      .reduce((s, o) => s + (Number(o.TotalAmount) || 0), 0);
    $('count-revenue').textContent = fmt(revenue);
  } catch (err) {
    $('orders-body').innerHTML = `<tr><td colspan="8" class="loading-cell">❌ Lỗi: ${escHtml(err.message)}</td></tr>`;
  }
}

function renderOrders(list) {
  const tbody = $('orders-body');
  if (!list.length) {
    tbody.innerHTML = '<tr><td colspan="8" class="loading-cell">Chưa có đơn hàng nào</td></tr>';
    return;
  }

  tbody.innerHTML = list.map(o => `
    <tr>
      <td><code style="font-size:0.78rem;color:var(--accent-light)">${escHtml(o.OrderId)}</code></td>
      <td><div style="font-weight:600">${escHtml(o.FullName || '—')}</div><div style="font-size:0.75rem;color:var(--text-muted)">${escHtml(o.Phone || '')}</div></td>
      <td style="font-size:0.82rem;color:var(--text-secondary)">${escHtml(o.Email || '—')}</td>
      <td><strong style="color:var(--accent-light)">${fmt(o.TotalAmount)}</strong></td>
      <td><span class="badge badge-muted">${escHtml(o.PaymentMethod || 'cod').toUpperCase()}</span></td>
      <td>${orderStatusBadge(o.Status)}</td>
      <td style="font-size:0.78rem;color:var(--text-secondary)">${fmtDate(o.CreatedAt)}</td>
      <td>
        <div class="action-btns">
          <button class="btn-icon btn-icon-view" onclick="viewOrder('${escHtml(o.OrderId)}')" title="Xem">👁️</button>
          <button class="btn-icon btn-icon-delete" onclick="confirmDelete('order','${escHtml(o.OrderId)}')" title="Xóa">🗑️</button>
        </div>
      </td>
    </tr>`).join('');
}

function filterOrders() {
  const q      = ($('order-search').value || '').toLowerCase();
  const status = $('order-status-filter').value;
  const filtered = state.orders.filter(o => {
    const matchQ = !q ||
      (o.OrderId  || '').toLowerCase().includes(q) ||
      (o.FullName || '').toLowerCase().includes(q) ||
      (o.Email    || '').toLowerCase().includes(q);
    const matchS = !status || o.Status === status;
    return matchQ && matchS;
  });
  renderOrders(filtered);
}

function viewOrder(id) {
  const o = state.orders.find(x => x.OrderId === id);
  if (!o) return;
  state.currentOrderId = id;

  const items = Array.isArray(o.Items) ? o.Items : [];
  const itemRows = items.map(it => `
    <tr>
      <td>${escHtml(it.productName || it.ProductName || it.name || '?')}</td>
      <td>${it.quantity || it.Quantity || 1}</td>
      <td>${fmt(it.price || it.Price || 0)}</td>
      <td>${fmt((it.price || it.Price || 0) * (it.quantity || it.Quantity || 1))}</td>
    </tr>`).join('');

  $('order-detail-body').innerHTML = `
    <div class="order-detail-grid">
      <div class="order-detail-item"><span class="label">Mã đơn hàng</span><span class="value" style="color:var(--accent-light);font-weight:700">${escHtml(o.OrderId)}</span></div>
      <div class="order-detail-item"><span class="label">Trạng thái</span><span class="value">${orderStatusBadge(o.Status)}</span></div>
      <div class="order-detail-item"><span class="label">Khách hàng</span><span class="value">${escHtml(o.FullName || '—')}</span></div>
      <div class="order-detail-item"><span class="label">Email</span><span class="value">${escHtml(o.Email || '—')}</span></div>
      <div class="order-detail-item"><span class="label">Điện thoại</span><span class="value">${escHtml(o.Phone || '—')}</span></div>
      <div class="order-detail-item"><span class="label">PT thanh toán</span><span class="value">${escHtml((o.PaymentMethod || 'cod').toUpperCase())}</span></div>
      <div class="order-detail-item" style="grid-column:1/-1"><span class="label">Địa chỉ giao hàng</span><span class="value">${escHtml(o.ShippingAddress || '—')}</span></div>
      ${o.Note ? `<div class="order-detail-item" style="grid-column:1/-1"><span class="label">Ghi chú</span><span class="value">${escHtml(o.Note)}</span></div>` : ''}
      <div class="order-detail-item"><span class="label">Ngày đặt</span><span class="value">${fmtDate(o.CreatedAt)}</span></div>
    </div>

    <h4 style="margin-bottom:12px;font-size:0.88rem;color:var(--text-secondary);text-transform:uppercase;letter-spacing:0.5px">🛒 Sản phẩm đặt hàng</h4>
    <table class="order-items-table">
      <thead><tr><th>Sản phẩm</th><th>SL</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead>
      <tbody>${itemRows || '<tr><td colspan="4" style="padding:10px;color:var(--text-muted)">—</td></tr>'}</tbody>
    </table>

    <div style="margin-top:16px;text-align:right;display:flex;flex-direction:column;gap:6px;align-items:flex-end">
      <div style="font-size:0.83rem;color:var(--text-secondary)">Tạm tính: <strong style="color:var(--text-primary)">${fmt(o.SubTotal)}</strong></div>
      <div style="font-size:0.83rem;color:var(--text-secondary)">Phí giao hàng: <strong style="color:var(--text-primary)">${fmt(o.ShippingFee)}</strong></div>
      ${o.Discount ? `<div style="font-size:0.83rem;color:var(--success)">Giảm giá: -<strong>${fmt(o.Discount)}</strong></div>` : ''}
      <div style="font-size:1rem;font-weight:700;color:var(--accent-light);border-top:1px solid var(--border);padding-top:8px;margin-top:4px">Tổng cộng: ${fmt(o.TotalAmount)}</div>
    </div>`;

  $('order-status-update').value = o.Status || 'pending';
  openModal('order-modal');
}

async function updateOrderStatus() {
  const id     = state.currentOrderId;
  const status = $('order-status-update').value;
  if (!id) return;
  try {
    await api(`/orders/${id}`, { method: 'PUT', body: { Status: status } });
    toast('Cập nhật trạng thái đơn hàng thành công!', 'success');
    closeModal('order-modal');
    await loadOrders();
    renderDashboard();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

function openAddOrder() {
  $('new-order-FullName').value = '';
  $('new-order-Phone').value = '';
  $('new-order-Email').value = '';
  $('new-order-ShippingAddress').value = '';
  $('new-order-Items').value = '';
  $('new-order-TotalAmount').value = '';
  $('new-order-PaymentMethod').value = 'COD';
  $('new-order-Note').value = '';
  openModal('order-create-modal');
}

async function saveOrder() {
  const itemsText = $('new-order-Items').value.trim();
  const items = itemsText ? [{ productName: itemsText, quantity: 1, price: Number($('new-order-TotalAmount').value) || 0 }] : [];

  const body = {
    FullName: $('new-order-FullName').value.trim(),
    Phone: $('new-order-Phone').value.trim(),
    Email: $('new-order-Email').value.trim(),
    ShippingAddress: $('new-order-ShippingAddress').value.trim(),
    Items: items,
    TotalAmount: Number($('new-order-TotalAmount').value) || 0,
    PaymentMethod: $('new-order-PaymentMethod').value.trim(),
    Note: $('new-order-Note').value.trim(),
    Status: 'pending'
  };

  try {
    await api('/orders', { method: 'POST', body });
    toast('Đã tạo đơn hàng mới!', 'success');
    closeModal('order-create-modal');
    await loadOrders();
    renderDashboard();
  } catch (err) {
    toast('Lỗi khi lưu đơn hàng: ' + err.message, 'error');
  }
}

// ============================================================
// USERS
// ============================================================
async function loadUsers() {
  try {
    const res = await api('/users');
    state.users = res.users || [];
    renderUsers(state.users);
    $('count-users').textContent = state.users.length;
  } catch (err) {
    $('users-body').innerHTML = `<tr><td colspan="7" class="loading-cell">❌ Lỗi: ${escHtml(err.message)}</td></tr>`;
  }
}

function renderUsers(list) {
  const tbody = $('users-body');
  if (!list.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="loading-cell">Chưa có người dùng nào</td></tr>';
    return;
  }

  tbody.innerHTML = list.map(u => {
    const initials = (u.DisplayName || u.Email || '?')[0].toUpperCase();
    const avatar = u.AvatarUrl
      ? `<img class="avatar" src="${escHtml(u.AvatarUrl)}" alt="" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'" /><div class="avatar-placeholder" style="display:none">${initials}</div>`
      : `<div class="avatar-placeholder">${initials}</div>`;
    return `
      <tr>
        <td>${avatar}</td>
        <td><div style="font-weight:600">${escHtml(u.DisplayName || '—')}</div></td>
        <td style="font-size:0.82rem;color:var(--text-secondary)">${escHtml(u.Email || '—')}</td>
        <td style="font-size:0.82rem;color:var(--text-secondary)">${escHtml(u.DateOfBirth || '—')}</td>
        <td style="font-size:0.82rem">${escHtml(u.Gender || '—')}</td>
        <td>${roleBadge(u.Role)}</td>
        <td>${activeBadge(u.IsActive)}</td>
        <td style="font-size:0.78rem;color:var(--text-secondary)">${fmtDate(u.CreatedAt)}</td>
        <td>
          <div class="action-btns">
            <button class="btn-icon btn-icon-edit" onclick="editUser('${escHtml(u.UserId || u._id || u.id)}')" title="Sửa">✏️</button>
            <button class="btn-icon btn-icon-toggle" onclick="toggleUserActive('${escHtml(u.UserId || u._id || u.id)}',${u.IsActive !== false})" title="${u.IsActive !== false ? 'Khóa' : 'Mở khóa'}">${u.IsActive !== false ? '🔒' : '🔓'}</button>
            <button class="btn-icon btn-icon-delete" onclick="confirmDelete('user','${escHtml(u.UserId || u._id || u.id)}')" title="Xóa">🗑️</button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

function filterUsers() {
  const q = $('user-search').value.toLowerCase();
  const filtered = state.users.filter(u =>
    (u.DisplayName || '').toLowerCase().includes(q) ||
    (u.Email       || '').toLowerCase().includes(q) ||
    (u.Role        || '').toLowerCase().includes(q)
  );
  renderUsers(filtered);
}

function editUser(id) {
  const u = state.users.find(x => (x.UserId || x._id || x.id) === id);
  if (!u) return;
  $('user-modal-title').textContent = 'Sửa người dùng';
  $('user-id-field').value       = id;
  $('user-Email').value          = u.Email || '';
  $('user-DisplayName').value    = u.DisplayName || '';
  $('user-Password').value       = '';
  $('user-Phone').value          = u.Phone || '';
  $('user-DateOfBirth').value    = u.DateOfBirth || '';
  $('user-Gender').value         = u.Gender || '';
  $('user-Role').value           = u.Role || 'user';
  $('user-IsActive').value       = String(u.IsActive !== false);
  openModal('user-modal');
}

async function toggleUserActive(id, currentActive) {
  try {
    await api(`/users/${id}`, { method: 'PUT', body: { IsActive: !currentActive } });
    toast(currentActive ? 'Đã khóa tài khoản' : 'Đã mở khóa tài khoản', 'success');
    await loadUsers();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

async function saveUser() {
  const editId = $('user-id-field').value;
  const body = {
    Email:          $('user-Email').value.trim(),
    DisplayName:    $('user-DisplayName').value.trim(),
    Phone:          $('user-Phone').value.trim(),
    DateOfBirth:    $('user-DateOfBirth').value.trim(),
    Gender:         $('user-Gender').value,
    Role:           $('user-Role').value,
    IsActive:       $('user-IsActive').value === 'true',
  };
  const pwd = $('user-Password').value;
  if (pwd) body.Password = pwd;

  if (!body.Email) { toast('Vui lòng nhập email', 'warning'); return; }

  try {
    if (editId) {
      await api(`/users/${editId}`, { method: 'PUT', body });
      toast('Cập nhật người dùng thành công!', 'success');
    } else {
      await api('/users', { method: 'POST', body });
      toast('Thêm người dùng thành công!', 'success');
    }
    closeModal('user-modal');
    await loadUsers();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

// ============================================================
// BLOGS
// ============================================================
async function loadBlogs() {
  try {
    const res = await api('/blogs');
    state.blogs = res.data || [];
    renderBlogs(state.blogs);
    $('count-blogs').textContent = state.blogs.length;
  } catch (err) {
    $('blogs-body').innerHTML = `<tr><td colspan="7" class="loading-cell">❌ Lỗi: ${escHtml(err.message)}</td></tr>`;
  }
}

function renderBlogs(list) {
  const tbody = $('blogs-body');
  if (!list.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="loading-cell">Chưa có bài viết nào</td></tr>';
    return;
  }

  tbody.innerHTML = list.map(b => {
    const cover = b.CoverImage
      ? `<img class="thumb" src="${escHtml(b.CoverImage)}" alt="" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'" /><div class="thumb-placeholder" style="display:none">📝</div>`
      : `<div class="thumb-placeholder">📝</div>`;
    const tags = Array.isArray(b.Tags) && b.Tags.length
      ? b.Tags.slice(0, 3).map(t => `<span class="badge badge-muted">${escHtml(t)}</span>`).join(' ')
      : '—';
    const pub = b.IsPublished !== false
      ? '<span class="badge badge-success">● Xuất bản</span>'
      : '<span class="badge badge-warning">● Nháp</span>';
    return `
      <tr>
        <td>${cover}</td>
        <td>
          <div style="font-weight:600;max-width:240px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${escHtml(b.Title || '—')}</div>
          <div style="font-size:0.75rem;color:var(--text-muted)">${escHtml(b.Slug || '')}</div>
        </td>
        <td style="font-size:0.82rem">${escHtml(b.Author || '—')}</td>
        <td style="max-width:180px">${tags}</td>
        <td>${pub}</td>
        <td style="font-size:0.78rem;color:var(--text-secondary)">${fmtDate(b.CreatedAt)}</td>
        <td>
          <div class="action-btns">
            <button class="btn-icon btn-icon-edit" onclick="editBlog('${escHtml(b.BlogId)}')" title="Sửa">✏️</button>
            <button class="btn-icon btn-icon-delete" onclick="confirmDelete('blog','${escHtml(b.BlogId)}')" title="Xóa">🗑️</button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

function filterBlogs() {
  const q = $('blog-search').value.toLowerCase();
  const filtered = state.blogs.filter(b =>
    (b.Title  || '').toLowerCase().includes(q) ||
    (b.Author || '').toLowerCase().includes(q) ||
    (b.Slug   || '').toLowerCase().includes(q)
  );
  renderBlogs(filtered);
}

function editBlog(id) {
  const b = state.blogs.find(x => x.BlogId === id);
  if (!b) return;
  $('blog-modal-title').textContent = 'Sửa bài viết';
  $('blog-id-field').value    = id;
  $('blog-Title').value       = b.Title || '';
  $('blog-Author').value      = b.Author || '';
  $('blog-IsPublished').value = String(b.IsPublished !== false);
  $('blog-CoverImage').value  = b.CoverImage || '';
  $('blog-Tags').value        = Array.isArray(b.Tags) ? b.Tags.join(', ') : '';
  $('blog-Summary').value     = b.Summary || '';
  $('blog-Content').value     = b.Content || '';
  openModal('blog-modal');
}

async function saveBlog() {
  const editId = $('blog-id-field').value;
  const title  = $('blog-Title').value.trim();
  if (!title) { toast('Vui lòng nhập tiêu đề', 'warning'); return; }

  const body = {
    Title:       title,
    Author:      $('blog-Author').value.trim(),
    IsPublished: $('blog-IsPublished').value === 'true',
    CoverImage:  $('blog-CoverImage').value.trim(),
    Tags:        $('blog-Tags').value.split(',').map(t => t.trim()).filter(Boolean),
    Summary:     $('blog-Summary').value.trim(),
    Content:     $('blog-Content').value.trim(),
  };

  try {
    if (editId) {
      await api(`/blogs/${editId}`, { method: 'PUT', body });
      toast('Cập nhật bài viết thành công!', 'success');
    } else {
      await api('/blogs', { method: 'POST', body });
      toast('Thêm bài viết thành công!', 'success');
    }
    closeModal('blog-modal');
    await loadBlogs();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

// ============================================================
// REVIEWS
// ============================================================
async function loadReviews() {
  try {
    const res = await api('/reviews');
    state.reviews = Array.isArray(res) ? res : (res.data || []);
    renderReviews(state.reviews);
    $('count-reviews').textContent = state.reviews.length;
  } catch (err) {
    $('reviews-body').innerHTML = `<tr><td colspan="7" class="loading-cell">❌ Lỗi: ${escHtml(err.message)}</td></tr>`;
  }
}

function renderReviews(list) {
  const tbody = $('reviews-body');
  if (!list.length) {
    tbody.innerHTML = '<tr><td colspan="7" class="loading-cell">Chưa có đánh giá nào</td></tr>';
    return;
  }

  tbody.innerHTML = list.map(r => {
    const approvedBadge = r.isApproved !== false
      ? '<span class="badge badge-success">✅ Đã duyệt</span>'
      : '<span class="badge badge-warning">⏳ Chờ duyệt</span>';
    const rid = r.id || r._id || '';
    return `
      <tr>
        <td>
          <div style="font-weight:600;font-size:0.85rem;max-width:150px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${escHtml(r.productName || '—')}</div>
          <div style="font-size:0.72rem;color:var(--text-muted)">${escHtml(r.productId || '')}</div>
        </td>
        <td style="font-size:0.85rem">${escHtml(r.userName || 'Ẩn danh')}</td>
        <td><span class="stars">${starsHtml(r.rating)}</span> <span style="font-size:0.8rem;color:var(--text-secondary)">(${r.rating || 0})</span></td>
        <td style="max-width:200px;font-size:0.82rem;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;color:var(--text-secondary)">${escHtml(r.comment || '—')}</td>
        <td>${approvedBadge}</td>
        <td style="font-size:0.78rem;color:var(--text-secondary)">${fmtDate(r.date || r.createdAt)}</td>
        <td>
          <div class="action-btns">
            ${r.isApproved === false
              ? `<button class="btn-icon btn-icon-toggle" onclick="approveReview('${escHtml(rid)}')" title="Duyệt">✅</button>`
              : `<button class="btn-icon btn-icon-toggle" onclick="unapproveReview('${escHtml(rid)}')" title="Bỏ duyệt">🚫</button>`
            }
            <button class="btn-icon btn-icon-delete" onclick="confirmDelete('review','${escHtml(rid)}')" title="Xóa">🗑️</button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

function filterReviews() {
  const q        = $('review-search').value.toLowerCase();
  const approved = $('review-approved-filter').value;
  const filtered = state.reviews.filter(r => {
    const matchQ = !q ||
      (r.productName || '').toLowerCase().includes(q) ||
      (r.userName    || '').toLowerCase().includes(q) ||
      (r.comment     || '').toLowerCase().includes(q);
    const matchA = !approved ||
      (approved === 'true'  && r.isApproved !== false) ||
      (approved === 'false' && r.isApproved === false);
    return matchQ && matchA;
  });
  renderReviews(filtered);
}

async function approveReview(id) {
  try {
    await api(`/reviews/${id}`, { method: 'PUT', body: { isApproved: true } });
    toast('Đã duyệt đánh giá', 'success');
    await loadReviews();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

async function unapproveReview(id) {
  try {
    await api(`/reviews/${id}`, { method: 'PUT', body: { isApproved: false } });
    toast('Đã bỏ duyệt đánh giá', 'info');
    await loadReviews();
  } catch (err) {
    toast('Lỗi: ' + err.message, 'error');
  }
}

// ============================================================
// DELETE (Confirm)
// ============================================================
function confirmDelete(type, id) {
  const labels = { product: 'sản phẩm', order: 'đơn hàng', user: 'người dùng', blog: 'bài viết', review: 'đánh giá' };
  $('confirm-message').textContent = `Bạn có chắc muốn xóa ${labels[type] || type} này? Hành động này không thể hoàn tác.`;
  $('confirm-delete-btn').onclick = () => doDelete(type, id);
  openModal('confirm-modal');
}

async function doDelete(type, id) {
  const endpoints = { product: '/products', order: '/orders', user: '/users', blog: '/blogs', review: '/reviews' };
  try {
    await api(`${endpoints[type]}/${id}`, { method: 'DELETE' });
    toast('Xóa thành công!', 'success');
    closeModal('confirm-modal');
    const loaders = { product: loadProducts, order: loadOrders, user: loadUsers, blog: loadBlogs, review: loadReviews };
    await loaders[type]?.();
    if (type === 'order') renderDashboard();
  } catch (err) {
    toast('Lỗi khi xóa: ' + err.message, 'error');
  }
}

// ============================================================
// DASHBOARD
// ============================================================
function renderDashboard() {
  // Recent orders
  const recent = [...state.orders].slice(0, 8);
  $('dashboard-orders-body').innerHTML = recent.length
    ? recent.map(o => `
        <tr>
          <td><code style="font-size:0.78rem;color:var(--accent-light)">${escHtml(o.OrderId)}</code></td>
          <td style="font-size:0.85rem">${escHtml(o.FullName || o.Email || '—')}</td>
          <td style="font-weight:700;color:var(--accent-light)">${fmt(o.TotalAmount)}</td>
          <td>${orderStatusBadge(o.Status)}</td>
        </tr>`).join('')
    : '<tr><td colspan="4" class="loading-cell">Chưa có đơn hàng</td></tr>';

  // Status chart
  const statuses = ['pending', 'confirmed', 'shipping', 'delivered', 'cancelled'];
  const colors   = {
    pending:   '#f59e0b',
    confirmed: '#3b82f6',
    shipping:  '#6c63ff',
    delivered: '#22c55e',
    cancelled: '#ef4444',
  };
  const labels = {
    pending:   'Chờ xác nhận',
    confirmed: 'Đã xác nhận',
    shipping:  'Đang giao',
    delivered: 'Đã giao',
    cancelled: 'Đã hủy',
  };
  const total = state.orders.length || 1;
  const counts = {};
  statuses.forEach(s => counts[s] = state.orders.filter(o => o.Status === s).length);

  $('order-status-chart').innerHTML = statuses.map(s => {
    const pct = Math.round((counts[s] / total) * 100);
    return `
      <div class="status-bar-item">
        <div class="status-bar-label">
          <span class="status-bar-name">${labels[s]}</span>
          <span class="status-bar-count">${counts[s]}</span>
        </div>
        <div class="status-bar-track">
          <div class="status-bar-fill" style="width:${pct}%;background:${colors[s]}"></div>
        </div>
      </div>`;
  }).join('');
}

// ============================================================
// WIRE UP NAV & INIT
// ============================================================
document.querySelectorAll('.nav-item').forEach(el => {
  el.addEventListener('click', e => {
    e.preventDefault();
    navigate(el.dataset.page);
  });
});

// Fix add buttons
document.querySelector('[onclick="openModal(\'product-modal\')"]')?.removeAttribute('onclick');
document.querySelectorAll('.btn-primary').forEach(btn => {
  if (btn.getAttribute('onclick') === "openModal('product-modal')") {
    btn.onclick = openAddProduct;
  }
  if (btn.getAttribute('onclick') === "openModal('user-modal')") {
    btn.onclick = () => {
      $('user-modal-title').textContent = 'Thêm người dùng';
      $('user-id-field').value = '';
      ['Email','DisplayName','Password','Phone','DateOfBirth'].forEach(f => $(`user-${f}`).value = '');
      $('user-Gender').value = '';
      $('user-Role').value = 'user';
      $('user-IsActive').value = 'true';
      openModal('user-modal');
    };
  }
  if (btn.getAttribute('onclick') === "openModal('blog-modal')") {
    btn.onclick = () => {
      $('blog-modal-title').textContent = 'Thêm bài viết';
      $('blog-id-field').value = '';
      ['Title','Author','CoverImage','Tags','Summary','Content'].forEach(f => $(`blog-${f}`).value = '');
      $('blog-IsPublished').value = 'true';
      openModal('blog-modal');
    };
  }
});

// INIT
(async () => {
  const ok = await checkServer();
  if (ok) {
    await loadAll();
  } else {
    toast('Server chưa chạy. Hãy khởi động server tại cổng 3003 rồi nhấn "Kết nối".', 'warning');
    // Show empty states
    $('count-products').textContent = '0';
    $('count-orders').textContent   = '0';
    $('count-users').textContent    = '0';
    $('count-blogs').textContent    = '0';
    $('count-reviews').textContent  = '0';
    $('count-revenue').textContent  = fmt(0);
  }
})();

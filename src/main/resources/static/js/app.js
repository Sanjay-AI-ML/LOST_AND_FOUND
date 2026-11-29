// Global Application State
let currentUser = null;
let currentFilter = 'ALL';
let allItemsCache = [];

// Initialize on DOM Ready
document.addEventListener('DOMContentLoaded', () => {
    checkCurrentUser();
    loadStats();
    loadItems();
    setDefaultReportDate();
});

// Set default date to today in the report modal
function setDefaultReportDate() {
    const today = new Date().toISOString().split('T')[0];
    const dateInput = document.getElementById('rep-date');
    if (dateInput) dateInput.value = today;
}

// Check Session with Backend
async function checkCurrentUser() {
    try {
        const res = await fetch('/api/auth/me');
        const data = await res.json();
        if (data.success && data.data) {
            currentUser = data.data;
            renderAuthUI();
        } else {
            currentUser = null;
            renderAuthUI();
        }
    } catch (err) {
        currentUser = null;
        renderAuthUI();
    }
}

// Render Navbar Auth & Navigation Elements
function renderAuthUI() {
    const navAuth = document.getElementById('nav-auth');
    const tabActivity = document.getElementById('tab-btn-activity');
    const tabAdmin = document.getElementById('tab-btn-admin');

    if (currentUser) {
        const roleClass = currentUser.role === 'ADMIN' ? 'role-admin' : 'role-student';
        const initial = currentUser.name ? currentUser.name.charAt(0).toUpperCase() : 'U';

        navAuth.innerHTML = `
            <div class="user-profile-badge">
                <div class="user-avatar">${initial}</div>
                <div class="user-details">
                    <span class="user-name">${escapeHtml(currentUser.name)}</span>
                    <span class="user-role-badge ${roleClass}">${currentUser.role}</span>
                </div>
                <button class="btn btn-outline btn-sm" onclick="handleLogout()" title="Logout" style="margin-left: 0.5rem;">
                    <i class="fa-solid fa-right-from-bracket"></i>
                </button>
            </div>
        `;

        if (tabActivity) tabActivity.style.display = 'flex';
        if (tabAdmin) {
            tabAdmin.style.display = currentUser.role === 'ADMIN' ? 'flex' : 'none';
        }
    } else {
        navAuth.innerHTML = `
            <button class="btn btn-primary" onclick="openAuthModal('login')">
                <i class="fa-solid fa-arrow-right-to-bracket"></i> Sign In
            </button>
        `;
        if (tabActivity) tabActivity.style.display = 'none';
        if (tabAdmin) tabAdmin.style.display = 'none';
    }
}

// Fetch Metrics & Statistics
async function loadStats() {
    try {
        const res = await fetch('/api/claims/stats');
        const stats = await res.json();
        document.getElementById('stat-total').textContent = stats.totalItems || 0;
        document.getElementById('stat-open').textContent = stats.openItems || 0;
        document.getElementById('stat-pending').textContent = stats.pendingClaims || 0;
        document.getElementById('stat-resolved').textContent = stats.resolvedItems || 0;
    } catch (err) {
        console.error("Failed to load stats", err);
    }
}

// Category Configuration & Icons
const categoryIcons = {
    1: { icon: 'fa-laptop', name: 'Electronics', pillClass: 'cat-pill-1' },
    2: { icon: 'fa-glasses', name: 'Accessories', pillClass: 'cat-pill-2' },
    3: { icon: 'fa-id-card', name: 'Documents', pillClass: 'cat-pill-3' },
    4: { icon: 'fa-shirt', name: 'Clothing', pillClass: 'cat-pill-4' },
    5: { icon: 'fa-bag-shopping', name: 'Bags', pillClass: 'cat-pill-5' },
    6: { icon: 'fa-box-open', name: 'Others', pillClass: 'cat-pill-6' }
};

let currentCategoryFilter = 'ALL';

function renderSkeletons() {
    const container = document.getElementById('items-container');
    if (!container) return;
    let html = '';
    for (let i = 0; i < 6; i++) {
        html += `
            <div class="skeleton-card">
                <div style="display:flex; justify-content:space-between; align-items:center;">
                    <div class="skeleton-shimmer skeleton-badge"></div>
                    <div class="skeleton-shimmer skeleton-badge"></div>
                </div>
                <div class="skeleton-shimmer skeleton-title"></div>
                <div class="skeleton-shimmer skeleton-meta"></div>
                <div class="skeleton-shimmer skeleton-text"></div>
                <div class="skeleton-shimmer skeleton-text" style="width:80%;"></div>
                <div style="display:flex; justify-content:space-between; align-items:center; margin-top:0.5rem; padding-top:0.75rem; border-top:1px solid #f1f5f9;">
                    <div class="skeleton-shimmer skeleton-meta" style="width:40%;"></div>
                    <div class="skeleton-shimmer skeleton-badge"></div>
                </div>
            </div>
        `;
    }
    container.innerHTML = html;
}

// Fetch Reports (Items Grid)
async function loadItems() {
    renderSkeletons();

    try {
        const res = await fetch(`/api/items?filterType=ALL`);
        allItemsCache = await res.json();
        applyFilters();
    } catch (err) {
        const container = document.getElementById('items-container');
        if (container) {
            container.innerHTML = `<div class="empty-state"><i class="fa-solid fa-triangle-exclamation" style="color:var(--lost-color);"></i><p>Unable to connect to recovery catalog. Please refresh.</p></div>`;
        }
    }
}

// Filter and Render Items
function renderItems(items) {
    const container = document.getElementById('items-container');
    if (!container) return;

    if (!items || items.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fa-solid fa-folder-open"></i>
                <p style="font-size:1.15rem; color:var(--text-main); margin-bottom:0.35rem; font-weight:700;">No listed items found</p>
                <p style="font-size:0.875rem; color:var(--text-muted); max-width:420px; margin:0 auto 1.25rem; line-height:1.5;">No active campus reports match your selected search criteria. Try modifying your search or clear all filters.</p>
                <button class="btn btn-outline btn-sm" onclick="clearAllFilters()"><i class="fa-solid fa-arrows-rotate"></i> Reset All Filters</button>
            </div>
        `;
        return;
    }

    container.innerHTML = items.map(item => {
        const isLost = item.itemType === 'LOST';
        const typeBadge = isLost 
            ? `<span class="badge badge-lost"><span class="pulse-dot pulse-red"></span> Lost Item</span>`
            : `<span class="badge badge-found"><span class="pulse-dot pulse-green"></span> Found Item</span>`;

        const catInfo = categoryIcons[item.categoryId] || { icon: 'fa-box', name: item.categoryName || 'General', pillClass: 'cat-pill-6' };

        let claimBadge = '';
        let claimBtn = '';

        if (!isLost) {
            if (item.approvedCount > 0) {
                claimBadge = `<span class="badge-approved-tag"><i class="fa-solid fa-lock"></i> Claim Verified (Pending Handover)</span>`;
            } else {
                claimBtn = `<button class="btn btn-primary btn-sm" onclick="openClaimModal(${item.itemId}, '${escapeHtml(item.itemName)}', '${escapeHtml(item.location)}')"><i class="fa-solid fa-file-signature"></i> Claim Ownership</button>`;
            }
        }

        return `
            <div class="item-card">
                <div>
                    <div class="item-card-header">
                        <span class="cat-pill ${catInfo.pillClass}">
                            <i class="fa-solid ${catInfo.icon}"></i> ${escapeHtml(item.categoryName || catInfo.name)}
                        </span>
                        ${typeBadge}
                    </div>

                    <h3 class="item-title">${escapeHtml(item.itemName)}</h3>
                    ${claimBadge}

                    <div class="meta-row" style="margin-top:0.75rem;">
                        <span class="meta-item"><i class="fa-solid fa-location-dot" style="color:var(--primary);"></i> ${escapeHtml(item.location)}</span>
                        <span class="meta-item"><i class="fa-regular fa-calendar"></i> ${escapeHtml(item.itemDate)}</span>
                    </div>

                    <p class="item-desc">${escapeHtml(item.description || 'No additional identifying details provided.')}</p>
                </div>

                <div class="card-footer">
                    <span class="reported-by"><i class="fa-solid fa-user-check" style="font-size:0.75rem; color:#10b981;"></i> Reported by <strong>${escapeHtml(item.userName || 'Student')}</strong></span>
                    ${claimBtn}
                </div>
            </div>
        `;
    }).join('');
}

// Unified Filter Application
function applyFilters() {
    const query = (document.getElementById('search-input')?.value || '').toLowerCase().trim();

    let filtered = allItemsCache.filter(item => {
        // 1. Text Search
        const matchesSearch = !query ||
            (item.itemName && item.itemName.toLowerCase().includes(query)) ||
            (item.description && item.description.toLowerCase().includes(query)) ||
            (item.location && item.location.toLowerCase().includes(query)) ||
            (item.categoryName && item.categoryName.toLowerCase().includes(query));

        // 2. Type Filter (ALL / LOST / FOUND)
        let matchesType = true;
        if (currentFilter === 'LOST') matchesType = item.itemType === 'LOST';
        else if (currentFilter === 'FOUND') matchesType = item.itemType === 'FOUND';

        // 3. Category Filter
        let matchesCat = true;
        if (currentCategoryFilter !== 'ALL') {
            matchesCat = item.categoryId == currentCategoryFilter;
        }

        return matchesSearch && matchesType && matchesCat;
    });

    renderItems(filtered);
}

// Live Search Filter
function handleSearch() {
    applyFilters();
}

// Filter Tab Switcher (All / Lost / Found)
function setFilter(filter, el) {
    currentFilter = filter;
    document.querySelectorAll('.filter-pills .pill').forEach(p => p.classList.remove('active'));
    el.classList.add('active');
    applyFilters();
}

// Category Filter Switcher
function setCategoryFilter(catId, el) {
    currentCategoryFilter = catId;
    document.querySelectorAll('.category-filter-bar .cat-chip').forEach(c => c.classList.remove('active'));
    el.classList.add('active');
    applyFilters();
}

// Reset All Filters
function clearAllFilters() {
    currentFilter = 'ALL';
    currentCategoryFilter = 'ALL';
    const searchInput = document.getElementById('search-input');
    if (searchInput) searchInput.value = '';

    document.querySelectorAll('.filter-pills .pill').forEach(p => {
        p.classList.toggle('active', p.getAttribute('data-filter') === 'ALL');
    });
    document.querySelectorAll('.category-filter-bar .cat-chip').forEach(c => {
        c.classList.toggle('active', c.getAttribute('data-category') === 'ALL');
    });

    applyFilters();
}

// Navigation Tab Switcher (Browse, Activity, Admin)
function switchTab(tab) {
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.view-panel').forEach(p => p.classList.remove('active'));

    const targetBtn = document.getElementById(`tab-btn-${tab}`);
    const targetView = document.getElementById(`view-${tab}`);

    if (targetBtn) targetBtn.classList.add('active');
    if (targetView) targetView.classList.add('active');

    if (tab === 'browse') {
        loadItems();
        loadStats();
    } else if (tab === 'activity') {
        loadUserActivity();
    } else if (tab === 'admin') {
        loadAdminConsole();
    }
}

// Activity Sub-Tab Switcher
function switchActivitySubTab(sub, el) {
    document.querySelectorAll('#view-activity .sub-tab-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('#view-activity .subtab-panel').forEach(p => p.classList.remove('active'));

    el.classList.add('active');
    document.getElementById(`subtab-my-${sub}`).classList.add('active');
}

// Admin Sub-Tab Switcher
function switchAdminSubtab(sub) {
    document.querySelectorAll('#view-admin .sub-tab-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('#view-admin .subtab-panel').forEach(p => p.classList.remove('active'));

    const btn = document.getElementById(`admin-subtab-${sub}`);
    const panel = document.getElementById(`admin-panel-${sub}`);
    if (btn) btn.classList.add('active');
    if (panel) panel.classList.add('active');

    if (sub === 'claims') loadAdminClaims();
    else if (sub === 'items') loadAdminItems();
    else if (sub === 'users') loadAdminUsers();
}

// Load Activity Data (My Reported Items and My Claims)
async function loadUserActivity() {
    if (!currentUser) return;

    // 1. Load Reported Items
    try {
        const res = await fetch('/api/items/my');
        const data = await res.json();
        const tbody = document.getElementById('my-items-tbody');
        const countSpan = document.getElementById('my-items-count');

        if (data.success && data.data && data.data.length > 0) {
            countSpan.textContent = data.data.length;
            tbody.innerHTML = data.data.map(item => {
                let statusBadge = `<span class="status-pill status-${item.status.toLowerCase()}">${item.status}</span>`;
                let closeBtn = item.status === 'OPEN' 
                    ? `<button class="btn btn-danger-outline btn-sm" onclick="closeUserItem(${item.itemId})"><i class="fa-solid fa-check"></i> Mark Resolved</button>`
                    : `<span class="text-muted" style="font-size:0.8rem;">Resolved</span>`;

                return `
                    <tr>
                        <td><strong>#${item.itemId}</strong></td>
                        <td>${escapeHtml(item.itemName)}</td>
                        <td><span class="badge ${item.itemType === 'LOST' ? 'badge-lost' : 'badge-found'}">${item.itemType}</span></td>
                        <td>${escapeHtml(item.categoryName)}</td>
                        <td>${escapeHtml(item.location)}</td>
                        <td>${escapeHtml(item.itemDate)}</td>
                        <td>${statusBadge}</td>
                        <td>${closeBtn}</td>
                    </tr>
                `;
            }).join('');
        } else {
            countSpan.textContent = '0';
            tbody.innerHTML = `<tr><td colspan="8" class="text-center">You have not reported any items yet.</td></tr>`;
        }
    } catch (e) {
        console.error(e);
    }

    // 2. Load My Claims
    try {
        const res = await fetch('/api/claims/my');
        const data = await res.json();
        const tbody = document.getElementById('my-claims-tbody');
        const countSpan = document.getElementById('my-claims-count');

        if (data.success && data.data && data.data.length > 0) {
            countSpan.textContent = data.data.length;
            tbody.innerHTML = data.data.map(c => {
                return `
                    <tr>
                        <td><strong>#${c.claimId}</strong></td>
                        <td>${escapeHtml(c.itemName)} (Item #${c.itemId})</td>
                        <td>${escapeHtml(c.claimReason)}</td>
                        <td>${escapeHtml(c.claimDate)}</td>
                        <td><span class="status-pill status-${c.claimStatus.toLowerCase()}">${c.claimStatus}</span></td>
                        <td>${c.reviewedAt ? escapeHtml(c.reviewedAt) : '<span class="text-muted">Awaiting Admin Review</span>'}</td>
                    </tr>
                `;
            }).join('');
        } else {
            countSpan.textContent = '0';
            tbody.innerHTML = `<tr><td colspan="6" class="text-center">You have not submitted any claims yet.</td></tr>`;
        }
    } catch (e) {
        console.error(e);
    }
}

// Close an Item Report by Owner
async function closeUserItem(itemId) {
    if (!confirm("Are you sure you want to mark this item report as resolved/closed?")) return;

    try {
        const res = await fetch(`/api/items/${itemId}/close`, { method: 'PUT' });
        const data = await res.json();
        if (data.success) {
            showToast("Item report marked as resolved!", "success");
            loadUserActivity();
            loadStats();
        } else {
            showToast(data.message, "error");
        }
    } catch (e) {
        showToast("Network error. Please try again.", "error");
    }
}

// Load Admin Console Data
async function loadAdminConsole() {
    if (!currentUser || currentUser.role !== 'ADMIN') return;
    loadAdminClaims();
    loadAdminItems();
    loadAdminUsers();
}

// 1. Admin Claims Queue
async function loadAdminClaims() {
    if (!currentUser || currentUser.role !== 'ADMIN') return;

    try {
        const res = await fetch('/api/claims/all');
        const data = await res.json();
        const tbody = document.getElementById('admin-claims-tbody');

        if (data.success && data.data && data.data.length > 0) {
            tbody.innerHTML = data.data.map(c => {
                let actionButtons = '';

                if (c.claimStatus === 'PENDING') {
                    actionButtons = `
                        <div class="action-group">
                            <button class="btn btn-success btn-sm" onclick="handleClaimReview(${c.claimId}, 'APPROVED')">
                                <i class="fa-solid fa-check"></i> Approve
                            </button>
                            <button class="btn btn-danger-outline btn-sm" onclick="handleClaimReview(${c.claimId}, 'REJECTED')">
                                <i class="fa-solid fa-xmark"></i> Reject
                            </button>
                            <button class="btn btn-danger-outline btn-sm" onclick="handleDeleteAdminClaim(${c.claimId})" title="Delete Claim">
                                <i class="fa-solid fa-trash"></i>
                            </button>
                        </div>
                    `;
                } else if (c.claimStatus === 'APPROVED') {
                    actionButtons = `
                        <div class="action-group">
                            <button class="btn btn-primary btn-sm" onclick="handleMarkReturned(${c.claimId})">
                                <i class="fa-solid fa-handshake"></i> Mark Returned
                            </button>
                            <button class="btn btn-danger-outline btn-sm" onclick="handleDeleteAdminClaim(${c.claimId})" title="Delete Claim">
                                <i class="fa-solid fa-trash"></i>
                            </button>
                        </div>
                    `;
                } else {
                    actionButtons = `
                        <div class="action-group">
                            <span class="text-muted" style="font-size:0.8rem;">Reviewed by ${escapeHtml(c.reviewerName || 'Admin')}</span>
                            <button class="btn btn-danger-outline btn-sm" onclick="handleDeleteAdminClaim(${c.claimId})" title="Delete Claim">
                                <i class="fa-solid fa-trash"></i>
                            </button>
                        </div>
                    `;
                }

                return `
                    <tr>
                        <td><strong>#${c.claimId}</strong></td>
                        <td>
                            <strong>${escapeHtml(c.itemName)}</strong><br>
                            <span class="text-muted" style="font-size:0.75rem;">Item ID: #${c.itemId}</span>
                        </td>
                        <td>
                            <strong>${escapeHtml(c.userName)}</strong><br>
                            <span class="text-muted" style="font-size:0.75rem;">${escapeHtml(c.userEmail)}</span>
                        </td>
                        <td>${escapeHtml(c.claimReason)}</td>
                        <td>${escapeHtml(c.claimDate)}</td>
                        <td><span class="status-pill status-${c.claimStatus.toLowerCase()}">${c.claimStatus}</span></td>
                        <td>${actionButtons}</td>
                    </tr>
                `;
            }).join('');
        } else {
            tbody.innerHTML = `<tr><td colspan="7" class="text-center">No claims in queue for review.</td></tr>`;
        }
    } catch (e) {
        console.error(e);
    }
}

// Admin Action: Approve / Reject Claim
async function handleClaimReview(claimId, status) {
    const actionText = status === 'APPROVED' 
        ? "Approve this claim? Any other pending rival claims for this item will be automatically rejected."
        : "Reject this claim?";

    if (!confirm(actionText)) return;

    try {
        const res = await fetch(`/api/claims/${claimId}/status`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status })
        });
        const data = await res.json();
        if (data.success) {
            showToast(data.message, "success");
            loadAdminClaims();
            loadStats();
        } else {
            showToast(data.message, "error");
        }
    } catch (e) {
        showToast("Network error. Please try again.", "error");
    }
}

// Admin Action: Mark Item as Returned
async function handleMarkReturned(claimId) {
    if (!confirm("Confirm that this item has been safely returned to the rightful owner?")) return;

    try {
        const res = await fetch(`/api/claims/${claimId}/return`, { method: 'PUT' });
        const data = await res.json();
        if (data.success) {
            showToast(data.message, "success");
            loadAdminClaims();
            loadStats();
        } else {
            showToast(data.message, "error");
        }
    } catch (e) {
        showToast("Network error. Please try again.", "error");
    }
}

// Admin Action: Delete Claim
async function handleDeleteAdminClaim(claimId) {
    if (!confirm(`Are you sure you want to permanently delete Claim #${claimId}?`)) return;

    try {
        const res = await fetch(`/api/admin/claims/${claimId}`, { method: 'DELETE' });
        const data = await res.json();
        if (data.success) {
            showToast(data.message || "Claim deleted successfully.", "success");
            loadAdminClaims();
            loadStats();
        } else {
            showToast(data.message || "Failed to delete claim.", "error");
        }
    } catch (err) {
        showToast("Error deleting claim.", "error");
    }
}

// 2. Admin Items Management (Full Edit & Delete)
let allAdminItemsCache = [];

async function loadAdminItems() {
    if (!currentUser || currentUser.role !== 'ADMIN') return;

    try {
        const res = await fetch('/api/items?filterType=ALL');
        allAdminItemsCache = await res.json();

        const countEl = document.getElementById('admin-items-count');
        if (countEl) countEl.textContent = allAdminItemsCache.length;

        renderAdminItems(allAdminItemsCache);
    } catch (e) {
        console.error("Error loading admin items:", e);
    }
}

function filterAdminItems() {
    const search = (document.getElementById('admin-items-search').value || '').toLowerCase().trim();
    const filter = document.getElementById('admin-items-filter').value;

    let filtered = allAdminItemsCache.filter(item => {
        const matchesSearch = !search || 
            item.itemName.toLowerCase().includes(search) || 
            item.location.toLowerCase().includes(search) || 
            item.categoryName.toLowerCase().includes(search) ||
            (item.description && item.description.toLowerCase().includes(search));

        let matchesFilter = true;
        if (filter === 'LOST') matchesFilter = item.itemType === 'LOST';
        else if (filter === 'FOUND') matchesFilter = item.itemType === 'FOUND';
        else if (filter === 'OPEN') matchesFilter = item.status === 'OPEN';
        else if (filter === 'RETURNED') matchesFilter = item.status === 'RETURNED';
        else if (filter === 'CLOSED') matchesFilter = item.status === 'CLOSED';

        return matchesSearch && matchesFilter;
    });

    renderAdminItems(filtered);
}

function renderAdminItems(items) {
    const tbody = document.getElementById('admin-items-tbody');
    if (!tbody) return;

    if (!items || items.length === 0) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center">No matching items found.</td></tr>`;
        return;
    }

    tbody.innerHTML = items.map(item => {
        const typeClass = item.itemType === 'LOST' ? 'status-rejected' : 'status-approved';
        const statusClass = item.status === 'OPEN' ? 'status-pending' : (item.status === 'RETURNED' ? 'status-approved' : 'status-rejected');

        return `
            <tr>
                <td><strong>#${item.itemId}</strong></td>
                <td>
                    <strong>${escapeHtml(item.itemName)}</strong>
                    ${item.description ? `<br><span class="text-muted" style="font-size:0.75rem;">${escapeHtml(item.description.length > 55 ? item.description.substring(0, 55) + '...' : item.description)}</span>` : ''}
                </td>
                <td><span class="status-pill ${typeClass}">${item.itemType}</span></td>
                <td>${escapeHtml(item.categoryName)}</td>
                <td>${escapeHtml(item.location)}</td>
                <td>${escapeHtml(item.itemDate)}</td>
                <td><span class="status-pill ${statusClass}">${item.status}</span></td>
                <td>${escapeHtml(item.userName || 'User #' + item.userId)}</td>
                <td>
                    <div class="action-group">
                        <button class="btn btn-outline btn-sm" onclick="openEditItemModal(${item.itemId})" title="Edit Item">
                            <i class="fa-solid fa-pen-to-square"></i> Edit
                        </button>
                        <button class="btn btn-danger-outline btn-sm" onclick="handleDeleteAdminItem(${item.itemId})" title="Delete Item">
                            <i class="fa-solid fa-trash"></i>
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }).join('');
}

function openEditItemModal(itemId) {
    const item = allAdminItemsCache.find(i => i.itemId === itemId);
    if (!item) return;

    document.getElementById('edit-item-id').value = item.itemId;
    document.getElementById('edit-item-name').value = item.itemName;
    document.getElementById('edit-item-type').value = item.itemType;
    document.getElementById('edit-item-category').value = item.categoryId;
    document.getElementById('edit-item-status').value = item.status;
    document.getElementById('edit-item-date').value = item.itemDate;
    document.getElementById('edit-item-location').value = item.location;
    document.getElementById('edit-item-desc').value = item.description || '';

    document.getElementById('modal-edit-item').classList.add('open');
}

async function handleEditItemSubmit(e) {
    e.preventDefault();
    const itemId = document.getElementById('edit-item-id').value;
    const body = {
        itemName: document.getElementById('edit-item-name').value.trim(),
        itemType: document.getElementById('edit-item-type').value,
        categoryId: parseInt(document.getElementById('edit-item-category').value),
        status: document.getElementById('edit-item-status').value,
        itemDate: document.getElementById('edit-item-date').value,
        location: document.getElementById('edit-item-location').value.trim(),
        description: document.getElementById('edit-item-desc').value.trim()
    };

    try {
        const res = await fetch(`/api/admin/items/${itemId}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        const data = await res.json();
        if (data.success) {
            closeModal('modal-edit-item');
            showToast("Item updated successfully!", "success");
            loadAdminItems();
            loadItems();
            loadStats();
        } else {
            showToast(data.message || "Failed to update item.", "error");
        }
    } catch (err) {
        showToast("Error updating item.", "error");
    }
}

async function handleDeleteAdminItem(itemId) {
    if (!confirm(`Are you sure you want to permanently delete Item #${itemId}? This will also delete any claims for this item.`)) return;

    try {
        const res = await fetch(`/api/admin/items/${itemId}`, { method: 'DELETE' });
        const data = await res.json();
        if (data.success) {
            showToast(data.message || "Item deleted.", "success");
            loadAdminItems();
            loadItems();
            loadStats();
        } else {
            showToast(data.message || "Failed to delete item.", "error");
        }
    } catch (err) {
        showToast("Error deleting item.", "error");
    }
}

// 3. Admin Users Management (Role Control & Removal)
async function loadAdminUsers() {
    if (!currentUser || currentUser.role !== 'ADMIN') return;

    try {
        const res = await fetch('/api/admin/users');
        const data = await res.json();
        const tbody = document.getElementById('admin-users-tbody');
        const countEl = document.getElementById('admin-users-count');

        if (data.success && data.data && data.data.length > 0) {
            if (countEl) countEl.textContent = data.data.length;

            tbody.innerHTML = data.data.map(u => {
                const isMe = currentUser && currentUser.userId === u.userId;
                const roleClass = u.role === 'ADMIN' ? 'role-admin' : 'role-student';
                const nextRole = u.role === 'ADMIN' ? 'STUDENT' : 'ADMIN';
                const toggleBtnText = u.role === 'ADMIN' ? 'Demote to Student' : 'Promote to Admin';

                return `
                    <tr>
                        <td><strong>#${u.userId}</strong></td>
                        <td>
                            <strong>${escapeHtml(u.name)}</strong>
                            ${isMe ? ' <span class="status-pill status-approved" style="font-size:0.7rem;">You</span>' : ''}
                        </td>
                        <td>${escapeHtml(u.email)}</td>
                        <td><span class="user-role-badge ${roleClass}">${u.role}</span></td>
                        <td>${u.itemsCount}</td>
                        <td>${u.claimsCount}</td>
                        <td>
                            <div class="action-group">
                                ${!isMe ? `
                                    <button class="btn btn-outline btn-sm" onclick="handleToggleUserRole(${u.userId}, '${nextRole}')">
                                        <i class="fa-solid fa-arrows-rotate"></i> ${toggleBtnText}
                                    </button>
                                    <button class="btn btn-danger-outline btn-sm" onclick="handleDeleteUser(${u.userId}, '${escapeHtml(u.name)}')" title="Delete User">
                                        <i class="fa-solid fa-trash"></i>
                                    </button>
                                ` : '<span class="text-muted" style="font-size:0.8rem;">Current Account</span>'}
                            </div>
                        </td>
                    </tr>
                `;
            }).join('');
        } else {
            tbody.innerHTML = `<tr><td colspan="7" class="text-center">No users found.</td></tr>`;
        }
    } catch (e) {
        console.error("Error loading admin users:", e);
    }
}

async function handleToggleUserRole(userId, newRole) {
    if (!confirm(`Change user role to ${newRole}?`)) return;

    try {
        const res = await fetch(`/api/admin/users/${userId}/role`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ role: newRole })
        });
        const data = await res.json();
        if (data.success) {
            showToast(data.message || "User role updated.", "success");
            loadAdminUsers();
        } else {
            showToast(data.message || "Failed to update role.", "error");
        }
    } catch (err) {
        showToast("Error updating user role.", "error");
    }
}

async function handleDeleteUser(userId, name) {
    if (!confirm(`Are you sure you want to permanently delete user "${name}" (ID #${userId})? All reports and claims by this user will also be removed.`)) return;

    try {
        const res = await fetch(`/api/admin/users/${userId}`, { method: 'DELETE' });
        const data = await res.json();
        if (data.success) {
            showToast(data.message || "User deleted.", "success");
            loadAdminUsers();
            loadAdminItems();
            loadItems();
            loadStats();
        } else {
            showToast(data.message || "Failed to delete user.", "error");
        }
    } catch (err) {
        showToast("Error deleting user.", "error");
    }
}

// --- MODAL CONTROLS ---

function openAuthModal(tab) {
    switchAuthTab(tab);
    document.getElementById('modal-auth').classList.add('open');
}

function switchAuthTab(tab) {
    document.querySelectorAll('.auth-tab').forEach(t => t.classList.remove('active'));
    const loginForm = document.getElementById('form-login');
    const regForm = document.getElementById('form-register');

    if (tab === 'login') {
        document.getElementById('tab-auth-login').classList.add('active');
        loginForm.style.display = 'block';
        regForm.style.display = 'none';
    } else {
        document.getElementById('tab-auth-register').classList.add('active');
        loginForm.style.display = 'none';
        regForm.style.display = 'block';
    }
}

function openReportModal(defaultType) {
    if (!currentUser) {
        showToast("Please sign in to report an item.", "info");
        openAuthModal('login');
        return;
    }

    if (defaultType === 'LOST') {
        document.getElementById('radio-type-lost').checked = true;
    } else {
        document.getElementById('radio-type-found').checked = true;
    }

    setDefaultReportDate();
    document.getElementById('modal-report').classList.add('open');
}

function openClaimModal(itemId, itemName, location) {
    if (!currentUser) {
        showToast("Please sign in to claim this item.", "info");
        openAuthModal('login');
        return;
    }

    document.getElementById('claim-item-id').value = itemId;
    document.getElementById('claim-summary').innerHTML = `
        <div class="claim-summary-title"><i class="fa-solid fa-cube"></i> ${escapeHtml(itemName)} (Item #${itemId})</div>
        <div class="claim-summary-meta"><i class="fa-solid fa-location-dot"></i> Found at: ${escapeHtml(location)}</div>
    `;
    document.getElementById('claim-reason').value = '';
    document.getElementById('modal-claim').classList.add('open');
}

function closeModal(modalId) {
    document.getElementById(modalId).classList.remove('open');
}

// Handle Login Submission
async function handleLogin(e) {
    e.preventDefault();
    const email = document.getElementById('login-email').value.trim();
    const password = document.getElementById('login-password').value.trim();

    try {
        const res = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });
        const data = await res.json();
        if (data.success && data.data) {
            currentUser = data.data;
            renderAuthUI();
            closeModal('modal-auth');
            showToast(`Welcome back, ${currentUser.name}!`, "success");
            loadStats();
            loadItems();
        } else {
            showToast(data.message || "Invalid email or password", "error");
        }
    } catch (err) {
        showToast("Connection failed. Please check server.", "error");
    }
}

// Handle Register Submission
async function handleRegister(e) {
    e.preventDefault();
    const name = document.getElementById('reg-name').value.trim();
    const email = document.getElementById('reg-email').value.trim();
    const password = document.getElementById('reg-password').value.trim();

    try {
        const res = await fetch('/api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, password })
        });
        const data = await res.json();
        if (data.success && data.data) {
            currentUser = data.data;
            renderAuthUI();
            closeModal('modal-auth');
            showToast("Account created successfully!", "success");
            loadStats();
        } else {
            showToast(data.message || "Registration failed.", "error");
        }
    } catch (err) {
        showToast("Connection failed.", "error");
    }
}

// Handle Logout
async function handleLogout() {
    try {
        await fetch('/api/auth/logout', { method: 'POST' });
        currentUser = null;
        renderAuthUI();
        switchTab('browse');
        showToast("Logged out successfully.", "info");
    } catch (err) {
        console.error(err);
    }
}

// Handle Report Item Submission
async function handleReportSubmit(e) {
    e.preventDefault();
    const itemName = document.getElementById('rep-name').value.trim();
    const categoryId = parseInt(document.getElementById('rep-category').value);
    const location = document.getElementById('rep-location').value.trim();
    const itemDate = document.getElementById('rep-date').value;
    const description = document.getElementById('rep-desc').value.trim();
    const itemType = document.querySelector('input[name="reportType"]:checked').value;

    const payload = { itemName, categoryId, location, itemDate, description, itemType };

    try {
        const res = await fetch('/api/items', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
            showToast("Report submitted successfully!", "success");
            closeModal('modal-report');
            document.getElementById('form-report').reset();
            loadItems();
            loadStats();
        } else {
            showToast(data.message, "error");
        }
    } catch (err) {
        showToast("Failed to submit report.", "error");
    }
}

// Handle Claim Item Submission
async function handleClaimSubmit(e) {
    e.preventDefault();
    const itemId = parseInt(document.getElementById('claim-item-id').value);
    const claimReason = document.getElementById('claim-reason').value.trim();

    try {
        const res = await fetch('/api/claims', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ itemId, claimReason })
        });
        const data = await res.json();
        if (data.success) {
            showToast("Claim submitted for administrator review!", "success");
            closeModal('modal-claim');
            loadItems();
            loadStats();
        } else {
            showToast(data.message, "error");
        }
    } catch (err) {
        showToast("Failed to submit claim.", "error");
    }
}

// Floating Toast Notification
function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;

    let icon = 'fa-info-circle';
    if (type === 'success') icon = 'fa-check-circle';
    if (type === 'error') icon = 'fa-circle-xmark';

    toast.innerHTML = `<i class="fa-solid ${icon}"></i> <span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateY(-10px)';
        toast.style.transition = 'all 0.3s ease';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// Utility: Escape HTML to prevent XSS
function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

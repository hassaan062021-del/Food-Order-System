/* ============================================
   Utility Functions
   ============================================ */

// Format currency
function formatPrice(amount) {
    return 'Rs. ' + parseFloat(amount).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

// Format date
function formatDate(dateStr) {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
}

// Format datetime
function formatDateTime(dateStr) {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleDateString('en-US', {
        year: 'numeric', month: 'short', day: 'numeric',
        hour: '2-digit', minute: '2-digit'
    });
}

// Time ago
function timeAgo(dateStr) {
    const now = new Date();
    const date = new Date(dateStr);
    const seconds = Math.floor((now - date) / 1000);
    if (seconds < 60) return 'Just now';
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return minutes + 'm ago';
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return hours + 'h ago';
    return formatDate(dateStr);
}

// Get status badge HTML
function getStatusBadge(status) {
    const s = status.toLowerCase();
    return `<span class="badge badge-${s}">${status.replace('_', ' ')}</span>`;
}

// Toast notification
function showToast(message, type = 'info') {
    let container = document.querySelector('.toast-container');
    if (!container) {
        container = document.createElement('div');
        container.className = 'toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `toast ${type}`;

    const icons = { success: 'fa-check-circle', error: 'fa-exclamation-circle', warning: 'fa-exclamation-triangle', info: 'fa-info-circle' };
    toast.innerHTML = `<i class="fas ${icons[type] || icons.info}"></i><span>${message}</span>`;
    container.appendChild(toast);

    setTimeout(() => toast.remove(), 3000);
}

// Cart management (localStorage)
const Cart = {
    KEY: 'fos_cart',

    getItems() {
        return JSON.parse(localStorage.getItem(this.KEY) || '[]');
    },

    addItem(item) {
        const items = this.getItems();
        const existing = items.find(i => i.menuItemId === item.menuItemId);
        if (existing) {
            existing.quantity += 1;
        } else {
            items.push({ ...item, quantity: 1 });
        }
        localStorage.setItem(this.KEY, JSON.stringify(items));
        this.updateBadge();
        return items;
    },

    updateQuantity(menuItemId, qty) {
        let items = this.getItems();
        if (qty <= 0) {
            items = items.filter(i => i.menuItemId !== menuItemId);
        } else {
            const item = items.find(i => i.menuItemId === menuItemId);
            if (item) item.quantity = qty;
        }
        localStorage.setItem(this.KEY, JSON.stringify(items));
        this.updateBadge();
        return items;
    },

    removeItem(menuItemId) {
        const items = this.getItems().filter(i => i.menuItemId !== menuItemId);
        localStorage.setItem(this.KEY, JSON.stringify(items));
        this.updateBadge();
        return items;
    },

    getTotal() {
        return this.getItems().reduce((sum, i) => sum + (i.unitPrice * i.quantity), 0);
    },

    getCount() {
        return this.getItems().reduce((sum, i) => sum + i.quantity, 0);
    },

    clear() {
        localStorage.removeItem(this.KEY);
        this.updateBadge();
    },

    updateBadge() {
        const badge = document.querySelector('.cart-count');
        if (badge) {
            const count = this.getCount();
            badge.textContent = count;
            badge.style.display = count > 0 ? 'flex' : 'none';
        }
    }
};

// Download PDF blob
function downloadPdf(blob, filename) {
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
}

// Debounce function
function debounce(func, wait) {
    let timeout;
    return function (...args) {
        clearTimeout(timeout);
        timeout = setTimeout(() => func.apply(this, args), wait);
    };
}

// Check auth status
async function checkAuth() {
    const res = await API.get('/api/auth/me');
    if (res && res.success) {
        const user = res.data;
        setupStaffSidebar(user.role);
        return user;
    }
    return null;
}

// Dynamically hide sidebar links based on staff roles
function setupStaffSidebar(role) {
    const sidebar = document.querySelector('.pos-sidebar');
    if (!sidebar) return; // Not on a staff page

    const links = sidebar.querySelectorAll('.sidebar-nav a');
    links.forEach(link => {
        const href = link.getAttribute('href');
        
        // Admin & Manager Only pages
        if (href.includes('index.html') || href.includes('menu-manage.html') || href.includes('reports.html')) {
            if (role !== 'ROLE_ADMIN' && role !== 'ROLE_MANAGER') {
                link.parentElement.style.display = 'none';
            }
        }
        
        // Admin Only pages
        if (href.includes('users.html')) {
            if (role !== 'ROLE_ADMIN') {
                link.parentElement.style.display = 'none';
            }
        }
        
        // Cashier pages (Admin, Manager, Cashier)
        if (href.includes('billing.html')) {
            if (role !== 'ROLE_ADMIN' && role !== 'ROLE_MANAGER' && role !== 'ROLE_CASHIER') {
                link.parentElement.style.display = 'none';
            }
        }
    });
}

// Navbar scroll effect
window.addEventListener('scroll', () => {
    const nav = document.querySelector('.navbar');
    if (nav) {
        nav.classList.toggle('scrolled', window.scrollY > 20);
    }
});

// Mobile menu toggle
document.addEventListener('DOMContentLoaded', () => {
    Cart.updateBadge();

    const toggle = document.querySelector('.menu-toggle');
    const nav = document.querySelector('.navbar-nav');
    if (toggle && nav) {
        toggle.addEventListener('click', () => nav.classList.toggle('active'));
    }
});

// Local category SVG image fallback in case external images fail to load
function getSvgPlaceholder(categoryName) {
    const name = (categoryName || '').toUpperCase();
    let iconPath = '';
    const bgColor = 'rgba(232, 126, 4, 0.08)';
    const strokeColor = '#e87e04';

    if (name.includes('FAST') || name.includes('BURGER') || name.includes('SANDWICH') || name.includes('FRIES')) {
        // Fast Food / Burger Icon
        iconPath = `<path d="M6 18c0-3.3 2.7-6 6-6h16c3.3 0 6 2.7 6 6H6z" fill="${strokeColor}"/>` +
                   `<rect x="4" y="20" width="32" height="4" rx="2" fill="#fff"/>` +
                   `<path d="M6 26c0 2.2 1.8 4 4 4h20c2.2 0 4-1.8 4-4H6z" fill="${strokeColor}"/>`;
    } else if (name.includes('PIZZA')) {
        // Pizza Slice Icon
        iconPath = `<path d="M20 4L34 28H6L20 4z" fill="none" stroke="${strokeColor}" stroke-width="2" stroke-linejoin="round"/>` +
                   `<circle cx="17" cy="12" r="1.5" fill="${strokeColor}"/>` +
                   `<circle cx="23" cy="18" r="1.5" fill="${strokeColor}"/>` +
                   `<circle cx="15" cy="20" r="1.5" fill="${strokeColor}"/>`;
    } else if (name.includes('DRINK') || name.includes('BEVERAGE') || name.includes('JUICE') || name.includes('COLADA') || name.includes('MARGARITA')) {
        // Drink Glass Icon
        iconPath = `<path d="M12 8h16l-3 22H15L12 8z" fill="none" stroke="${strokeColor}" stroke-width="2" stroke-linejoin="round"/>` +
                   `<path d="M10 8h20" stroke="${strokeColor}" stroke-width="2"/>` +
                   `<path d="M18 16h6" stroke="${strokeColor}" stroke-width="2"/>` +
                   `<path d="M20 8v-4h4" stroke="${strokeColor}" stroke-width="1.5" stroke-linecap="round"/>`;
    } else if (name.includes('DESSERT') || name.includes('SWEET') || name.includes('ICE') || name.includes('CAKE') || name.includes('CREAM')) {
        // Sweet / Ice Cream Cup
        iconPath = `<path d="M12 18h16v4c0 4.4-3.6 8-8 8s-8-3.6-8-8v-4z" fill="none" stroke="${strokeColor}" stroke-width="2"/>` +
                   `<path d="M20 18c-3 0-5-2-5-5s2-5 5-5 5 2 5 5-2 5-5 5z" fill="${strokeColor}"/>` +
                   `<path d="M15 13h10M20 8V4" stroke="#fff" stroke-width="2"/>`;
    } else if (name.includes('PASTA') || name.includes('NOODLE') || name.includes('LASAGNA') || name.includes('SPAGHETTI') || name.includes('FETTUCCINE')) {
        // Pasta / Noodles bowl
        iconPath = `<path d="M8 18c0 6.6 5.4 12 12 12s12-5.4 12-12H8z" fill="none" stroke="${strokeColor}" stroke-width="2"/>` +
                   `<path d="M6 18h28" stroke="${strokeColor}" stroke-width="2"/>` +
                   `<path d="M12 14c1-2 2-3 4-3s3 1 4 3 2 3 4 3 3-1 4-3" stroke="#fff" stroke-width="1.5" fill="none"/>`;
    } else {
        // Default Plate, Fork and Knife
        iconPath = `<circle cx="20" cy="20" r="10" fill="none" stroke="${strokeColor}" stroke-width="2"/>` +
                   `<path d="M6 12v16M34 12v16" stroke="${strokeColor}" stroke-width="2" stroke-linecap="round"/>` +
                   `<path d="M20 15v10" stroke="#fff" stroke-width="1.5"/>`;
    }

    const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40" width="100%" height="100%">` +
                `<rect width="40" height="40" fill="#151525"/>` +
                `<circle cx="20" cy="20" r="14" fill="${bgColor}"/>` +
                `${iconPath}` +
                `</svg>`;
    return 'data:image/svg+xml;utf8,' + encodeURIComponent(svg);
}

// ── Theme Management (Light / Dark) ──
(function() {
    const theme = localStorage.getItem('theme') || 'dark';
    if (theme === 'light') {
        document.documentElement.classList.add('light-theme');
    }
})();

function initThemeToggle() {
    const currentTheme = localStorage.getItem('theme') || 'dark';
    
    // 1. Customer Interface (Navbar)
    const navMenu = document.getElementById('navMenu');
    if (navMenu && !document.getElementById('themeToggleBtn')) {
        const themeLi = document.createElement('li');
        themeLi.className = 'theme-toggle-item';
        themeLi.innerHTML = `
            <a href="javascript:void(0)" id="themeToggleBtn" style="cursor: pointer;">
                <i class="fas ${currentTheme === 'light' ? 'fa-moon' : 'fa-sun'}"></i>
                <span class="theme-text">${currentTheme === 'light' ? 'Dark Mode' : 'Light Mode'}</span>
            </a>
        `;
        navMenu.appendChild(themeLi);
        document.getElementById('themeToggleBtn').addEventListener('click', toggleTheme);
    }
    
    // 2. POS Interface (Sidebar Footer)
    const sidebarFooter = document.querySelector('.sidebar-footer');
    if (sidebarFooter && !document.getElementById('themeToggleBtn')) {
        const themeBtn = document.createElement('button');
        themeBtn.id = 'themeToggleBtn';
        themeBtn.className = 'btn btn-ghost btn-sm mt-1';
        themeBtn.style.cssText = 'width: 100%; display: flex; align-items: center; justify-content: center; gap: 8px; margin-top: 8px; margin-bottom: 8px;';
        themeBtn.innerHTML = `<i class="fas ${currentTheme === 'light' ? 'fa-moon' : 'fa-sun'}"></i> <span class="theme-text">${currentTheme === 'light' ? 'Dark Mode' : 'Light Mode'}</span>`;
        
        const logoutBtn = sidebarFooter.querySelector('a[href*="logout"]');
        if (logoutBtn) {
            sidebarFooter.insertBefore(themeBtn, logoutBtn);
        } else {
            sidebarFooter.appendChild(themeBtn);
        }
        themeBtn.addEventListener('click', toggleTheme);
    }
    
    // 3. Kitchen Interface (Header Actions)
    const kitchenActions = document.querySelector('.kitchen-title-bar div[style*="display:flex"]');
    if (kitchenActions && !document.getElementById('themeToggleBtn')) {
        const themeBtn = document.createElement('button');
        themeBtn.id = 'themeToggleBtn';
        themeBtn.className = 'audio-toggle';
        themeBtn.style.cssText = 'display: inline-flex; align-items: center; gap: 8px; border: 1px solid var(--border-color); padding: 8px 12px; border-radius: 8px; cursor: pointer; color: var(--text-secondary); background: rgba(255,255,255,0.05); font-family: var(--font-sans); font-size: 0.95rem; font-weight: 500;';
        themeBtn.innerHTML = `<i class="fas ${currentTheme === 'light' ? 'fa-moon' : 'fa-sun'}"></i> <span class="theme-text">${currentTheme === 'light' ? 'Dark Theme' : 'Light Theme'}</span>`;
        
        kitchenActions.insertBefore(themeBtn, kitchenActions.firstChild);
        themeBtn.addEventListener('click', toggleTheme);
    }
}

function toggleTheme() {
    const isLight = document.documentElement.classList.contains('light-theme');
    const newTheme = isLight ? 'dark' : 'light';
    
    if (newTheme === 'light') {
        document.documentElement.classList.add('light-theme');
        localStorage.setItem('theme', 'light');
    } else {
        document.documentElement.classList.remove('light-theme');
        localStorage.setItem('theme', 'dark');
    }
    
    // Update all theme toggle buttons present on the page
    const buttons = document.querySelectorAll('#themeToggleBtn');
    buttons.forEach(btn => {
        const icon = btn.querySelector('i');
        const textSpan = btn.querySelector('.theme-text');
        
        if (newTheme === 'light') {
            if (icon) icon.className = 'fas fa-moon';
            if (textSpan) textSpan.textContent = btn.tagName === 'A' ? 'Dark Mode' : (btn.className.includes('audio-toggle') ? 'Dark Theme' : 'Dark Mode');
        } else {
            if (icon) icon.className = 'fas fa-sun';
            if (textSpan) textSpan.textContent = btn.tagName === 'A' ? 'Light Mode' : (btn.className.includes('audio-toggle') ? 'Light Theme' : 'Light Mode');
        }
    });
}

// Hook theme toggle initialization on load
document.addEventListener('DOMContentLoaded', () => {
    initThemeToggle();
});

// Register Service Worker for PWA offline capability
if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
        navigator.serviceWorker.register('/service-worker.js')
            .then(reg => console.log('Service Worker registered successfully!', reg.scope))
            .catch(err => console.log('Service Worker registration failed:', err));
    });
}


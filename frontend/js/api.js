/* ============================================
   API Utility — Fetch wrapper with error handling
   ============================================ */
const API = {
    baseUrl: '',

    async request(url, options = {}) {
        const defaults = {
            headers: { 'Content-Type': 'application/json' },
            credentials: 'same-origin'
        };
        const config = { ...defaults, ...options };
        if (options.body && typeof options.body === 'object') {
            config.body = JSON.stringify(options.body);
        }

        try {
            const response = await fetch(this.baseUrl + url, config);

            if (response.status === 401) {
                if (!window.location.pathname.includes('login')) {
                    window.location.href = '/login.html';
                }
                return null;
            }

            if (response.status === 403) {
                return { success: false, message: 'Access denied' };
            }

            if (response.headers.get('content-type')?.includes('application/pdf')) {
                return response.blob();
            }

            // Handle redirect to login page (Spring Security form login)
            if (response.redirected && response.url.includes('login')) {
                window.location.href = '/login.html';
                return null;
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('API Error:', error);
            return { success: false, message: error.message };
        }
    },

    get(url) {
        return this.request(url);
    },

    post(url, body) {
        return this.request(url, { method: 'POST', body });
    },

    put(url, body) {
        return this.request(url, { method: 'PUT', body });
    },

    delete(url) {
        return this.request(url, { method: 'DELETE' });
    }
};

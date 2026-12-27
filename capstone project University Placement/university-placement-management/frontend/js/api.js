// Shared API, Auth Storage, UI Toast, and Formatting Helpers
(function () {
  const SESSION_KEY = "upms_session";

  function getSession() {
    try {
      return JSON.parse(localStorage.getItem(SESSION_KEY) || "null");
    } catch {
      return null;
    }
  }

  function setSession(session) {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  }

  function clearSession() {
    localStorage.removeItem(SESSION_KEY);
  }

  function requireAuth(expectedRole) {
    const s = getSession();
    if (!s || !s.token) {
      window.location.href = "login.html";
      return null;
    }
    if (expectedRole && s.role !== expectedRole) {
      const target = s.role === "OFFICER" ? "officer-dashboard.html"
        : s.role === "RECRUITER" ? "recruiter-dashboard.html"
        : "student-dashboard.html";
      window.location.href = target;
      return null;
    }
    return s;
  }

  function logout() {
    clearSession();
    window.location.href = "login.html";
  }

  async function apiRequest(url, options = {}) {
    const session = getSession();
    const headers = Object.assign({}, options.headers || {});
    if (session && session.token) {
      headers["Authorization"] = "Bearer " + session.token;
    }
    if (!(options.body instanceof FormData) && options.body && !headers["Content-Type"]) {
      headers["Content-Type"] = "application/json";
    }

    const fetchOpts = Object.assign({}, options, { headers });
    if (fetchOpts.body && typeof fetchOpts.body === "object" && !(fetchOpts.body instanceof FormData)) {
      fetchOpts.body = JSON.stringify(fetchOpts.body);
    }

    const response = await fetch(url, fetchOpts);
    const text = await response.text();
    let data = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = { message: text };
    }

    if (!response.ok) {
      const err = new Error((data && data.message) || `Request failed (${response.status})`);
      err.status = response.status;
      err.data = data;
      throw err;
    }
    return data;
  }

  function showToast(message, type = "success") {
    let container = document.getElementById("toastContainer");
    if (!container) {
      container = document.createElement("div");
      container.id = "toastContainer";
      document.body.appendChild(container);
    }
    const bg = type === "danger" ? "bg-danger text-white"
      : type === "warning" ? "bg-warning text-dark"
      : type === "info" ? "bg-primary text-white"
      : "bg-success text-white";
    const id = "toast_" + Date.now() + Math.floor(Math.random() * 999);
    const html = `
      <div id="${id}" class="toast align-items-center ${bg} border-0 shadow mb-2" role="alert">
        <div class="d-flex">
          <div class="toast-body fw-medium">${escapeHtml(message)}</div>
          <button type="button" class="btn-close ${type === "warning" ? "" : "btn-close-white"} me-2 m-auto" data-bs-dismiss="toast"></button>
        </div>
      </div>`;
    container.insertAdjacentHTML("beforeend", html);
    const el = document.getElementById(id);
    const toast = new bootstrap.Toast(el, { delay: 4200 });
    toast.show();
    el.addEventListener("hidden.bs.toast", () => el.remove());
  }

  function escapeHtml(value) {
    return String(value ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function statusBadge(status) {
    const s = String(status || "").toUpperCase();
    let cls = "pill-neutral";
    if (["SELECTED", "OFFER_ACCEPTED", "PUBLISHED", "PASSED", "ACTIVE", "COMPLETED", "PLACED"].includes(s)) cls = "pill-success";
    else if (["APPLIED", "APTITUDE_SCHEDULED", "TECHNICAL_SCHEDULED", "INTERVIEW_SCHEDULED", "SCHEDULED", "ONLINE"].includes(s)) cls = "pill-info";
    else if (["SHORTLISTED", "APTITUDE_PASSED", "TECHNICAL_PASSED"].includes(s)) cls = "pill-purple";
    else if (["PENDING", "DRAFT"].includes(s)) cls = "pill-warning";
    else if (["REJECTED", "FAILED", "APTITUDE_FAILED", "TECHNICAL_FAILED", "CLOSED", "OFFER_DECLINED", "CANCELLED"].includes(s)) cls = "pill-danger";
    return `<span class="status-pill ${cls}">${escapeHtml(s.replaceAll("_", " "))}</span>`;
  }

  function formatDate(d) {
    if (!d) return "—";
    try {
      return new Date(d).toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" });
    } catch {
      return String(d);
    }
  }

  function formatDateTime(d) {
    if (!d) return "—";
    try {
      return new Date(d).toLocaleString("en-IN", {
        day: "2-digit", month: "short", year: "numeric",
        hour: "2-digit", minute: "2-digit"
      });
    } catch {
      return String(d);
    }
  }

  function initSidebarNavigation(onSectionChange) {
    const sidebar = document.querySelector(".sidebar");
    const backdrop = document.querySelector(".sidebar-backdrop");
    const toggleBtn = document.getElementById("sidebarToggle");
    if (toggleBtn && sidebar && backdrop) {
      toggleBtn.addEventListener("click", () => {
        sidebar.classList.toggle("open");
        backdrop.classList.toggle("show");
      });
      backdrop.addEventListener("click", () => {
        sidebar.classList.remove("open");
        backdrop.classList.remove("show");
      });
    }
    document.querySelectorAll("[data-section]").forEach(btn => {
      btn.addEventListener("click", () => {
        const target = btn.getAttribute("data-section");
        document.querySelectorAll(".sidebar-link[data-section]").forEach(b => b.classList.remove("active"));
        document.querySelectorAll(`.sidebar-link[data-section="${target}"]`).forEach(b => b.classList.add("active"));
        document.querySelectorAll(".section-pane").forEach(p => p.classList.remove("active"));
        const pane = document.getElementById("section-" + target);
        if (pane) pane.classList.add("active");
        const titleEl = document.getElementById("pageTitle");
        if (titleEl && btn.dataset.title) titleEl.textContent = btn.dataset.title;
        if (sidebar && backdrop) {
          sidebar.classList.remove("open");
          backdrop.classList.remove("show");
        }
        if (typeof onSectionChange === "function") onSectionChange(target);
      });
    });
  }

  window.UPMS = {
    getSession,
    setSession,
    clearSession,
    requireAuth,
    logout,
    apiRequest,
    showToast,
    escapeHtml,
    statusBadge,
    formatDate,
    formatDateTime,
    initSidebarNavigation
  };
})();

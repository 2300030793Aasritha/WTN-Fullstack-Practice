// Login and Registration logic
function fillDemo(email, password) {
  document.getElementById("loginEmail").value = email;
  document.getElementById("loginPassword").value = password;
}

async function handleLogin(event) {
  event.preventDefault();
  const btn = document.getElementById("loginBtn");
  const alertBox = document.getElementById("loginAlert");
  alertBox.classList.add("d-none");
  btn.disabled = true;
  btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2"></span>Signing in...`;

  try {
    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;
    const data = await UPMS.apiRequest(`${API_CONFIG.AUTH}/login`, {
      method: "POST",
      body: { email, password }
    });
    UPMS.setSession(data);
    UPMS.showToast("Welcome back, " + data.fullName + "!");
    setTimeout(() => {
      if (data.role === "OFFICER") window.location.href = "officer-dashboard.html";
      else if (data.role === "RECRUITER") window.location.href = "recruiter-dashboard.html";
      else window.location.href = "student-dashboard.html";
    }, 350);
  } catch (err) {
    alertBox.textContent = err.message || "Unable to login. Ensure AuthService (8081) is running.";
    alertBox.classList.remove("d-none");
  } finally {
    btn.disabled = false;
    btn.innerHTML = `<i class="bi bi-box-arrow-in-right me-1"></i> Sign In`;
  }
}

function toggleRoleFields() {
  const role = document.getElementById("regRole").value;
  document.getElementById("studentFields").classList.toggle("d-none", role !== "STUDENT");
  document.getElementById("recruiterFields").classList.toggle("d-none", role !== "RECRUITER");
  if (role === "RECRUITER") {
    loadCompaniesForSelect();
  }
}

async function loadCompaniesForSelect() {
  const select = document.getElementById("regCompanyId");
  if (!select || select.dataset.loaded === "true") return;
  try {
    const companies = await UPMS.apiRequest(`${API_CONFIG.COMPANY}/companies`);
    select.innerHTML = `<option value="">-- Register a New Company Below --</option>` +
      companies.map(c => `<option value="${c.id}">${UPMS.escapeHtml(c.name)} (${UPMS.escapeHtml(c.industry)})</option>`).join("");
    select.dataset.loaded = "true";
  } catch {
    select.innerHTML = `<option value="">-- Register a New Company Below --</option>`;
  }
}

function toggleNewCompanyFields() {
  const val = document.getElementById("regCompanyId").value;
  document.getElementById("newCompanyFields").classList.toggle("d-none", !!val);
}

async function handleRegister(event) {
  event.preventDefault();
  const btn = document.getElementById("regBtn");
  const alertBox = document.getElementById("regAlert");
  alertBox.classList.add("d-none");
  btn.disabled = true;
  btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2"></span>Creating account...`;

  try {
    const role = document.getElementById("regRole").value;
    const payload = {
      fullName: document.getElementById("regFullName").value.trim(),
      email: document.getElementById("regEmail").value.trim(),
      password: document.getElementById("regPassword").value,
      phone: document.getElementById("regPhone").value.trim(),
      role
    };

    if (role === "STUDENT") {
      payload.rollNumber = document.getElementById("regRollNumber").value.trim();
      payload.department = document.getElementById("regDepartment").value.trim() || "Engineering";
      payload.branch = document.getElementById("regBranch").value;
      payload.cgpa = parseFloat(document.getElementById("regCgpa").value || "0");
      payload.activeBacklogs = parseInt(document.getElementById("regActiveBacklogs").value || "0", 10);
      payload.totalBacklogs = parseInt(document.getElementById("regTotalBacklogs").value || "0", 10);
      payload.graduationYear = parseInt(document.getElementById("regGradYear").value || "2027", 10);
      payload.skills = document.getElementById("regSkills").value.trim();
    } else if (role === "RECRUITER") {
      const cid = document.getElementById("regCompanyId").value;
      payload.designation = document.getElementById("regDesignation").value.trim() || "Campus Recruiter";
      if (cid) {
        payload.companyId = parseInt(cid, 10);
      } else {
        payload.companyName = document.getElementById("regCompanyName").value.trim();
        payload.companyIndustry = document.getElementById("regCompanyIndustry").value.trim() || "Technology";
        payload.companyHeadquarters = document.getElementById("regCompanyHq").value.trim() || "India";
        payload.companyWebsite = document.getElementById("regCompanyWebsite").value.trim();
      }
    }

    const data = await UPMS.apiRequest(`${API_CONFIG.AUTH}/register`, {
      method: "POST",
      body: payload
    });
    UPMS.setSession(data);
    UPMS.showToast("Account created successfully!");
    setTimeout(() => {
      if (data.role === "OFFICER") window.location.href = "officer-dashboard.html";
      else if (data.role === "RECRUITER") window.location.href = "recruiter-dashboard.html";
      else window.location.href = "student-dashboard.html";
    }, 450);
  } catch (err) {
    alertBox.textContent = err.message || "Registration failed.";
    alertBox.classList.remove("d-none");
  } finally {
    btn.disabled = false;
    btn.innerHTML = `<i class="bi bi-person-plus me-1"></i> Create Account`;
  }
}

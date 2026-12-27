// Placement Officer Dashboard Logic
const session = UPMS.requireAuth("OFFICER");
let companiesCache = [];
let drivesCache = [];
let branchChart, companyChart, statusChart;

document.getElementById("sidebarUserName").textContent = session.fullName;
document.getElementById("sidebarUserEmail").textContent = session.email;

UPMS.initSidebarNavigation((section) => {
  if (section === "analytics") loadAnalytics();
  if (section === "students") loadStudents();
  if (section === "companies") loadCompanies();
  if (section === "drives") loadDrives();
  if (section === "applications") loadApplications();
  if (section === "interviews") loadInterviews();
  if (section === "notifications") loadRecentNotifs();
});

async function refreshAll() {
  await Promise.all([loadCompanies(), loadDrives(), loadAnalytics(), loadStudents(), loadApplications(), loadInterviews(), loadRecentNotifs()]);
}

async function loadAnalytics() {
  try {
    const a = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/analytics`);
    document.getElementById("anTotalStudents").textContent = a.totalStudents ?? 0;
    document.getElementById("anTotalCompanies").textContent = a.totalCompanies ?? 0;
    document.getElementById("anTotalDrives").textContent = a.totalDrives ?? 0;
    document.getElementById("anTotalApps").textContent = a.totalApplications ?? 0;
    document.getElementById("anEligible").textContent = a.eligibleStudents ?? 0;
    document.getElementById("anShortlisted").textContent = a.shortlistedStudents ?? 0;
    document.getElementById("anSelected").textContent = a.selectedStudents ?? 0;
    document.getElementById("anRejected").textContent = a.rejectedStudents ?? 0;
    document.getElementById("anPlacementPct").textContent = a.overallPlacementPercentage ?? 0;
    document.getElementById("anPlacedCount").textContent = a.placedStudents ?? 0;
    document.getElementById("anTotalForPct").textContent = a.totalStudents ?? 0;
    document.getElementById("anHighestPkg").textContent = `${a.highestPackageLpa ?? 0} LPA`;
    document.getElementById("anProgressBar").style.width = `${Math.min(100, a.overallPlacementPercentage ?? 0)}%`;

    const branchStats = a.branchWiseStats || [];
    const compStats = a.companyWiseStats || [];
    const statusDist = a.statusDistribution || {};

    // Branch Chart
    if (branchChart) branchChart.destroy();
    branchChart = new Chart(document.getElementById("branchChart"), {
      type: "bar",
      data: {
        labels: branchStats.map(b => b.branch),
        datasets: [
          { label: "Total Students", data: branchStats.map(b => b.totalStudents), backgroundColor: "#93c5fd", borderRadius: 6 },
          { label: "Placed Students", data: branchStats.map(b => b.placedStudents), backgroundColor: "#1d4ed8", borderRadius: 6 }
        ]
      },
      options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 } } } }
    });

    // Company Chart
    if (companyChart) companyChart.destroy();
    companyChart = new Chart(document.getElementById("companyChart"), {
      type: "bar",
      data: {
        labels: compStats.map(c => c.companyName),
        datasets: [
          { label: "Applications", data: compStats.map(c => c.totalApplications), backgroundColor: "#cbd5e1", borderRadius: 6 },
          { label: "Shortlisted", data: compStats.map(c => c.shortlistedCount), backgroundColor: "#f59e0b", borderRadius: 6 },
          { label: "Selected", data: compStats.map(c => c.selectedCount), backgroundColor: "#059669", borderRadius: 6 }
        ]
      },
      options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 } } } }
    });

    // Status Doughnut Chart
    if (statusChart) statusChart.destroy();
    const sLabels = Object.keys(statusDist);
    statusChart = new Chart(document.getElementById("statusChart"), {
      type: "doughnut",
      data: {
        labels: sLabels.map(s => s.replaceAll("_", " ")),
        datasets: [{
          data: Object.values(statusDist),
          backgroundColor: ["#059669", "#2563eb", "#7c3aed", "#f59e0b", "#dc2626", "#0891b2", "#64748b", "#db2777"]
        }]
      },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } }
    });

    document.getElementById("companyStatsTable").innerHTML = compStats.length
      ? compStats.map(c => `<tr>
          <td class="fw-semibold">${UPMS.escapeHtml(c.companyName)}</td>
          <td>${c.drivesCount}</td><td>${c.totalApplications}</td>
          <td>${c.shortlistedCount}</td><td class="text-success fw-bold">${c.selectedCount}</td>
          <td>${c.averagePackageLpa} LPA</td>
        </tr>`).join("")
      : `<tr><td colspan="6" class="text-center text-muted py-4">No placement activity yet.</td></tr>`;
  } catch (err) {
    UPMS.showToast("Analytics unavailable: " + err.message, "warning");
  }
}

// ---- Students ----
async function loadStudents() {
  const params = new URLSearchParams();
  const s = document.getElementById("stuSearch").value.trim();
  const b = document.getElementById("stuBranch").value;
  const min = document.getElementById("stuMinCgpa").value;
  const p = document.getElementById("stuPlaced").value;
  if (s) params.set("search", s);
  if (b) params.set("branch", b);
  if (min) params.set("minCgpa", min);
  if (p) params.set("placed", p);

  const list = await UPMS.apiRequest(`${API_CONFIG.STUDENT}?${params.toString()}`);
  document.getElementById("stuCountBadge").textContent = `${list.length} student(s)`;
  document.getElementById("studentsTableBody").innerHTML = list.length
    ? list.map(st => `<tr>
        <td class="fw-medium">${UPMS.escapeHtml(st.rollNumber)}</td>
        <td><div class="fw-semibold">${UPMS.escapeHtml(st.fullName)}</div><div class="small text-muted">${UPMS.escapeHtml(st.email)}</div></td>
        <td><span class="badge bg-light text-dark border">${UPMS.escapeHtml(st.branch)}</span></td>
        <td class="fw-bold text-primary">${Number(st.cgpa).toFixed(2)}</td>
        <td>${st.activeBacklogs} active / ${st.totalBacklogs} total</td>
        <td>${st.graduationYear}</td>
        <td>${st.placed ? `<span class="status-pill pill-success">PLACED (${UPMS.escapeHtml(st.placedCompany || "")})</span>` : `<span class="status-pill pill-neutral">UNPLACED</span>`}</td>
        <td>
          <button class="btn btn-sm btn-outline-primary me-1" onclick='viewStudentDetail(${JSON.stringify(st).replace(/'/g, "&apos;")})'><i class="bi bi-eye"></i></button>
          <button class="btn btn-sm btn-outline-danger" onclick="deleteStudent(${st.id})"><i class="bi bi-trash"></i></button>
        </td>
      </tr>`).join("")
    : `<tr><td colspan="8" class="text-center text-muted py-4">No students match your filters.</td></tr>`;
}

function viewStudentDetail(st) {
  document.getElementById("actionModalTitle").textContent = `${st.fullName} (${st.rollNumber})`;
  document.getElementById("actionModalBody").innerHTML = `
    <div class="row g-3 small">
      <div class="col-md-6"><strong>Email:</strong> ${UPMS.escapeHtml(st.email)}</div>
      <div class="col-md-6"><strong>Phone:</strong> ${UPMS.escapeHtml(st.phone || "—")}</div>
      <div class="col-md-4"><strong>Department:</strong> ${UPMS.escapeHtml(st.department)}</div>
      <div class="col-md-4"><strong>Branch:</strong> ${UPMS.escapeHtml(st.branch)}</div>
      <div class="col-md-4"><strong>Graduation Year:</strong> ${st.graduationYear}</div>
      <div class="col-md-4"><strong>CGPA:</strong> <span class="text-primary fw-bold">${st.cgpa}</span></div>
      <div class="col-md-4"><strong>Active Backlogs:</strong> ${st.activeBacklogs}</div>
      <div class="col-md-4"><strong>Total Backlogs:</strong> ${st.totalBacklogs}</div>
      <div class="col-md-6"><strong>10th %:</strong> ${st.tenthPercentage ?? "—"}</div>
      <div class="col-md-6"><strong>12th %:</strong> ${st.twelfthPercentage ?? "—"}</div>
      <div class="col-12"><strong>Skills:</strong> ${UPMS.escapeHtml(st.skills || "—")}</div>
      <div class="col-12"><strong>Resume:</strong> ${st.resumeUrl ? `<a href="${UPMS.escapeHtml(st.resumeUrl)}" target="_blank">Open Resume</a>` : "Not uploaded"}</div>
    </div>`;
  new bootstrap.Modal(document.getElementById("actionModal")).show();
}

async function deleteStudent(id) {
  if (!confirm("Delete this student profile?")) return;
  try {
    await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${id}`, { method: "DELETE" });
    UPMS.showToast("Student deleted.");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

// ---- Companies ----
async function loadCompanies() {
  const s = (document.getElementById("compSearch")?.value || "").trim();
  const url = s ? `${API_CONFIG.COMPANY}/companies?search=${encodeURIComponent(s)}` : `${API_CONFIG.COMPANY}/companies`;
  companiesCache = await UPMS.apiRequest(url);
  document.getElementById("companiesTableBody").innerHTML = companiesCache.length
    ? companiesCache.map(c => `<tr>
        <td><div class="d-flex align-items-center gap-2">
          <img src="${UPMS.escapeHtml(c.logoUrl || "")}" width="34" height="34" class="rounded-2" alt="">
          <div><div class="fw-semibold">${UPMS.escapeHtml(c.name)}</div><div class="small text-muted">${UPMS.escapeHtml(c.website || "")}</div></div>
        </div></td>
        <td>${UPMS.escapeHtml(c.industry)}</td>
        <td>${UPMS.escapeHtml(c.headquarters || "—")}</td>
        <td><div class="small">${UPMS.escapeHtml(c.contactEmail)}</div><div class="small text-muted">${UPMS.escapeHtml(c.contactPhone || "")}</div></td>
        <td>${UPMS.statusBadge(c.status)}</td>
        <td>
          <button class="btn btn-sm btn-outline-primary me-1" onclick='openCompanyModal(${JSON.stringify(c).replace(/'/g, "&apos;")})'><i class="bi bi-pencil"></i></button>
          <button class="btn btn-sm btn-outline-danger" onclick="deleteCompany(${c.id})"><i class="bi bi-trash"></i></button>
        </td>
      </tr>`).join("")
    : `<tr><td colspan="6" class="text-center text-muted py-4">No companies registered yet.</td></tr>`;

  const drvSel = document.getElementById("drvCompanyId");
  if (drvSel) {
    drvSel.innerHTML = companiesCache.map(c => `<option value="${c.id}">${UPMS.escapeHtml(c.name)}</option>`).join("");
  }
}

function openCompanyModal(company = null) {
  document.getElementById("companyModalTitle").textContent = company ? "Edit Company" : "Register Company";
  document.getElementById("compId").value = company ? company.id : "";
  document.getElementById("compName").value = company ? company.name : "";
  document.getElementById("compIndustry").value = company ? company.industry : "";
  document.getElementById("compEmail").value = company ? company.contactEmail : "";
  document.getElementById("compPhone").value = company ? (company.contactPhone || "") : "";
  document.getElementById("compHq").value = company ? (company.headquarters || "") : "";
  document.getElementById("compWebsite").value = company ? (company.website || "") : "";
  document.getElementById("compDesc").value = company ? (company.description || "") : "";
  new bootstrap.Modal(document.getElementById("companyModal")).show();
}

async function saveCompany(e) {
  e.preventDefault();
  const id = document.getElementById("compId").value;
  const payload = {
    name: document.getElementById("compName").value.trim(),
    industry: document.getElementById("compIndustry").value.trim(),
    contactEmail: document.getElementById("compEmail").value.trim(),
    contactPhone: document.getElementById("compPhone").value.trim(),
    headquarters: document.getElementById("compHq").value.trim(),
    website: document.getElementById("compWebsite").value.trim(),
    description: document.getElementById("compDesc").value.trim(),
    status: "ACTIVE"
  };
  try {
    if (id) await UPMS.apiRequest(`${API_CONFIG.COMPANY}/companies/${id}`, { method: "PUT", body: payload });
    else await UPMS.apiRequest(`${API_CONFIG.COMPANY}/companies`, { method: "POST", body: payload });
    bootstrap.Modal.getInstance(document.getElementById("companyModal")).hide();
    UPMS.showToast("Company saved successfully!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

async function deleteCompany(id) {
  if (!confirm("Delete this company and its related drives?")) return;
  try {
    await UPMS.apiRequest(`${API_CONFIG.COMPANY}/companies/${id}`, { method: "DELETE" });
    UPMS.showToast("Company deleted.");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

// ---- Placement Drives ----
async function loadDrives() {
  const st = document.getElementById("driveStatusFilter").value;
  const url = st ? `${API_CONFIG.PLACEMENT}?status=${st}` : API_CONFIG.PLACEMENT;
  drivesCache = await UPMS.apiRequest(url);
  document.getElementById("drivesTableBody").innerHTML = drivesCache.length
    ? drivesCache.map(item => {
        const d = item.drive, c = item.criteria || {};
        return `<tr>
          <td class="fw-semibold">${UPMS.escapeHtml(d.companyName)}</td>
          <td><div>${UPMS.escapeHtml(d.title)}</div><div class="small text-muted">${UPMS.escapeHtml(d.jobRole)}</div></td>
          <td class="text-success fw-bold">${d.packageLpa} LPA</td>
          <td>${c.minCgpa ?? 0}</td>
          <td class="small">${UPMS.escapeHtml(c.allowedBranches || "ALL")}</td>
          <td>${UPMS.formatDate(d.driveDate)}</td>
          <td>${UPMS.statusBadge(d.status)}</td>
          <td class="text-nowrap">
            <button class="btn btn-sm btn-outline-info me-1" title="Eligible Students" onclick="showEligibleStudents(${d.id}, '${UPMS.escapeHtml(d.title)}')"><i class="bi bi-people"></i></button>
            ${d.status !== "PUBLISHED" ? `<button class="btn btn-sm btn-outline-success me-1" title="Publish" onclick="publishDrive(${d.id})"><i class="bi bi-megaphone"></i></button>` : ""}
            ${d.status === "PUBLISHED" ? `<button class="btn btn-sm btn-outline-warning me-1" title="Close" onclick="closeDrive(${d.id})"><i class="bi bi-lock"></i></button>` : ""}
            <button class="btn btn-sm btn-outline-danger" title="Delete" onclick="deleteDrive(${d.id})"><i class="bi bi-trash"></i></button>
          </td>
        </tr>`;
      }).join("")
    : `<tr><td colspan="8" class="text-center text-muted py-4">No placement drives found.</td></tr>`;

  const sel = document.getElementById("appDriveFilter");
  if (sel) {
    const prev = sel.value;
    sel.innerHTML = `<option value="">All Drives</option>` +
      drivesCache.map(item => `<option value="${item.drive.id}">${UPMS.escapeHtml(item.drive.companyName)} - ${UPMS.escapeHtml(item.drive.title)}</option>`).join("");
    sel.value = prev;
  }
}

function openDriveModal() {
  document.getElementById("driveModalTitle").textContent = "Create Placement Drive";
  document.getElementById("drvId").value = "";
  const today = new Date().toISOString().split("T")[0];
  document.getElementById("drvDate").value = today;
  document.getElementById("drvDeadline").value = today;
  new bootstrap.Modal(document.getElementById("driveModal")).show();
}

async function saveDrive(e) {
  e.preventDefault();
  const payload = {
    companyId: parseInt(document.getElementById("drvCompanyId").value, 10),
    title: document.getElementById("drvTitle").value.trim(),
    jobRole: document.getElementById("drvRole").value.trim(),
    packageLpa: parseFloat(document.getElementById("drvPackage").value),
    openings: parseInt(document.getElementById("drvOpenings").value || "1", 10),
    location: document.getElementById("drvLocation").value.trim(),
    driveDate: document.getElementById("drvDate").value,
    applicationDeadline: document.getElementById("drvDeadline").value,
    requiredSkills: document.getElementById("drvSkills").value.trim(),
    description: document.getElementById("drvDesc").value.trim(),
    status: document.getElementById("drvStatus").value,
    criteria: {
      minCgpa: parseFloat(document.getElementById("critCgpa").value || "0"),
      maxActiveBacklogs: parseInt(document.getElementById("critActiveB").value || "0", 10),
      maxTotalBacklogs: parseInt(document.getElementById("critTotalB").value || "10", 10),
      allowedGraduationYears: document.getElementById("critYears").value.trim() || "2026,2027",
      allowedBranches: document.getElementById("critBranches").value.trim() || "ALL",
      minTenthPercentage: parseFloat(document.getElementById("crit10").value || "0"),
      minTwelfthPercentage: parseFloat(document.getElementById("crit12").value || "0")
    }
  };
  try {
    await UPMS.apiRequest(API_CONFIG.PLACEMENT, { method: "POST", body: payload });
    bootstrap.Modal.getInstance(document.getElementById("driveModal")).hide();
    UPMS.showToast("Placement drive created!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

async function publishDrive(id) {
  await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}/${id}/publish`, { method: "PATCH" });
  UPMS.showToast("Drive published & students notified!");
  refreshAll();
}

async function closeDrive(id) {
  await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}/${id}/close`, { method: "PATCH" });
  UPMS.showToast("Drive closed.");
  refreshAll();
}

async function deleteDrive(id) {
  if (!confirm("Delete this placement drive?")) return;
  await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}/${id}`, { method: "DELETE" });
  UPMS.showToast("Drive deleted.");
  refreshAll();
}

async function showEligibleStudents(driveId, title) {
  try {
    const list = await UPMS.apiRequest(`${API_CONFIG.ELIGIBILITY}/drive/${driveId}/students?eligibleOnly=true`);
    document.getElementById("actionModalTitle").textContent = `Eligible Students — ${title}`;
    document.getElementById("actionModalBody").innerHTML = list.length
      ? `<table class="table table-sm table-modern"><thead><tr><th>Roll</th><th>Student</th><th>Branch</th><th>CGPA</th><th>Status</th></tr></thead><tbody>
          ${list.map(e => `<tr><td>${UPMS.escapeHtml(e.rollNumber)}</td><td>${UPMS.escapeHtml(e.studentName)}</td><td>${UPMS.escapeHtml(e.studentBranch)}</td><td>${e.studentCgpa}</td><td><span class="status-pill pill-success">ELIGIBLE</span></td></tr>`).join("")}
        </tbody></table>`
      : `<div class="empty-state py-3">No students meet the eligibility criteria yet.</div>`;
    new bootstrap.Modal(document.getElementById("actionModal")).show();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

// ---- Applications Pipeline ----
async function loadApplications() {
  const params = new URLSearchParams();
  const d = document.getElementById("appDriveFilter").value;
  const s = document.getElementById("appStatusFilter").value;
  if (d) params.set("driveId", d);
  if (s) params.set("status", s);
  const apps = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}?${params.toString()}`);

  document.getElementById("appsTableBody").innerHTML = apps.length
    ? apps.map(a => `<tr>
        <td class="fw-semibold">${UPMS.escapeHtml(a.studentName)}</td>
        <td>${UPMS.escapeHtml(a.studentBranch)} / <strong>${a.studentCgpa}</strong></td>
        <td><div class="fw-semibold">${UPMS.escapeHtml(a.companyName)}</div><div class="small text-muted">${UPMS.escapeHtml(a.driveTitle)}</div></td>
        <td class="text-success fw-semibold">${a.packageLpa} LPA</td>
        <td>${UPMS.statusBadge(a.status)}</td>
        <td class="text-nowrap">
          <button class="btn btn-sm btn-outline-primary me-1" title="Aptitude Score" onclick="openTestModal(${a.id}, 'aptitude', '${UPMS.escapeHtml(a.studentName)}')">Apt</button>
          <button class="btn btn-sm btn-outline-info me-1" title="Technical Score" onclick="openTestModal(${a.id}, 'technical', '${UPMS.escapeHtml(a.studentName)}')">Tech</button>
          <button class="btn btn-sm btn-outline-warning me-1" title="Schedule Interview" onclick="openInterviewModal(${a.id}, '${UPMS.escapeHtml(a.studentName)}')"><i class="bi bi-calendar-plus"></i></button>
          <button class="btn btn-sm btn-outline-success" title="Final Result" onclick="openResultModal(${a.id}, '${UPMS.escapeHtml(a.studentName)}', ${a.packageLpa})"><i class="bi bi-trophy"></i></button>
        </td>
      </tr>`).join("")
    : `<tr><td colspan="6" class="text-center text-muted py-4">No applications found.</td></tr>`;
}

function openTestModal(appId, type, studentName) {
  const isTech = type === "technical";
  document.getElementById("actionModalTitle").textContent = `${isTech ? "Technical" : "Aptitude"} Result — ${studentName}`;
  document.getElementById("actionModalBody").innerHTML = `
    <form onsubmit="submitTestResult(event, ${appId}, '${type}')">
      <div class="row g-3">
        ${isTech ? `<div class="col-12"><label class="form-label small fw-semibold">Round Name</label><input id="tRound" class="form-control" value="Technical Coding Round" required></div>` : ""}
        <div class="col-md-4"><label class="form-label small fw-semibold">Score *</label><input type="number" step="0.5" id="tScore" class="form-control" required></div>
        <div class="col-md-4"><label class="form-label small fw-semibold">Max Score *</label><input type="number" step="0.5" id="tMax" class="form-control" value="100" required></div>
        <div class="col-md-4"><label class="form-label small fw-semibold">Status *</label><select id="tStatus" class="form-select"><option value="PASSED">PASSED</option><option value="FAILED">FAILED</option></select></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Test Date</label><input type="date" id="tDate" class="form-control" value="${new Date().toISOString().split('T')[0]}"></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Remarks</label><input type="text" id="tRemarks" class="form-control"></div>
      </div>
      <button type="submit" class="btn btn-brand mt-3">Save Result &amp; Notify Student</button>
    </form>`;
  new bootstrap.Modal(document.getElementById("actionModal")).show();
}

async function submitTestResult(e, appId, type) {
  e.preventDefault();
  const payload = {
    roundName: document.getElementById("tRound")?.value || "Aptitude Assessment",
    score: parseFloat(document.getElementById("tScore").value),
    maxScore: parseFloat(document.getElementById("tMax").value),
    status: document.getElementById("tStatus").value,
    testDate: document.getElementById("tDate").value || null,
    remarks: document.getElementById("tRemarks").value.trim()
  };
  try {
    await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/${type}`, { method: "POST", body: payload });
    bootstrap.Modal.getInstance(document.getElementById("actionModal")).hide();
    UPMS.showToast("Test result saved & student notified!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

function openInterviewModal(appId, studentName) {
  document.getElementById("actionModalTitle").textContent = `Schedule Interview — ${studentName}`;
  const dt = new Date(Date.now() + 86400000 * 3).toISOString().slice(0, 16);
  document.getElementById("actionModalBody").innerHTML = `
    <form onsubmit="submitInterview(event, ${appId})">
      <div class="row g-3">
        <div class="col-md-6"><label class="form-label small fw-semibold">Round Name *</label><input id="iRound" class="form-control" value="Technical Interview" required></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Type *</label><select id="iType" class="form-select"><option>TECHNICAL</option><option>HR</option><option>MANAGERIAL</option></select></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Date &amp; Time *</label><input type="datetime-local" id="iDate" class="form-control" value="${dt}" required></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Mode</label><select id="iMode" class="form-select"><option>ONLINE</option><option>OFFLINE</option></select></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Meeting Link / Venue</label><input id="iLoc" class="form-control" placeholder="https://meet.google.com/..."></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Interviewer Name</label><input id="iName" class="form-control"></div>
      </div>
      <button type="submit" class="btn btn-brand mt-3">Schedule &amp; Notify Student</button>
    </form>`;
  new bootstrap.Modal(document.getElementById("actionModal")).show();
}

async function submitInterview(e, appId) {
  e.preventDefault();
  const payload = {
    roundName: document.getElementById("iRound").value.trim(),
    interviewType: document.getElementById("iType").value,
    scheduledAt: document.getElementById("iDate").value + ":00",
    mode: document.getElementById("iMode").value,
    locationOrLink: document.getElementById("iLoc").value.trim(),
    interviewerName: document.getElementById("iName").value.trim(),
    status: "SCHEDULED"
  };
  try {
    await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/interviews`, { method: "POST", body: payload });
    bootstrap.Modal.getInstance(document.getElementById("actionModal")).hide();
    UPMS.showToast("Interview scheduled & student notified!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

function openResultModal(appId, studentName, defaultPkg) {
  document.getElementById("actionModalTitle").textContent = `Publish Final Result — ${studentName}`;
  document.getElementById("actionModalBody").innerHTML = `
    <form onsubmit="submitResult(event, ${appId})">
      <div class="row g-3">
        <div class="col-md-6"><label class="form-label small fw-semibold">Decision *</label><select id="rDec" class="form-select"><option value="SELECTED">SELECTED</option><option value="REJECTED">REJECTED</option><option value="SHORTLISTED">SHORTLISTED</option></select></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Offered Package (LPA)</label><input type="number" step="0.1" id="rPkg" class="form-control" value="${defaultPkg}"></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Joining Date</label><input type="date" id="rJoin" class="form-control"></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Offer Letter URL</label><input type="url" id="rOffer" class="form-control"></div>
        <div class="col-12"><label class="form-label small fw-semibold">Remarks</label><textarea id="rRemarks" class="form-control" rows="2"></textarea></div>
      </div>
      <button type="submit" class="btn btn-success mt-3">Publish Result &amp; Notify Student</button>
    </form>`;
  new bootstrap.Modal(document.getElementById("actionModal")).show();
}

async function submitResult(e, appId) {
  e.preventDefault();
  const decision = document.getElementById("rDec").value;
  try {
    if (decision === "SHORTLISTED") {
      await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/status`, {
        method: "PATCH", body: { status: "SHORTLISTED", remarks: document.getElementById("rRemarks").value.trim() }
      });
    } else {
      await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/result`, {
        method: "POST",
        body: {
          decision,
          offeredPackageLpa: parseFloat(document.getElementById("rPkg").value || "0"),
          joiningDate: document.getElementById("rJoin").value || null,
          offerLetterUrl: document.getElementById("rOffer").value.trim() || null,
          remarks: document.getElementById("rRemarks").value.trim()
        }
      });
    }
    bootstrap.Modal.getInstance(document.getElementById("actionModal")).hide();
    UPMS.showToast("Decision published & student notified!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

// ---- Interviews ----
async function loadInterviews() {
  const list = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/interviews`);
  document.getElementById("interviewsTableBody").innerHTML = list.length
    ? list.map(x => {
        const i = x.interview;
        return `<tr>
          <td class="fw-semibold">${UPMS.escapeHtml(x.studentName)}</td>
          <td>${UPMS.escapeHtml(x.companyName)}</td>
          <td>${UPMS.escapeHtml(i.roundName)}</td>
          <td>${UPMS.escapeHtml(i.interviewType)}</td>
          <td>${UPMS.formatDateTime(i.scheduledAt)}</td>
          <td>${UPMS.statusBadge(i.mode)}</td>
          <td class="small">${UPMS.escapeHtml(i.locationOrLink || "—")}</td>
          <td>${UPMS.statusBadge(i.status)}</td>
        </tr>`;
      }).join("")
    : `<tr><td colspan="8" class="text-center text-muted py-4">No interviews scheduled yet.</td></tr>`;
}

// ---- Notifications ----
async function sendBroadcast(e) {
  e.preventDefault();
  const payload = {
    targetRole: document.getElementById("bcTarget").value,
    branch: document.getElementById("bcBranch").value || null,
    type: document.getElementById("bcType").value,
    title: document.getElementById("bcTitle").value.trim(),
    message: document.getElementById("bcMessage").value.trim()
  };
  try {
    const res = await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}/broadcast`, { method: "POST", body: payload });
    UPMS.showToast(res.message || "Broadcast sent!");
    e.target.reset();
    loadRecentNotifs();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

async function loadRecentNotifs() {
  try {
    const list = await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}`);
    document.getElementById("recentNotifsList").innerHTML = list.length
      ? list.slice(0, 20).map(n => `<div class="notif-item py-2">
          <div class="d-flex justify-content-between"><strong class="small">${UPMS.escapeHtml(n.title)}</strong><span class="badge bg-light text-dark border" style="font-size:0.65rem">${UPMS.escapeHtml(n.type)}</span></div>
          <div class="small text-secondary">${UPMS.escapeHtml(n.message)}</div>
          <div class="small text-muted">User #${n.userId} &bull; ${UPMS.formatDateTime(n.createdAt)}</div>
        </div>`).join("")
      : `<div class="empty-state py-3">No notifications yet.</div>`;
  } catch {}
}

refreshAll();

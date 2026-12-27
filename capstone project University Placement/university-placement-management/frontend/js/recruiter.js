// Recruiter Dashboard Logic
const session = UPMS.requireAuth("RECRUITER");
let recruiterProfile = null;
let companyProfile = null;
let myDrives = [];
let myApps = [];
let funnelChart;

document.getElementById("sidebarUserName").textContent = session.fullName;
document.getElementById("sidebarUserEmail").textContent = session.email;

UPMS.initSidebarNavigation((section) => {
  if (section === "notifications") loadNotifs();
  if (section === "eligible") loadEligibleForDrive();
});

async function refreshAll() {
  await loadRecruiterAndCompany();
  await Promise.all([loadDrives(), loadApplications(), loadInterviews(), loadNotifs()]);
  renderFunnelChart();
}

async function loadRecruiterAndCompany() {
  try {
    recruiterProfile = await UPMS.apiRequest(`${API_CONFIG.COMPANY}/recruiters/user/${session.userId}`);
    session.companyId = recruiterProfile.companyId;
    session.companyName = recruiterProfile.companyName;
    UPMS.setSession(session);
    document.getElementById("sidebarCompanyName").textContent = recruiterProfile.companyName || "";

    companyProfile = await UPMS.apiRequest(`${API_CONFIG.COMPANY}/companies/${recruiterProfile.companyId}`);
    document.getElementById("rcName").value = companyProfile.name || "";
    document.getElementById("rcIndustry").value = companyProfile.industry || "";
    document.getElementById("rcEmail").value = companyProfile.contactEmail || "";
    document.getElementById("rcPhone").value = companyProfile.contactPhone || "";
    document.getElementById("rcHq").value = companyProfile.headquarters || "";
    document.getElementById("rcWebsite").value = companyProfile.website || "";
    document.getElementById("rcDesc").value = companyProfile.description || "";
  } catch (err) {
    UPMS.showToast("Recruiter company profile not linked yet. Contact placement officer.", "warning");
  }
}

async function saveCompanyProfile(e) {
  e.preventDefault();
  if (!companyProfile) return;
  const payload = {
    name: document.getElementById("rcName").value.trim(),
    industry: document.getElementById("rcIndustry").value.trim(),
    contactEmail: document.getElementById("rcEmail").value.trim(),
    contactPhone: document.getElementById("rcPhone").value.trim(),
    headquarters: document.getElementById("rcHq").value.trim(),
    website: document.getElementById("rcWebsite").value.trim(),
    description: document.getElementById("rcDesc").value.trim(),
    status: companyProfile.status || "ACTIVE"
  };
  try {
    await UPMS.apiRequest(`${API_CONFIG.COMPANY}/companies/${companyProfile.id}`, { method: "PUT", body: payload });
    UPMS.showToast("Company profile updated!");
    loadRecruiterAndCompany();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

async function loadDrives() {
  if (!companyProfile) return;
  myDrives = await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}?companyId=${companyProfile.id}`);
  document.getElementById("rkDrives").textContent = myDrives.length;

  document.getElementById("recDrivesBody").innerHTML = myDrives.length
    ? myDrives.map(item => {
        const d = item.drive, c = item.criteria || {};
        return `<tr>
          <td class="fw-semibold">${UPMS.escapeHtml(d.title)}</td>
          <td>${UPMS.escapeHtml(d.jobRole)}</td>
          <td class="text-success fw-bold">${d.packageLpa} LPA</td>
          <td>${c.minCgpa ?? 0}</td>
          <td class="small">${UPMS.escapeHtml(c.allowedBranches || "ALL")}</td>
          <td>${UPMS.formatDate(d.driveDate)}</td>
          <td>${UPMS.statusBadge(d.status)}</td>
          <td class="text-nowrap">
            ${d.status !== "PUBLISHED" ? `<button class="btn btn-sm btn-outline-success me-1" onclick="publishDrive(${d.id})">Publish</button>` : `<button class="btn btn-sm btn-outline-warning me-1" onclick="closeDrive(${d.id})">Close</button>`}
            <button class="btn btn-sm btn-outline-danger" onclick="deleteDrive(${d.id})"><i class="bi bi-trash"></i></button>
          </td>
        </tr>`;
      }).join("")
    : `<tr><td colspan="8" class="text-center text-muted py-4">No drives created yet.</td></tr>`;

  const sel = document.getElementById("eligDriveSelect");
  sel.innerHTML = `<option value="">Select a placement drive...</option>` +
    myDrives.map(item => `<option value="${item.drive.id}">${UPMS.escapeHtml(item.drive.title)} (${item.drive.packageLpa} LPA)</option>`).join("");
  if (myDrives.length && !sel.value) {
    sel.value = myDrives[0].drive.id;
    loadEligibleForDrive();
  }
}

function openRecDriveModal() {
  const today = new Date().toISOString().split("T")[0];
  document.getElementById("rdDate").value = today;
  document.getElementById("rdDeadline").value = today;
  new bootstrap.Modal(document.getElementById("recDriveModal")).show();
}

async function saveRecDrive(e) {
  e.preventDefault();
  if (!companyProfile) return UPMS.showToast("No authorized company linked.", "danger");
  const payload = {
    companyId: companyProfile.id,
    companyName: companyProfile.name,
    title: document.getElementById("rdTitle").value.trim(),
    jobRole: document.getElementById("rdRole").value.trim(),
    packageLpa: parseFloat(document.getElementById("rdPkg").value),
    openings: parseInt(document.getElementById("rdOpenings").value || "1", 10),
    location: document.getElementById("rdLoc").value.trim(),
    driveDate: document.getElementById("rdDate").value,
    applicationDeadline: document.getElementById("rdDeadline").value,
    requiredSkills: document.getElementById("rdSkills").value.trim(),
    status: document.getElementById("rdStatus").value,
    criteria: {
      minCgpa: parseFloat(document.getElementById("rdCgpa").value || "0"),
      maxActiveBacklogs: parseInt(document.getElementById("rdBacklogs").value || "0", 10),
      maxTotalBacklogs: 5,
      allowedGraduationYears: document.getElementById("rdYears").value.trim() || "2026,2027",
      allowedBranches: document.getElementById("rdBranches").value.trim() || "ALL"
    }
  };
  try {
    await UPMS.apiRequest(API_CONFIG.PLACEMENT, { method: "POST", body: payload });
    bootstrap.Modal.getInstance(document.getElementById("recDriveModal")).hide();
    UPMS.showToast("Placement drive created!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

async function publishDrive(id) {
  await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}/${id}/publish`, { method: "PATCH" });
  UPMS.showToast("Drive published!");
  refreshAll();
}

async function closeDrive(id) {
  await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}/${id}/close`, { method: "PATCH" });
  UPMS.showToast("Drive closed.");
  refreshAll();
}

async function deleteDrive(id) {
  if (!confirm("Delete this drive?")) return;
  await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}/${id}`, { method: "DELETE" });
  UPMS.showToast("Drive deleted.");
  refreshAll();
}

async function loadEligibleForDrive() {
  const driveId = document.getElementById("eligDriveSelect").value;
  if (!driveId) return;
  const list = await UPMS.apiRequest(`${API_CONFIG.ELIGIBILITY}/drive/${driveId}/students?eligibleOnly=true`);
  document.getElementById("eligSummary").textContent = `${list.length} eligible student(s)`;
  document.getElementById("eligStudentsBody").innerHTML = list.length
    ? list.map(e => `<tr>
        <td>${UPMS.escapeHtml(e.rollNumber)}</td>
        <td class="fw-semibold">${UPMS.escapeHtml(e.studentName)}</td>
        <td>${UPMS.escapeHtml(e.studentBranch)}</td>
        <td class="fw-bold text-primary">${e.studentCgpa}</td>
        <td><span class="status-pill pill-success">ELIGIBLE</span></td>
      </tr>`).join("")
    : `<tr><td colspan="5" class="text-center text-muted py-4">No eligible students found for this drive.</td></tr>`;
}

async function loadApplications() {
  myApps = await UPMS.apiRequest(API_CONFIG.APPLICATION);
  document.getElementById("rkApps").textContent = myApps.length;
  document.getElementById("rkShort").textContent = myApps.filter(a => ["SHORTLISTED", "INTERVIEW_SCHEDULED"].includes(a.status)).length;
  document.getElementById("rkSelected").textContent = myApps.filter(a => ["SELECTED", "OFFER_ACCEPTED"].includes(a.status)).length;

  document.getElementById("recAppsBody").innerHTML = myApps.length
    ? myApps.map(a => `<tr>
        <td class="fw-semibold">${UPMS.escapeHtml(a.studentName)}</td>
        <td>${UPMS.escapeHtml(a.studentBranch)} / <strong>${a.studentCgpa}</strong></td>
        <td><div>${UPMS.escapeHtml(a.driveTitle)}</div><div class="small text-muted">${UPMS.escapeHtml(a.jobRole)}</div></td>
        <td>${UPMS.statusBadge(a.status)}</td>
        <td>${a.resumeUrlSnapshot ? `<a href="${UPMS.escapeHtml(a.resumeUrlSnapshot)}" target="_blank" class="small">View</a>` : "—"}</td>
        <td class="text-nowrap">
          <button class="btn btn-sm btn-outline-primary me-1" onclick="openRecTestModal(${a.id}, 'aptitude', '${UPMS.escapeHtml(a.studentName)}')">Apt</button>
          <button class="btn btn-sm btn-outline-info me-1" onclick="openRecTestModal(${a.id}, 'technical', '${UPMS.escapeHtml(a.studentName)}')">Tech</button>
          <button class="btn btn-sm btn-outline-warning me-1" onclick="openRecInterviewModal(${a.id}, '${UPMS.escapeHtml(a.studentName)}')"><i class="bi bi-calendar-plus"></i></button>
          <button class="btn btn-sm btn-outline-success" onclick="openRecResultModal(${a.id}, '${UPMS.escapeHtml(a.studentName)}', ${a.packageLpa})"><i class="bi bi-trophy"></i></button>
        </td>
      </tr>`).join("")
    : `<tr><td colspan="6" class="text-center text-muted py-4">No applications received yet.</td></tr>`;
}

function renderFunnelChart() {
  const counts = {
    Applied: myApps.filter(a => a.status === "APPLIED").length,
    "Apt/Tech Passed": myApps.filter(a => ["APTITUDE_PASSED", "TECHNICAL_PASSED"].includes(a.status)).length,
    "Shortlisted/Interview": myApps.filter(a => ["SHORTLISTED", "INTERVIEW_SCHEDULED"].includes(a.status)).length,
    Selected: myApps.filter(a => ["SELECTED", "OFFER_ACCEPTED"].includes(a.status)).length,
    Rejected: myApps.filter(a => ["REJECTED", "APTITUDE_FAILED", "TECHNICAL_FAILED"].includes(a.status)).length
  };
  if (funnelChart) funnelChart.destroy();
  funnelChart = new Chart(document.getElementById("recFunnelChart"), {
    type: "bar",
    data: {
      labels: Object.keys(counts),
      datasets: [{ label: "Candidates", data: Object.values(counts), backgroundColor: ["#64748b", "#2563eb", "#f59e0b", "#059669", "#dc2626"], borderRadius: 8 }]
    },
    options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 } } } }
  });
}

function openRecTestModal(appId, type, name) {
  const isTech = type === "technical";
  document.getElementById("recActionTitle").textContent = `${isTech ? "Technical" : "Aptitude"} Score — ${name}`;
  document.getElementById("recActionBody").innerHTML = `
    <form onsubmit="submitRecTest(event, ${appId}, '${type}')">
      <div class="row g-3">
        ${isTech ? `<div class="col-12"><label class="form-label small fw-semibold">Round Name</label><input id="rtRound" class="form-control" value="Technical Round" required></div>` : ""}
        <div class="col-md-4"><label class="form-label small fw-semibold">Score</label><input type="number" id="rtScore" class="form-control" required></div>
        <div class="col-md-4"><label class="form-label small fw-semibold">Max Score</label><input type="number" id="rtMax" class="form-control" value="100" required></div>
        <div class="col-md-4"><label class="form-label small fw-semibold">Status</label><select id="rtStatus" class="form-select"><option>PASSED</option><option>FAILED</option></select></div>
        <div class="col-12"><label class="form-label small fw-semibold">Remarks</label><input id="rtRemarks" class="form-control"></div>
      </div>
      <button type="submit" class="btn btn-brand mt-3">Save Result &amp; Notify</button>
    </form>`;
  new bootstrap.Modal(document.getElementById("recActionModal")).show();
}

async function submitRecTest(e, appId, type) {
  e.preventDefault();
  try {
    await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/${type}`, {
      method: "POST",
      body: {
        roundName: document.getElementById("rtRound")?.value || "Aptitude Assessment",
        score: parseFloat(document.getElementById("rtScore").value),
        maxScore: parseFloat(document.getElementById("rtMax").value),
        status: document.getElementById("rtStatus").value,
        remarks: document.getElementById("rtRemarks").value.trim()
      }
    });
    bootstrap.Modal.getInstance(document.getElementById("recActionModal")).hide();
    UPMS.showToast("Result updated & candidate notified!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

function openRecInterviewModal(appId, name) {
  const dt = new Date(Date.now() + 86400000 * 2).toISOString().slice(0, 16);
  document.getElementById("recActionTitle").textContent = `Schedule Interview — ${name}`;
  document.getElementById("recActionBody").innerHTML = `
    <form onsubmit="submitRecInterview(event, ${appId})">
      <div class="row g-3">
        <div class="col-md-6"><label class="form-label small fw-semibold">Round Name</label><input id="riRound" class="form-control" value="Technical Interview" required></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Type</label><select id="riType" class="form-select"><option>TECHNICAL</option><option>HR</option><option>MANAGERIAL</option></select></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Date &amp; Time</label><input type="datetime-local" id="riDate" class="form-control" value="${dt}" required></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Mode</label><select id="riMode" class="form-select"><option>ONLINE</option><option>OFFLINE</option></select></div>
        <div class="col-12"><label class="form-label small fw-semibold">Meeting Link / Venue</label><input id="riLoc" class="form-control"></div>
      </div>
      <button type="submit" class="btn btn-brand mt-3">Schedule &amp; Notify Candidate</button>
    </form>`;
  new bootstrap.Modal(document.getElementById("recActionModal")).show();
}

async function submitRecInterview(e, appId) {
  e.preventDefault();
  try {
    await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/interviews`, {
      method: "POST",
      body: {
        roundName: document.getElementById("riRound").value.trim(),
        interviewType: document.getElementById("riType").value,
        scheduledAt: document.getElementById("riDate").value + ":00",
        mode: document.getElementById("riMode").value,
        locationOrLink: document.getElementById("riLoc").value.trim(),
        interviewerName: session.fullName,
        status: "SCHEDULED"
      }
    });
    bootstrap.Modal.getInstance(document.getElementById("recActionModal")).hide();
    UPMS.showToast("Interview scheduled!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

function openRecResultModal(appId, name, pkg) {
  document.getElementById("recActionTitle").textContent = `Decision — ${name}`;
  document.getElementById("recActionBody").innerHTML = `
    <form onsubmit="submitRecResult(event, ${appId})">
      <div class="row g-3">
        <div class="col-md-6"><label class="form-label small fw-semibold">Decision</label><select id="rrDec" class="form-select"><option>SELECTED</option><option>SHORTLISTED</option><option>REJECTED</option></select></div>
        <div class="col-md-6"><label class="form-label small fw-semibold">Offered Package (LPA)</label><input type="number" step="0.1" id="rrPkg" class="form-control" value="${pkg}"></div>
        <div class="col-12"><label class="form-label small fw-semibold">Remarks</label><textarea id="rrRemarks" class="form-control" rows="2"></textarea></div>
      </div>
      <button type="submit" class="btn btn-success mt-3">Publish Decision &amp; Notify</button>
    </form>`;
  new bootstrap.Modal(document.getElementById("recActionModal")).show();
}

async function submitRecResult(e, appId) {
  e.preventDefault();
  const decision = document.getElementById("rrDec").value;
  try {
    if (decision === "SHORTLISTED") {
      await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/status`, {
        method: "PATCH", body: { status: "SHORTLISTED", remarks: document.getElementById("rrRemarks").value.trim() }
      });
    } else {
      await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/result`, {
        method: "POST",
        body: { decision, offeredPackageLpa: parseFloat(document.getElementById("rrPkg").value || "0"), remarks: document.getElementById("rrRemarks").value.trim() }
      });
    }
    bootstrap.Modal.getInstance(document.getElementById("recActionModal")).hide();
    UPMS.showToast("Decision published!");
    refreshAll();
  } catch (err) { UPMS.showToast(err.message, "danger"); }
}

async function loadInterviews() {
  const list = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/interviews`);
  document.getElementById("recInterviewsBody").innerHTML = list.length
    ? list.map(x => {
        const i = x.interview;
        return `<tr>
          <td class="fw-semibold">${UPMS.escapeHtml(x.studentName)}</td>
          <td>${UPMS.escapeHtml(x.driveTitle)}</td>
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

async function loadNotifs() {
  const list = await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}/user/${session.userId}`);
  document.getElementById("recNotifsList").innerHTML = list.length
    ? list.map(n => `<div class="notif-item ${n.read ? '' : 'unread'}">
        <div class="d-flex justify-content-between"><strong class="small">${UPMS.escapeHtml(n.title)}</strong><small class="text-muted">${UPMS.formatDateTime(n.createdAt)}</small></div>
        <div class="small text-secondary">${UPMS.escapeHtml(n.message)}</div>
      </div>`).join("")
    : `<div class="empty-state py-3">No notifications yet.</div>`;
}

async function markAllNotifsRead() {
  await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}/user/${session.userId}/read-all`, { method: "PATCH" });
  UPMS.showToast("All notifications marked as read.");
  loadNotifs();
}

refreshAll();

// Student Dashboard Logic
const session = UPMS.requireAuth("STUDENT");
let studentProfile = null;
let allDrives = [];
let eligibilityMap = {};
let myApplications = [];

document.getElementById("sidebarUserName").textContent = session.fullName;
document.getElementById("sidebarUserEmail").textContent = session.email;

UPMS.initSidebarNavigation((section) => {
  if (section === "notifications") loadNotifications();
  if (section === "profile") loadAcademics();
});

function goSection(name) {
  const btn = document.querySelector(`.sidebar-link[data-section="${name}"]`);
  if (btn) btn.click();
}

async function refreshAll() {
  await loadProfile();
  await Promise.all([loadDrivesAndEligibility(), loadApplications(), loadTests(), loadInterviews(), loadFinalResults(), loadNotifications()]);
}

async function loadProfile() {
  try {
    studentProfile = await UPMS.apiRequest(`${API_CONFIG.STUDENT}/user/${session.userId}`);
    session.studentId = studentProfile.id;
    UPMS.setSession(session);
    document.getElementById("missingProfileBanner").classList.add("d-none");
    document.getElementById("kpiCgpa").textContent = Number(studentProfile.cgpa || 0).toFixed(2);
    document.getElementById("kpiBacklogs").textContent = studentProfile.activeBacklogs ?? 0;

    const badge = document.getElementById("placedBadge");
    if (studentProfile.placed) {
      badge.className = "badge bg-success-subtle text-success px-3 py-2";
      badge.innerHTML = `<i class="bi bi-trophy-fill me-1"></i>Placed at ${UPMS.escapeHtml(studentProfile.placedCompany || "Partner")} (${studentProfile.placedPackageLpa || ""} LPA)`;
    } else {
      badge.className = "badge bg-primary-subtle text-primary px-3 py-2";
      badge.textContent = "Eligible / Seeking Placements";
    }

    document.getElementById("profName").value = studentProfile.fullName || "";
    document.getElementById("profRoll").value = studentProfile.rollNumber || "";
    document.getElementById("profEmail").value = studentProfile.email || "";
    document.getElementById("profPhone").value = studentProfile.phone || "";
    document.getElementById("profDept").value = studentProfile.department || "Engineering";
    document.getElementById("profBranch").value = studentProfile.branch || "CSE";
    document.getElementById("profGradYear").value = studentProfile.graduationYear || 2027;
    document.getElementById("profCgpa").value = studentProfile.cgpa ?? 0;
    document.getElementById("profActiveBacklogs").value = studentProfile.activeBacklogs ?? 0;
    document.getElementById("profTotalBacklogs").value = studentProfile.totalBacklogs ?? 0;
    document.getElementById("profGender").value = studentProfile.gender || "";
    document.getElementById("prof10th").value = studentProfile.tenthPercentage ?? "";
    document.getElementById("prof12th").value = studentProfile.twelfthPercentage ?? "";
    document.getElementById("profSkills").value = studentProfile.skills || "";
    document.getElementById("profAddress").value = studentProfile.address || "";
    document.getElementById("resumeUrlInput").value = studentProfile.resumeUrl || "";
    document.getElementById("currentResumeInfo").innerHTML = studentProfile.resumeUrl
      ? `Current: <a href="${UPMS.escapeHtml(studentProfile.resumeUrl)}" target="_blank">${UPMS.escapeHtml(studentProfile.resumeFileName || studentProfile.resumeUrl)}</a>`
      : "No resume uploaded yet.";

    loadAcademics();
  } catch (err) {
    if (err.status === 404) {
      document.getElementById("missingProfileBanner").classList.remove("d-none");
      document.getElementById("profName").value = session.fullName;
      document.getElementById("profEmail").value = session.email;
      document.getElementById("profPhone").value = session.phone || "";
    }
  }
}

async function saveProfile(e) {
  e.preventDefault();
  const payload = {
    userId: session.userId,
    fullName: document.getElementById("profName").value.trim(),
    rollNumber: document.getElementById("profRoll").value.trim(),
    email: document.getElementById("profEmail").value.trim(),
    phone: document.getElementById("profPhone").value.trim(),
    department: document.getElementById("profDept").value.trim(),
    branch: document.getElementById("profBranch").value,
    graduationYear: parseInt(document.getElementById("profGradYear").value, 10),
    cgpa: parseFloat(document.getElementById("profCgpa").value),
    activeBacklogs: parseInt(document.getElementById("profActiveBacklogs").value || "0", 10),
    totalBacklogs: parseInt(document.getElementById("profTotalBacklogs").value || "0", 10),
    gender: document.getElementById("profGender").value || null,
    tenthPercentage: document.getElementById("prof10th").value ? parseFloat(document.getElementById("prof10th").value) : null,
    twelfthPercentage: document.getElementById("prof12th").value ? parseFloat(document.getElementById("prof12th").value) : null,
    skills: document.getElementById("profSkills").value.trim(),
    address: document.getElementById("profAddress").value.trim(),
    resumeUrl: document.getElementById("resumeUrlInput").value.trim() || null
  };
  try {
    if (studentProfile) {
      await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${studentProfile.id}`, { method: "PUT", body: payload });
    } else {
      await UPMS.apiRequest(`${API_CONFIG.STUDENT}`, { method: "POST", body: payload });
    }
    UPMS.showToast("Profile saved successfully!");
    await loadProfile();
    await loadDrivesAndEligibility();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function saveResumeUrl() {
  if (!studentProfile) return UPMS.showToast("Save your profile first.", "warning");
  const resumeUrl = document.getElementById("resumeUrlInput").value.trim();
  if (!resumeUrl) return UPMS.showToast("Please enter a valid URL.", "warning");
  try {
    await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${studentProfile.id}/resume-url`, {
      method: "PUT", body: { resumeUrl }
    });
    UPMS.showToast("Resume URL updated!");
    loadProfile();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function uploadResumeFile() {
  if (!studentProfile) return UPMS.showToast("Save your profile first.", "warning");
  const input = document.getElementById("resumeFileInput");
  if (!input.files.length) return UPMS.showToast("Select a PDF, DOC, or DOCX file.", "warning");
  const fd = new FormData();
  fd.append("file", input.files[0]);
  try {
    await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${studentProfile.id}/resume`, { method: "POST", body: fd });
    UPMS.showToast("Resume uploaded successfully!");
    input.value = "";
    loadProfile();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function loadAcademics() {
  if (!studentProfile) return;
  try {
    const list = await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${studentProfile.id}/academics`);
    const body = document.getElementById("academicsTableBody");
    if (!list.length) {
      body.innerHTML = `<tr><td colspan="5" class="text-center text-muted small py-3">No semester records added.</td></tr>`;
      return;
    }
    body.innerHTML = list.map(a => `
      <tr>
        <td>Sem ${a.semester}</td>
        <td>${UPMS.escapeHtml(a.academicYear)}</td>
        <td class="fw-bold text-primary">${Number(a.sgpa).toFixed(2)}</td>
        <td>${a.backlogsInSemester}</td>
        <td class="text-end"><button class="btn btn-sm btn-link text-danger p-0" onclick="deleteAcademic(${a.id})"><i class="bi bi-trash"></i></button></td>
      </tr>`).join("");
  } catch {}
}

async function addAcademicRecord(e) {
  e.preventDefault();
  if (!studentProfile) return UPMS.showToast("Save your profile first.", "warning");
  const payload = {
    semester: parseInt(document.getElementById("acadSem").value, 10),
    academicYear: document.getElementById("acadYear").value.trim(),
    sgpa: parseFloat(document.getElementById("acadSgpa").value),
    creditsEarned: parseInt(document.getElementById("acadCredits").value || "0", 10),
    backlogsInSemester: parseInt(document.getElementById("acadBacklogs").value || "0", 10)
  };
  try {
    await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${studentProfile.id}/academics`, { method: "POST", body: payload });
    UPMS.showToast("Semester record added!");
    e.target.reset();
    loadAcademics();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function deleteAcademic(id) {
  try {
    await UPMS.apiRequest(`${API_CONFIG.STUDENT}/${studentProfile.id}/academics/${id}`, { method: "DELETE" });
    UPMS.showToast("Academic record removed.");
    loadAcademics();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function loadDrivesAndEligibility() {
  try {
    allDrives = await UPMS.apiRequest(`${API_CONFIG.PLACEMENT}?status=PUBLISHED`);
    eligibilityMap = {};
    if (studentProfile) {
      const checks = await UPMS.apiRequest(`${API_CONFIG.ELIGIBILITY}/student/${studentProfile.id}/drives`);
      checks.forEach(c => { eligibilityMap[c.driveId] = c; });
      const eligibleCount = allDrives.filter(d => eligibilityMap[d.drive.id]?.eligible).length;
      document.getElementById("kpiEligible").textContent = eligibleCount;
    }
    renderDrives();
  } catch (err) {
    document.getElementById("drivesGrid").innerHTML = `<div class="col-12 empty-state"><i class="bi bi-wifi-off"></i>Unable to load drives: ${UPMS.escapeHtml(err.message)}</div>`;
  }
}

function renderDrives() {
  const search = (document.getElementById("driveSearch")?.value || "").toLowerCase();
  const filter = document.getElementById("driveFilter")?.value || "ALL";
  const appliedDriveIds = new Set(myApplications.map(a => a.driveId));

  const filtered = allDrives.filter(item => {
    const d = item.drive;
    const matchText = !search
      || d.title.toLowerCase().includes(search)
      || d.companyName.toLowerCase().includes(search)
      || d.jobRole.toLowerCase().includes(search)
      || d.location.toLowerCase().includes(search)
      || (d.requiredSkills || "").toLowerCase().includes(search);
    const elig = eligibilityMap[d.id];
    const matchElig = filter === "ALL" || (elig && elig.eligible);
    return matchText && matchElig;
  });

  document.getElementById("driveCountLabel").textContent = `${filtered.length} drive(s) displayed`;
  const grid = document.getElementById("drivesGrid");
  if (!filtered.length) {
    grid.innerHTML = `<div class="col-12 empty-state"><i class="bi bi-briefcase"></i>No matching placement drives found.</div>`;
    return;
  }

  grid.innerHTML = filtered.map(item => {
    const d = item.drive;
    const c = item.criteria || {};
    const elig = eligibilityMap[d.id];
    const applied = appliedDriveIds.has(d.id);
    const skills = (d.requiredSkills || "").split(",").filter(Boolean).slice(0, 5)
      .map(s => `<span class="skill-tag">${UPMS.escapeHtml(s.trim())}</span>`).join("");

    let eligPill = `<span class="status-pill pill-neutral">Check Eligibility</span>`;
    if (elig) {
      eligPill = elig.eligible
        ? `<span class="status-pill pill-success"><i class="bi bi-check-circle-fill"></i> Eligible</span>`
        : `<span class="status-pill pill-danger"><i class="bi bi-x-circle-fill"></i> Not Eligible</span>`;
    }

    return `
      <div class="col-md-6 col-xl-4">
        <div class="drive-card">
          <div class="d-flex justify-content-between align-items-start mb-2">
            <span class="badge bg-primary-subtle text-primary">${UPMS.escapeHtml(d.companyName)}</span>
            ${eligPill}
          </div>
          <h5 class="fw-bold mb-1">${UPMS.escapeHtml(d.title)}</h5>
          <div class="text-muted small mb-2">${UPMS.escapeHtml(d.jobRole)} &bull; ${UPMS.escapeHtml(d.location)}</div>
          <div class="d-flex justify-content-between bg-light rounded-3 px-3 py-2 mb-3 small">
            <div><span class="text-muted">Package</span><div class="fw-bold text-success">${d.packageLpa} LPA</div></div>
            <div><span class="text-muted">Min CGPA</span><div class="fw-bold">${c.minCgpa ?? 0}</div></div>
            <div><span class="text-muted">Drive Date</span><div class="fw-bold">${UPMS.formatDate(d.driveDate)}</div></div>
          </div>
          <div class="small text-secondary mb-2">Branches: <strong>${UPMS.escapeHtml(c.allowedBranches || "ALL")}</strong> &bull; Max Backlogs: <strong>${c.maxActiveBacklogs ?? 0}</strong></div>
          <div class="mb-3">${skills}</div>
          <div class="mt-auto d-flex gap-2 pt-2 border-top">
            <button class="btn btn-sm btn-outline-primary flex-fill" onclick="openEligibilityModal(${d.id})">
              <i class="bi bi-shield-check me-1"></i>Eligibility
            </button>
            ${applied
              ? `<button class="btn btn-sm btn-success flex-fill" disabled><i class="bi bi-check2 me-1"></i>Applied</button>`
              : `<button class="btn btn-sm btn-brand flex-fill" onclick="applyToDrive(${d.id})"><i class="bi bi-send me-1"></i>Apply Now</button>`}
          </div>
        </div>
      </div>`;
  }).join("");
}

async function openEligibilityModal(driveId) {
  if (!studentProfile) return UPMS.showToast("Create your student profile first.", "warning");
  try {
    const res = await UPMS.apiRequest(`${API_CONFIG.ELIGIBILITY}/check?studentId=${studentProfile.id}&driveId=${driveId}`);
    const body = document.getElementById("eligibilityModalBody");
    const footer = document.getElementById("eligibilityModalFooter");

    const rows = (res.checks || []).map(ch => `
      <tr>
        <td class="fw-medium">${UPMS.escapeHtml(ch.criterion)}</td>
        <td>${UPMS.escapeHtml(ch.required)}</td>
        <td>${UPMS.escapeHtml(ch.actual)}</td>
        <td>${ch.passed ? '<span class="status-pill pill-success">PASS</span>' : '<span class="status-pill pill-danger">FAIL</span>'}</td>
      </tr>`).join("");

    const reasonsHtml = !res.eligible && res.rejectionReasons?.length
      ? `<div class="alert alert-danger mt-3 mb-0"><strong>Reasons Not Eligible:</strong><ul class="mb-0 mt-1 small">${res.rejectionReasons.map(r => `<li>${UPMS.escapeHtml(r)}</li>`).join("")}</ul></div>`
      : `<div class="alert alert-success mt-3 mb-0"><i class="bi bi-check-circle-fill me-1"></i>Congratulations! You meet all eligibility criteria for this placement drive.</div>`;

    body.innerHTML = `
      <div class="mb-3"><strong>${UPMS.escapeHtml(res.companyName)}</strong> — ${UPMS.escapeHtml(res.driveTitle)} (${res.packageLpa} LPA)</div>
      <div class="table-responsive">
        <table class="table table-sm table-modern">
          <thead><tr><th>Criterion</th><th>Required</th><th>Your Profile</th><th>Result</th></tr></thead>
          <tbody>${rows}</tbody>
        </table>
      </div>
      ${reasonsHtml}`;

    const alreadyApplied = myApplications.some(a => a.driveId === driveId);
    footer.innerHTML = `<button class="btn btn-secondary" data-bs-dismiss="modal">Close</button>` +
      (res.eligible && !alreadyApplied
        ? `<button class="btn btn-brand" data-bs-dismiss="modal" onclick="applyToDrive(${driveId})"><i class="bi bi-send me-1"></i>Apply Now</button>`
        : "");

    new bootstrap.Modal(document.getElementById("eligibilityModal")).show();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function applyToDrive(driveId) {
  if (!studentProfile) return UPMS.showToast("Create your student profile first.", "warning");
  try {
    await UPMS.apiRequest(`${API_CONFIG.APPLICATION}`, {
      method: "POST",
      body: { studentId: studentProfile.id, driveId, coverNote: "Submitted via UniPlace Student Portal" }
    });
    UPMS.showToast("Application submitted successfully!");
    await Promise.all([loadApplications(), loadNotifications()]);
    renderDrives();
  } catch (err) {
    const reasons = err.data?.reasons?.length ? " — " + err.data.reasons.join(" ") : "";
    UPMS.showToast(err.message + reasons, "danger");
  }
}

async function loadApplications() {
  if (!studentProfile) return;
  try {
    myApplications = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/student/${studentProfile.id}`);
    document.getElementById("kpiApps").textContent = myApplications.length;
    document.getElementById("appsTotalBadge").textContent = `${myApplications.length} Total`;

    const ov = document.getElementById("overviewAppsTable");
    ov.innerHTML = myApplications.length
      ? myApplications.slice(0, 5).map(a => `
          <tr>
            <td class="fw-semibold">${UPMS.escapeHtml(a.companyName)}</td>
            <td>${UPMS.escapeHtml(a.jobRole)}</td>
            <td class="text-success fw-semibold">${a.packageLpa} LPA</td>
            <td>${UPMS.statusBadge(a.status)}</td>
          </tr>`).join("")
      : `<tr><td colspan="4" class="text-center text-muted py-4">No applications submitted yet.</td></tr>`;

    const body = document.getElementById("applicationsTableBody");
    body.innerHTML = myApplications.length
      ? myApplications.map(a => `
          <tr>
            <td class="fw-semibold">${UPMS.escapeHtml(a.companyName)}</td>
            <td>${UPMS.escapeHtml(a.driveTitle)}</td>
            <td>${UPMS.escapeHtml(a.jobRole)}</td>
            <td class="text-success fw-semibold">${a.packageLpa} LPA</td>
            <td>${UPMS.formatDate(a.appliedAt)}</td>
            <td>${UPMS.statusBadge(a.status)}</td>
            <td><button class="btn btn-sm btn-outline-primary" onclick="viewHistory(${a.id})"><i class="bi bi-clock-history"></i></button></td>
          </tr>`).join("")
      : `<tr><td colspan="7" class="text-center text-muted py-4">No applications yet. Browse Placement Drives to apply!</td></tr>`;
    renderDrives();
  } catch {}
}

async function viewHistory(appId) {
  try {
    const history = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/${appId}/history`);
    const body = document.getElementById("historyModalBody");
    body.innerHTML = history.length
      ? `<div class="timeline-list">${history.map(h => `
          <div class="timeline-item">
            <div class="fw-semibold">${UPMS.statusBadge(h.newStatus)}</div>
            <div class="small text-dark mt-1">${UPMS.escapeHtml(h.remarks || "")}</div>
            <div class="small text-muted">${UPMS.formatDateTime(h.changedAt)} &bull; ${UPMS.escapeHtml(h.changedByRole || "")}</div>
          </div>`).join("")}</div>`
      : `<div class="text-muted text-center py-3">No history recorded yet.</div>`;
    new bootstrap.Modal(document.getElementById("historyModal")).show();
  } catch (err) {
    UPMS.showToast(err.message, "danger");
  }
}

async function loadTests() {
  if (!studentProfile) return;
  try {
    const apt = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/aptitude/student/${studentProfile.id}`);
    document.getElementById("aptitudeList").innerHTML = apt.length
      ? apt.map(x => {
          const r = x.result;
          return `<div class="border rounded-3 p-3 mb-2">
            <div class="d-flex justify-content-between align-items-center mb-1">
              <span class="fw-semibold">${UPMS.escapeHtml(x.companyName)}</span>
              ${UPMS.statusBadge(r.status)}
            </div>
            <div class="small text-muted mb-2">${UPMS.escapeHtml(x.driveTitle)} &bull; ${UPMS.formatDate(r.testDate)}</div>
            <div class="d-flex justify-content-between small fw-semibold mb-1"><span>Score: ${r.score} / ${r.maxScore}</span><span>${r.percentage}%</span></div>
            <div class="progress" style="height:8px"><div class="progress-bar ${r.status === 'PASSED' ? 'bg-success' : 'bg-danger'}" style="width:${r.percentage}%"></div></div>
            ${r.remarks ? `<div class="small text-muted mt-2">${UPMS.escapeHtml(r.remarks)}</div>` : ""}
          </div>`;
        }).join("")
      : `<div class="empty-state py-3"><i class="bi bi-clipboard"></i>No aptitude results yet.</div>`;

    const tech = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/technical/student/${studentProfile.id}`);
    document.getElementById("technicalList").innerHTML = tech.length
      ? tech.map(x => {
          const r = x.result;
          return `<div class="border rounded-3 p-3 mb-2">
            <div class="d-flex justify-content-between align-items-center mb-1">
              <span class="fw-semibold">${UPMS.escapeHtml(x.companyName)} — ${UPMS.escapeHtml(r.roundName)}</span>
              ${UPMS.statusBadge(r.status)}
            </div>
            <div class="small text-muted mb-2">${UPMS.escapeHtml(x.driveTitle)} &bull; ${UPMS.formatDate(r.testDate)}</div>
            <div class="d-flex justify-content-between small fw-semibold mb-1"><span>Score: ${r.score} / ${r.maxScore}</span><span>${r.percentage}%</span></div>
            <div class="progress" style="height:8px"><div class="progress-bar ${r.status === 'PASSED' ? 'bg-success' : 'bg-danger'}" style="width:${r.percentage}%"></div></div>
            ${r.remarks ? `<div class="small text-muted mt-2">${UPMS.escapeHtml(r.remarks)}</div>` : ""}
          </div>`;
        }).join("")
      : `<div class="empty-state py-3"><i class="bi bi-code-square"></i>No technical results yet.</div>`;
  } catch {}
}

async function loadInterviews() {
  if (!studentProfile) return;
  try {
    const list = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/interviews/student/${studentProfile.id}`);
    document.getElementById("kpiInterviews").textContent = list.length;

    document.getElementById("overviewInterviewsList").innerHTML = list.length
      ? list.slice(0, 4).map(x => {
          const i = x.interview;
          return `<div class="border rounded-3 p-3 mb-2">
            <div class="d-flex justify-content-between"><strong class="small">${UPMS.escapeHtml(x.companyName)}</strong>${UPMS.statusBadge(i.status)}</div>
            <div class="small text-muted">${UPMS.escapeHtml(i.roundName)} &bull; ${UPMS.formatDateTime(i.scheduledAt)}</div>
            <div class="small text-primary">${UPMS.escapeHtml(i.mode)} ${i.locationOrLink ? "— " + UPMS.escapeHtml(i.locationOrLink) : ""}</div>
          </div>`;
        }).join("")
      : `<div class="text-muted small py-3">No interviews scheduled yet.</div>`;

    document.getElementById("interviewsTableBody").innerHTML = list.length
      ? list.map(x => {
          const i = x.interview;
          const loc = (i.locationOrLink || "").startsWith("http")
            ? `<a href="${UPMS.escapeHtml(i.locationOrLink)}" target="_blank">Join Meeting</a>`
            : UPMS.escapeHtml(i.locationOrLink || "—");
          return `<tr>
            <td class="fw-semibold">${UPMS.escapeHtml(x.companyName)}</td>
            <td>${UPMS.escapeHtml(i.roundName)}</td>
            <td>${UPMS.escapeHtml(i.interviewType)}</td>
            <td>${UPMS.formatDateTime(i.scheduledAt)}</td>
            <td>${UPMS.statusBadge(i.mode)}</td>
            <td>${loc}</td>
            <td>${UPMS.escapeHtml(i.interviewerName || "—")}</td>
            <td>${UPMS.statusBadge(i.status)}</td>
          </tr>`;
        }).join("")
      : `<tr><td colspan="8" class="text-center text-muted py-4">No interviews scheduled.</td></tr>`;
  } catch {}
}

async function loadFinalResults() {
  if (!studentProfile) return;
  try {
    const list = await UPMS.apiRequest(`${API_CONFIG.APPLICATION}/results/student/${studentProfile.id}`);
    const grid = document.getElementById("finalResultsGrid");
    grid.innerHTML = list.length
      ? list.map(x => {
          const r = x.result;
          const isSel = r.decision === "SELECTED" || r.decision === "OFFER_ACCEPTED";
          return `<div class="col-md-6">
            <div class="app-card p-4 border-start border-4 ${isSel ? 'border-success' : 'border-danger'}">
              <div class="d-flex justify-content-between align-items-start mb-2">
                <div>
                  <h5 class="fw-bold mb-0">${UPMS.escapeHtml(x.companyName)}</h5>
                  <div class="small text-muted">${UPMS.escapeHtml(x.jobRole)}</div>
                </div>
                ${UPMS.statusBadge(r.decision)}
              </div>
              ${isSel ? `<div class="fs-4 fw-bold text-success my-2">${r.offeredPackageLpa} LPA</div>` : ""}
              <div class="small text-muted">Joining Date: <strong>${UPMS.formatDate(r.joiningDate)}</strong></div>
              ${r.remarks ? `<div class="small mt-2">${UPMS.escapeHtml(r.remarks)}</div>` : ""}
              ${r.offerLetterUrl ? `<a href="${UPMS.escapeHtml(r.offerLetterUrl)}" target="_blank" class="btn btn-sm btn-outline-success mt-3"><i class="bi bi-file-earmark-arrow-down me-1"></i>View Offer Letter</a>` : ""}
            </div>
          </div>`;
        }).join("")
      : `<div class="col-12 empty-state"><i class="bi bi-trophy"></i>No final placement results published yet.</div>`;
  } catch {}
}

async function loadNotifications() {
  try {
    const list = await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}/user/${session.userId}`);
    const unread = list.filter(n => !n.read).length;
    document.getElementById("kpiNotifs").textContent = unread;
    const badge = document.getElementById("navUnreadBadge");
    badge.textContent = unread;
    badge.classList.toggle("d-none", unread === 0);

    document.getElementById("notificationsList").innerHTML = list.length
      ? list.map(n => `
          <div class="notif-item ${n.read ? '' : 'unread'} d-flex justify-content-between align-items-start gap-3">
            <div>
              <div class="d-flex align-items-center gap-2 mb-1">
                <strong class="small">${UPMS.escapeHtml(n.title)}</strong>
                <span class="badge bg-light text-dark border" style="font-size:0.68rem">${UPMS.escapeHtml(n.type)}</span>
              </div>
              <div class="small text-secondary">${UPMS.escapeHtml(n.message)}</div>
              <div class="small text-muted mt-1">${UPMS.formatDateTime(n.createdAt)}</div>
            </div>
            ${n.read ? '<span class="small text-muted">Read</span>' : `<button class="btn btn-sm btn-outline-primary flex-shrink-0" onclick="markNotifRead(${n.id})">Mark Read</button>`}
          </div>`).join("")
      : `<div class="empty-state py-4"><i class="bi bi-bell-slash"></i>No notifications yet.</div>`;
  } catch {}
}

async function markNotifRead(id) {
  await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}/${id}/read`, { method: "PATCH" });
  loadNotifications();
}

async function markAllNotifsRead() {
  await UPMS.apiRequest(`${API_CONFIG.NOTIFICATION}/user/${session.userId}/read-all`, { method: "PATCH" });
  UPMS.showToast("All notifications marked as read.");
  loadNotifications();
}

refreshAll();

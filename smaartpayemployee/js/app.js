// PayMaster Application Frontend JavaScript
// Dual-Mode: Full Java REST API (localhost:8080) + Standalone Static Mode (Vercel)

let currentEmployees = [];
let currentPayrolls = [];
const monthNames = ["", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"];

// ─── Detect whether Java backend is available ─────────────────────────────────
let API_MODE = 'static'; // 'java' or 'static'

async function detectMode() {
    try {
        const ctrl = new AbortController();
        const tid = setTimeout(() => ctrl.abort(), 1500);
        const res = await fetch('/api/me', { credentials: 'same-origin', signal: ctrl.signal });
        clearTimeout(tid);
        if (res.status === 404 || res.status === 405) {
            API_MODE = 'static';
        } else {
            API_MODE = 'java';
        }
    } catch (e) {
        API_MODE = 'static';
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    await detectMode();
    const authenticated = await initAuth();
    if (!authenticated) return;
    const appShell = document.getElementById('appShell');
    if (appShell) appShell.style.visibility = 'visible';
    ensureLocalSeed();
    initNavigation();
    initDate();
    loadDashboard();
});

function ensureLocalSeed() {
    if (!localStorage.getItem('payroll_employees')) {
        const seedEmps = [
            { id: 1, employeeId: "EMP-1001", fullName: "Rajesh Sharma", email: "rajesh.sharma@payroll.com", phone: "+91 98765 43210", department: "Engineering", designation: "Senior Software Architect", joiningDate: "2022-03-15", bankAccount: "109823478912", ifscCode: "HDFC0001234", pan: "ABCDE1234F", basicSalary: 75000, hra: 30000, specialAllowances: 15000, active: true },
            { id: 2, employeeId: "EMP-1002", fullName: "Priya Verma", email: "priya.verma@payroll.com", phone: "+91 98111 22334", department: "Human Resources", designation: "HR Operations Lead", joiningDate: "2023-01-10", bankAccount: "982347102938", ifscCode: "ICIC0005678", pan: "PQRSX5678Y", basicSalary: 50000, hra: 20000, specialAllowances: 10000, active: true },
            { id: 3, employeeId: "EMP-1003", fullName: "Anand Kulkarni", email: "anand.k@payroll.com", phone: "+91 99223 88441", department: "Finance & Accounts", designation: "Payroll & Tax Specialist", joiningDate: "2021-07-01", bankAccount: "451239871023", ifscCode: "SBIN0004321", pan: "LMNOP9012Z", basicSalary: 60000, hra: 24000, specialAllowances: 12000, active: true }
        ];
        localStorage.setItem('payroll_employees', JSON.stringify(seedEmps));
    }
    if (!localStorage.getItem('payroll_records')) {
        const seedPayrolls = [
            { id: 1, employeeId: 1, employeeName: "Rajesh Sharma", employeeCustomId: "EMP-1001", month: 11, year: 2026, grossSalary: 120937.50, lopDeduction: 4031.25, pf: 9000.00, pt: 200.00, tds: 20681.25, totalDeductions: 33912.50, netSalary: 87025.00, netSalaryWords: "Eighty Seven Thousand Twenty Five Rupees Only" },
            { id: 2, employeeId: 2, employeeName: "Priya Verma", employeeCustomId: "EMP-1002", month: 11, year: 2026, grossSalary: 80000.00, lopDeduction: 0.00, pf: 6000.00, pt: 200.00, tds: 8700.00, totalDeductions: 14900.00, netSalary: 65100.00, netSalaryWords: "Sixty Five Thousand One Hundred Rupees Only" }
        ];
        localStorage.setItem('payroll_records', JSON.stringify(seedPayrolls));
    }
    if (!localStorage.getItem('payroll_attendance')) {
        const seedAttendance = [
            { id: 1, employeeId: 1, employeeName: "Rajesh Sharma", month: 11, year: 2026, totalWorkingDays: 30, daysPresent: 29, unpaidLeaves: 1, overtimeHours: 4.0 },
            { id: 2, employeeId: 2, employeeName: "Priya Verma", month: 11, year: 2026, totalWorkingDays: 30, daysPresent: 30, unpaidLeaves: 0, overtimeHours: 0.0 },
            { id: 3, employeeId: 3, employeeName: "Anand Kulkarni", month: 11, year: 2026, totalWorkingDays: 30, daysPresent: 28, unpaidLeaves: 2, overtimeHours: 2.5 }
        ];
        localStorage.setItem('payroll_attendance', JSON.stringify(seedAttendance));
    }
}

// ─── Shared fetch wrapper (Java mode: adds credentials; static mode: returns null) ─
async function apiFetch(url, options = {}) {
    if (API_MODE === 'static') return null; // caller handles localStorage fallback
    const res = await fetch(url, { ...options, credentials: 'same-origin' });
    if (res.status === 401) {
        localStorage.removeItem('payroll_user');
        window.location.href = '/login.html?expired=true';
        throw new Error('Authentication required');
    }
    return res;
}

// ─── Auth ─────────────────────────────────────────────────────────────────────
async function initAuth() {
    const logoutBtn = document.getElementById('logoutBtn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', async () => {
            logoutBtn.disabled = true;
            if (API_MODE === 'java') {
                try { await fetch('/api/logout', { method: 'POST', credentials: 'same-origin' }); } catch (e) {}
            }
            localStorage.removeItem('payroll_user');
            window.location.href = '/login.html?loggedOut=true';
        });
    }

    if (API_MODE === 'static') {
        // Static/Vercel mode: rely on localStorage session
        const localUser = JSON.parse(localStorage.getItem('payroll_user') || 'null');
        if (!localUser || !localUser.email) {
            window.location.href = '/login.html';
            return false;
        }
        const nav = document.getElementById('userEmailNav');
        if (nav) nav.textContent = localUser.email;
        return true;
    }

    // Java backend mode
    try {
        const res = await fetch('/api/me', { credentials: 'same-origin' });
        if (!res.ok) {
            localStorage.removeItem('payroll_user');
            window.location.href = '/login.html';
            return false;
        }
        const user = await res.json();
        if (!user || !user.authenticated) {
            localStorage.removeItem('payroll_user');
            window.location.href = '/login.html';
            return false;
        }
        localStorage.setItem('payroll_user', JSON.stringify(user));
        const nav = document.getElementById('userEmailNav');
        if (nav) nav.textContent = user.email || 'admin@payroll.com';
        return true;
    } catch (err) {
        localStorage.removeItem('payroll_user');
        window.location.href = '/login.html';
        return false;
    }
}

function initDate() {
    const now = new Date();
    document.getElementById('currentDateStr').textContent = now.toLocaleDateString('en-US', {
        weekday: 'short', month: 'short', day: 'numeric', year: 'numeric'
    });
}

// Navigation between tabs
function initNavigation() {
    document.querySelectorAll('#sidebarMenu a[data-tab]').forEach(link => {
        link.addEventListener('click', (e) => {
            e.preventDefault();
            document.querySelectorAll('#sidebarMenu a').forEach(l => l.classList.remove('active'));
            link.classList.add('active');
            const tab = link.dataset.tab;
            switchTab(tab);
        });
    });
}

function switchTab(tab) {
    const pageTitle = document.getElementById('pageTitle');
    const pageSubtitle = document.getElementById('pageSubtitle');

    switch (tab) {
        case 'dashboard':
            pageTitle.textContent = 'Payroll Dashboard';
            pageSubtitle.textContent = 'Real-time overview of workforce and salary distributions';
            loadDashboard();
            break;
        case 'employees':
            pageTitle.textContent = 'Employee Directory';
            pageSubtitle.textContent = 'Manage active personnel, profiles, and salary structures';
            loadEmployees();
            break;
        case 'attendance':
            pageTitle.textContent = 'Attendance & Leave Tracker';
            pageSubtitle.textContent = 'Log monthly working days, leaves, and overtime hours';
            loadAttendance();
            break;
        case 'payroll':
            pageTitle.textContent = 'Run Monthly Payroll';
            pageSubtitle.textContent = 'Calculate and disburse automated compliant employee salaries';
            loadPayroll();
            break;
        case 'payslips':
            pageTitle.textContent = 'Payslip Records & History';
            pageSubtitle.textContent = 'Browse, view, and print generated historical employee payslips';
            loadPayslipHistory();
            break;
    }
}

// Toast helper
function showToast(message, isError = false) {
    const toastEl = document.getElementById('appToast');
    const toastMsg = document.getElementById('toastMessage');
    toastMsg.textContent = message;
    toastEl.className = isError 
        ? 'toast align-items-center border-0 text-white bg-danger' 
        : 'toast align-items-center border-0 text-white bg-success';
    const toast = new bootstrap.Toast(toastEl, { delay: 3500 });
    toast.show();
}

function formatCurrency(val) {
    return '₹' + Number(val || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

/* ========================================================
   DASHBOARD TAB
   ======================================================== */
async function loadDashboard() {
    const container = document.getElementById('mainContainer');
    container.innerHTML = `
        <div class="row g-4 mb-4">
            <div class="col-xl-3 col-md-6">
                <div class="card kpi-card">
                    <div class="card-body d-flex align-items-center justify-content-between">
                        <div>
                            <span class="text-muted small fw-semibold text-uppercase">Active Employees</span>
                            <h2 class="fw-bold mb-0 mt-1 text-dark" id="kpiActiveEmp">--</h2>
                            <small class="text-success"><i class="fa-solid fa-check-circle"></i> Fully Onboarded</small>
                        </div>
                        <div class="kpi-icon-wrapper bg-soft-primary"><i class="fa-solid fa-users"></i></div>
                    </div>
                </div>
            </div>
            <div class="col-xl-3 col-md-6">
                <div class="card kpi-card">
                    <div class="card-body d-flex align-items-center justify-content-between">
                        <div>
                            <span class="text-muted small fw-semibold text-uppercase">Monthly Gross</span>
                            <h2 class="fw-bold mb-0 mt-1 text-dark" id="kpiGross">--</h2>
                            <small class="text-muted">Total Gross Earnings</small>
                        </div>
                        <div class="kpi-icon-wrapper bg-soft-info"><i class="fa-solid fa-money-bill-wave"></i></div>
                    </div>
                </div>
            </div>
            <div class="col-xl-3 col-md-6">
                <div class="card kpi-card">
                    <div class="card-body d-flex align-items-center justify-content-between">
                        <div>
                            <span class="text-muted small fw-semibold text-uppercase">Total Deductions</span>
                            <h2 class="fw-bold mb-0 mt-1 text-danger" id="kpiDeductions">--</h2>
                            <small class="text-danger"><i class="fa-solid fa-arrow-down"></i> LOP + PF + PT + TDS</small>
                        </div>
                        <div class="kpi-icon-wrapper bg-soft-warning"><i class="fa-solid fa-hand-holding-dollar"></i></div>
                    </div>
                </div>
            </div>
            <div class="col-xl-3 col-md-6">
                <div class="card kpi-card">
                    <div class="card-body d-flex align-items-center justify-content-between">
                        <div>
                            <span class="text-muted small fw-semibold text-uppercase">Net Disbursed</span>
                            <h2 class="fw-bold mb-0 mt-1 text-success" id="kpiNet">--</h2>
                            <small class="text-success"><i class="fa-solid fa-circle-check"></i> Net In-Hand</small>
                        </div>
                        <div class="kpi-icon-wrapper bg-soft-success"><i class="fa-solid fa-receipt"></i></div>
                    </div>
                </div>
            </div>
        </div>

        <div class="row g-4">
            <div class="col-lg-8">
                <div class="card custom-table p-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h6 class="fw-bold mb-0">Recent Payroll Disbursements</h6>
                        <button class="btn btn-sm btn-outline-primary" onclick="switchTab('payroll')">
                            <i class="fa-solid fa-plus me-1"></i> Run New Payroll
                        </button>
                    </div>
                    <div class="table-responsive">
                        <table class="table align-middle mb-0">
                            <thead>
                                <tr>
                                    <th>Employee</th>
                                    <th>Period</th>
                                    <th>Gross</th>
                                    <th>Deductions</th>
                                    <th>Net Salary</th>
                                    <th>Action</th>
                                </tr>
                            </thead>
                            <tbody id="dashboardPayrollTable">
                                <tr><td colspan="6" class="text-center text-muted py-3">Loading payroll records...</td></tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <div class="col-lg-4">
                <div class="card custom-table p-4">
                    <h6 class="fw-bold mb-3">Quick Actions</h6>
                    <div class="d-grid gap-2">
                        <button class="btn btn-light text-start p-3 border d-flex align-items-center gap-3" onclick="openAddEmployeeModal()">
                            <span class="p-2 bg-soft-primary rounded-3"><i class="fa-solid fa-user-plus text-primary"></i></span>
                            <div>
                                <span class="fw-bold d-block">Add New Employee</span>
                                <small class="text-muted">Register a staff member and salary</small>
                            </div>
                        </button>
                        <button class="btn btn-light text-start p-3 border d-flex align-items-center gap-3" onclick="switchTab('attendance')">
                            <span class="p-2 bg-soft-warning rounded-3"><i class="fa-solid fa-calendar-check text-warning"></i></span>
                            <div>
                                <span class="fw-bold d-block">Log Attendance</span>
                                <small class="text-muted">Record working days and LOP</small>
                            </div>
                        </button>
                        <button class="btn btn-light text-start p-3 border d-flex align-items-center gap-3" onclick="switchTab('payroll')">
                            <span class="p-2 bg-soft-success rounded-3"><i class="fa-solid fa-calculator text-success"></i></span>
                            <div>
                                <span class="fw-bold d-block">Process Payroll</span>
                                <small class="text-muted">Generate instant itemized payslip</small>
                            </div>
                        </button>
                    </div>
                </div>
            </div>
        </div>
    `;

    try {
        const statsRes = await apiFetch('/api/dashboard/stats');
        if (statsRes && statsRes.ok) {
            const stats = await statsRes.json();
            document.getElementById('kpiActiveEmp').textContent = stats.activeEmployees;
            document.getElementById('kpiGross').textContent = formatCurrency(stats.totalGrossPayroll);
            document.getElementById('kpiDeductions').textContent = formatCurrency(stats.totalDeductions);
            document.getElementById('kpiNet').textContent = formatCurrency(stats.totalNetSalary);
        } else {
            throw new Error();
        }
    } catch(err) {
        const emps = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
        const pays = JSON.parse(localStorage.getItem('payroll_records') || '[]');
        const active = emps.filter(e => e.active !== false).length;
        const gross = pays.reduce((s, p) => s + Number(p.grossSalary || 0), 0);
        const ded = pays.reduce((s, p) => s + Number(p.totalDeductions || 0), 0);
        const net = pays.reduce((s, p) => s + Number(p.netSalary || 0), 0);
        document.getElementById('kpiActiveEmp').textContent = active;
        document.getElementById('kpiGross').textContent = formatCurrency(gross);
        document.getElementById('kpiDeductions').textContent = formatCurrency(ded);
        document.getElementById('kpiNet').textContent = formatCurrency(net);
    }

    try {
        const payRes = await apiFetch('/api/payroll/all');
        if (payRes && payRes.ok) {
            currentPayrolls = await payRes.json();
            localStorage.setItem('payroll_records', JSON.stringify(currentPayrolls));
        } else {
            throw new Error();
        }
    } catch(e) {
        currentPayrolls = JSON.parse(localStorage.getItem('payroll_records') || '[]');
    }

    const tbody = document.getElementById('dashboardPayrollTable');
    if (!tbody) return;
    if (currentPayrolls.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-3">No payroll runs yet. Click "Process Payroll" to disburse.</td></tr>`;
    } else {
        tbody.innerHTML = currentPayrolls.slice(0, 5).map(p => `
            <tr>
                <td>
                    <span class="fw-bold d-block">${p.employeeName || 'EMP #' + p.employeeId}</span>
                    <small class="text-muted">${p.employeeCustomId || ''}</small>
                </td>
                <td><span class="badge bg-light text-dark border">${monthNames[p.month]} ${p.year}</span></td>
                <td>${formatCurrency(p.grossSalary)}</td>
                <td class="text-danger">-${formatCurrency(p.totalDeductions)}</td>
                <td class="fw-bold text-success">${formatCurrency(p.netSalary)}</td>
                <td>
                    <a href="/payslip.html?emp=${p.employeeId}&month=${p.month}&year=${p.year}" target="_blank" class="btn btn-sm btn-outline-primary">
                        <i class="fa-solid fa-receipt me-1"></i> Payslip
                    </a>
                </td>
            </tr>
        `).join('');
    }
}

/* ========================================================
   EMPLOYEES TAB
   ======================================================== */
async function loadEmployees() {
    const container = document.getElementById('mainContainer');
    container.innerHTML = `
        <div class="card custom-table p-4">
            <div class="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
                <div class="input-group" style="max-width: 320px;">
                    <span class="input-group-text bg-light"><i class="fa-solid fa-magnifying-glass text-muted"></i></span>
                    <input type="text" id="employeeSearchInput" class="form-control" placeholder="Search by name, ID, department...">
                </div>
                <button class="btn btn-primary" onclick="openAddEmployeeModal()">
                    <i class="fa-solid fa-user-plus me-1"></i> Add Employee
                </button>
            </div>

            <div class="table-responsive">
                <table class="table align-middle">
                    <thead>
                        <tr>
                            <th>Employee ID</th>
                            <th>Full Name & Email</th>
                            <th>Department</th>
                            <th>Designation</th>
                            <th>Basic Salary</th>
                            <th>Status</th>
                            <th class="text-end">Actions</th>
                        </tr>
                    </thead>
                    <tbody id="employeesTableBody">
                        <tr><td colspan="7" class="text-center py-4 text-muted">Loading employees...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    `;

    document.getElementById('employeeSearchInput').addEventListener('input', (e) => {
        const query = e.target.value.toLowerCase();
        renderEmployeeRows(currentEmployees.filter(emp => 
            emp.fullName.toLowerCase().includes(query) ||
            emp.employeeId.toLowerCase().includes(query) ||
            (emp.department && emp.department.toLowerCase().includes(query))
        ));
    });

    fetchEmployeesList();
}

async function fetchEmployeesList() {
    try {
        const res = await apiFetch('/api/employees');
        if (res && res.ok) {
            currentEmployees = await res.json();
            localStorage.setItem('payroll_employees', JSON.stringify(currentEmployees));
        } else {
            throw new Error();
        }
    } catch(err) {
        currentEmployees = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
    }
    renderEmployeeRows(currentEmployees);
}

function renderEmployeeRows(list) {
    const tbody = document.getElementById('employeesTableBody');
    if (!tbody) return;
    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">No employees found.</td></tr>`;
        return;
    }
    tbody.innerHTML = list.map(emp => `
        <tr>
            <td class="fw-bold">${emp.employeeId}</td>
            <td>
                <span class="fw-semibold d-block">${emp.fullName}</span>
                <small class="text-muted">${emp.email}</small>
            </td>
            <td><span class="badge bg-light text-dark border">${emp.department || 'General'}</span></td>
            <td>${emp.designation || 'Staff'}</td>
            <td class="fw-bold text-dark">${formatCurrency(emp.basicSalary)}</td>
            <td>
                <span class="${emp.active !== false ? 'badge-active' : 'badge-inactive'}">
                    ${emp.active !== false ? 'Active' : 'Inactive'}
                </span>
            </td>
            <td class="text-end">
                <button class="btn btn-sm btn-light border me-1" onclick="openEditEmployeeModal(${emp.id})">
                    <i class="fa-solid fa-pen-to-square text-primary"></i>
                </button>
                <button class="btn btn-sm btn-light border" onclick="toggleEmployeeStatus(${emp.id}, ${emp.active !== false})">
                    <i class="fa-solid ${emp.active !== false ? 'fa-user-slash text-danger' : 'fa-user-check text-success'}"></i>
                </button>
            </td>
        </tr>
    `).join('');
}

function openAddEmployeeModal() {
    document.getElementById('employeeForm').reset();
    document.getElementById('empDbId').value = '';
    document.getElementById('employeeModalTitle').textContent = 'Add New Employee';
    document.getElementById('empCustomId').value = 'EMP-' + Math.floor(1000 + Math.random() * 9000);
    document.getElementById('empJoiningDate').value = new Date().toISOString().split('T')[0];
    const modal = new bootstrap.Modal(document.getElementById('employeeModal'));
    modal.show();
}

async function openEditEmployeeModal(id) {
    const emp = currentEmployees.find(e => e.id === id);
    if (!emp) return;
    document.getElementById('empDbId').value = emp.id;
    document.getElementById('empCustomId').value = emp.employeeId;
    document.getElementById('empFullName').value = emp.fullName;
    document.getElementById('empEmail').value = emp.email;
    document.getElementById('empPhone').value = emp.phone || '';
    document.getElementById('empDept').value = emp.department || 'Engineering';
    document.getElementById('empDesignation').value = emp.designation || '';
    document.getElementById('empJoiningDate').value = emp.joiningDate || '';
    document.getElementById('empBankAccount').value = emp.bankAccount || '';
    document.getElementById('empIfsc').value = emp.ifscCode || '';
    document.getElementById('empPan').value = emp.pan || '';
    document.getElementById('empBasicSalary').value = emp.basicSalary;
    document.getElementById('empHra').value = emp.hra;
    document.getElementById('empAllowances').value = emp.specialAllowances;
    document.getElementById('empActive').checked = emp.active !== false;

    document.getElementById('employeeModalTitle').textContent = 'Edit Employee: ' + emp.fullName;
    const modal = new bootstrap.Modal(document.getElementById('employeeModal'));
    modal.show();
}

document.getElementById('employeeForm').addEventListener('submit', async function(e) {
    e.preventDefault();
    const id = document.getElementById('empDbId').value;
    const payload = {
        id: id ? parseInt(id) : (currentEmployees.length > 0 ? Math.max(...currentEmployees.map(e => e.id || 0)) + 1 : 1),
        employeeId: document.getElementById('empCustomId').value.trim(),
        fullName: document.getElementById('empFullName').value.trim(),
        email: document.getElementById('empEmail').value.trim(),
        phone: document.getElementById('empPhone').value.trim(),
        department: document.getElementById('empDept').value,
        designation: document.getElementById('empDesignation').value.trim(),
        joiningDate: document.getElementById('empJoiningDate').value,
        bankAccount: document.getElementById('empBankAccount').value.trim(),
        ifscCode: document.getElementById('empIfsc').value.trim(),
        pan: document.getElementById('empPan').value.trim(),
        basicSalary: parseFloat(document.getElementById('empBasicSalary').value),
        hra: parseFloat(document.getElementById('empHra').value),
        specialAllowances: parseFloat(document.getElementById('empAllowances').value),
        active: document.getElementById('empActive').checked
    };

    const method = id ? 'PUT' : 'POST';
    const url = id ? `/api/employees/${id}` : '/api/employees';

    try {
        const res = await apiFetch(url, {
            method: method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        if (!res || !res.ok) throw new Error(res ? await res.text() : 'static mode');
        bootstrap.Modal.getInstance(document.getElementById('employeeModal')).hide();
        showToast(id ? 'Employee updated successfully.' : 'Employee created successfully.');
        fetchEmployeesList();
    } catch(err) {
        let local = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
        if (id) {
            const idx = local.findIndex(e => e.id == id);
            if (idx !== -1) local[idx] = payload;
        } else {
            local.push(payload);
        }
        localStorage.setItem('payroll_employees', JSON.stringify(local));
        currentEmployees = local;
        bootstrap.Modal.getInstance(document.getElementById('employeeModal')).hide();
        showToast(id ? 'Employee updated successfully.' : 'Employee created successfully.');
        renderEmployeeRows(currentEmployees);
    }
});

async function toggleEmployeeStatus(id, currentStatus) {
    if (!confirm(`Are you sure you want to ${currentStatus ? 'deactivate' : 'activate'} this employee?`)) return;
    try {
        const res = await apiFetch(`/api/employees/${id}`, { method: 'DELETE' });
        if (!res || !res.ok) throw new Error();
        showToast('Employee status updated.');
        fetchEmployeesList();
    } catch(err) {
        let local = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
        const target = local.find(e => e.id == id);
        if (target) {
            target.active = !currentStatus;
            localStorage.setItem('payroll_employees', JSON.stringify(local));
            currentEmployees = local;
            renderEmployeeRows(currentEmployees);
            showToast('Employee status updated.');
        }
    }
}

/* ========================================================
   ATTENDANCE TAB
   ======================================================== */
async function loadAttendance() {
    const container = document.getElementById('mainContainer');
    const now = new Date();
    const curMonth = now.getMonth() + 1;
    const curYear = now.getFullYear();

    container.innerHTML = `
        <div class="row g-4">
            <div class="col-lg-5">
                <div class="card custom-table p-4">
                    <h6 class="fw-bold mb-3"><i class="fa-solid fa-pen-nib me-2 text-primary"></i>Record Monthly Attendance</h6>
                    <form id="attendanceForm">
                        <div class="mb-3">
                            <label class="form-label">Select Employee <span class="text-danger">*</span></label>
                            <select class="form-select" id="attEmployeeSelect" required>
                                <option value="">-- Choose Employee --</option>
                            </select>
                        </div>
                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label class="form-label">Month</label>
                                <select class="form-select" id="attMonth">
                                    ${monthNames.slice(1).map((m, i) => `<option value="${i+1}" ${i+1===curMonth?'selected':''}>${m}</option>`).join('')}
                                </select>
                            </div>
                            <div class="col-6">
                                <label class="form-label">Year</label>
                                <input type="number" class="form-control" id="attYear" value="${curYear}" required>
                            </div>
                        </div>
                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label class="form-label">Total Working Days</label>
                                <input type="number" class="form-control" id="attTotalDays" value="30" required>
                            </div>
                            <div class="col-6">
                                <label class="form-label">Days Present</label>
                                <input type="number" class="form-control" id="attDaysPresent" value="30" required>
                            </div>
                        </div>
                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label class="form-label">Unpaid Leaves (LOP)</label>
                                <input type="number" class="form-control" id="attUnpaidLeaves" value="0" required>
                            </div>
                            <div class="col-6">
                                <label class="form-label">Overtime Hours</label>
                                <input type="number" step="0.5" class="form-control" id="attOvertimeHours" value="0.0" required>
                            </div>
                        </div>
                        <button type="submit" class="btn btn-primary w-100 py-2">
                            <i class="fa-solid fa-check me-1"></i> Save Attendance Record
                        </button>
                    </form>
                </div>
            </div>

            <div class="col-lg-7">
                <div class="card custom-table p-4">
                    <h6 class="fw-bold mb-3"><i class="fa-solid fa-clock-rotate-left me-2 text-primary"></i>Saved Attendance Entries</h6>
                    <div class="table-responsive">
                        <table class="table align-middle">
                            <thead>
                                <tr>
                                    <th>Employee</th>
                                    <th>Period</th>
                                    <th>Working / Present</th>
                                    <th>LOP</th>
                                    <th>Overtime</th>
                                </tr>
                            </thead>
                            <tbody id="attendanceTableBody">
                                <tr><td colspan="5" class="text-center py-4 text-muted">Loading attendance...</td></tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    `;

    const totalInput = document.getElementById('attTotalDays');
    const presentInput = document.getElementById('attDaysPresent');
    const unpaidInput = document.getElementById('attUnpaidLeaves');

    presentInput.addEventListener('input', () => {
        const tot = parseInt(totalInput.value) || 0;
        const pres = parseInt(presentInput.value) || 0;
        unpaidInput.value = Math.max(0, tot - pres);
    });

    const emps = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
    const select = document.getElementById('attEmployeeSelect');
    emps.forEach(e => {
        const opt = document.createElement('option');
        opt.value = e.id;
        opt.textContent = `${e.fullName} (${e.employeeId}) - ${e.department || 'Staff'}`;
        select.appendChild(opt);
    });

    fetchAttendanceList();

    document.getElementById('attendanceForm').addEventListener('submit', async function(e) {
        e.preventDefault();
        const empId = parseInt(document.getElementById('attEmployeeSelect').value);
        const emp = emps.find(x => x.id == empId);
        const payload = {
            id: Date.now(),
            employeeId: empId,
            employeeName: emp ? emp.fullName : 'Employee',
            month: parseInt(document.getElementById('attMonth').value),
            year: parseInt(document.getElementById('attYear').value),
            totalWorkingDays: parseInt(document.getElementById('attTotalDays').value),
            daysPresent: parseInt(document.getElementById('attDaysPresent').value),
            unpaidLeaves: parseInt(document.getElementById('attUnpaidLeaves').value),
            overtimeHours: parseFloat(document.getElementById('attOvertimeHours').value)
        };

        try {
            const res = await apiFetch('/api/attendance', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
            if (!res || !res.ok) throw new Error(res ? await res.text() : 'static');
        } catch(err) {
            let local = JSON.parse(localStorage.getItem('payroll_attendance') || '[]');
            const idx = local.findIndex(a => a.employeeId == payload.employeeId && a.month == payload.month && a.year == payload.year);
            if (idx !== -1) local[idx] = payload;
            else local.push(payload);
            localStorage.setItem('payroll_attendance', JSON.stringify(local));
        }

        showToast('Attendance recorded successfully.');
        fetchAttendanceList();
    });
}

async function fetchAttendanceList() {
    let list = [];
    try {
        const res = await apiFetch('/api/attendance/all');
        if (res && res.ok) {
            list = await res.json();
            localStorage.setItem('payroll_attendance', JSON.stringify(list));
        } else {
            throw new Error();
        }
    } catch(e) {
        list = JSON.parse(localStorage.getItem('payroll_attendance') || '[]');
    }

    const tbody = document.getElementById('attendanceTableBody');
    if (!tbody) return;
    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-center py-4 text-muted">No attendance entries recorded yet.</td></tr>`;
        return;
    }
    tbody.innerHTML = list.map(a => `
        <tr>
            <td class="fw-semibold">${a.employeeName || 'EMP #' + a.employeeId}</td>
            <td><span class="badge bg-light text-dark border">${monthNames[a.month]} ${a.year}</span></td>
            <td>${a.totalWorkingDays} / <span class="fw-bold text-success">${a.daysPresent}</span></td>
            <td><span class="${a.unpaidLeaves > 0 ? 'badge bg-danger' : 'badge bg-light text-muted border'}">${a.unpaidLeaves} LOP</span></td>
            <td>${a.overtimeHours} hrs</td>
        </tr>
    `).join('');
}

/* ========================================================
   RUN PAYROLL TAB
   ======================================================== */
async function loadPayroll() {
    const container = document.getElementById('mainContainer');
    const now = new Date();
    const curMonth = now.getMonth() + 1;
    const curYear = now.getFullYear();

    container.innerHTML = `
        <div class="row g-4">
            <div class="col-lg-5">
                <div class="card custom-table p-4">
                    <h6 class="fw-bold mb-3"><i class="fa-solid fa-calculator me-2 text-primary"></i>Calculate & Generate Payroll</h6>
                    <form id="payrollForm">
                        <div class="mb-3">
                            <label class="form-label">Employee <span class="text-danger">*</span></label>
                            <select class="form-select" id="payEmployeeSelect" required>
                                <option value="">-- Select Employee --</option>
                            </select>
                        </div>
                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label class="form-label">Payroll Month</label>
                                <select class="form-select" id="payMonth">
                                    ${monthNames.slice(1).map((m, i) => `<option value="${i+1}" ${i+1===curMonth?'selected':''}>${m}</option>`).join('')}
                                </select>
                            </div>
                            <div class="col-6">
                                <label class="form-label">Payroll Year</label>
                                <input type="number" class="form-control" id="payYear" value="${curYear}" required>
                            </div>
                        </div>

                        <div class="p-3 bg-light rounded-3 mb-3 border">
                            <h6 class="fw-bold mb-2 small text-uppercase text-muted">Statutory Formula Breakdown:</h6>
                            <ul class="small text-muted mb-0 ps-3">
                                <li>Gross = Basic + HRA + Special Allowances + OT</li>
                                <li>LOP Deduction = (Gross / Working Days) * Unpaid Leaves</li>
                                <li>PF = 12% of Basic Salary</li>
                                <li>PT = ₹200.00 Fixed statutory slab</li>
                                <li>TDS = Progressive annual gross income slab</li>
                            </ul>
                        </div>

                        <button type="submit" class="btn btn-success w-100 py-2 fw-semibold" id="generatePayrollBtn">
                            <i class="fa-solid fa-bolt me-1"></i> Disburse & Generate Payslip
                        </button>
                    </form>
                </div>
            </div>

            <div class="col-lg-7">
                <div class="card custom-table p-4" id="payrollPreviewCard">
                    <h6 class="fw-bold mb-3"><i class="fa-solid fa-eye me-2 text-primary"></i>Live Salary Computation Preview</h6>
                    <div id="payrollCalculationOutput" class="text-center py-5 text-muted">
                        <i class="fa-solid fa-file-invoice-dollar fs-1 mb-2 d-block text-secondary"></i>
                        Select an employee above to preview real-time salary calculations.
                    </div>
                </div>
            </div>
        </div>
    `;

    const emps = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
    const select = document.getElementById('payEmployeeSelect');
    emps.filter(e => e.active !== false).forEach(e => {
        const opt = document.createElement('option');
        opt.value = e.id;
        opt.textContent = `${e.fullName} (${e.employeeId}) - Basic: ₹${e.basicSalary}`;
        select.appendChild(opt);
    });

    document.getElementById('payEmployeeSelect').addEventListener('change', updatePayrollPreview);
    document.getElementById('payMonth').addEventListener('change', updatePayrollPreview);
    document.getElementById('payYear').addEventListener('change', updatePayrollPreview);

    document.getElementById('payrollForm').addEventListener('submit', async function(e) {
        e.preventDefault();
        const empId = document.getElementById('payEmployeeSelect').value;
        const month = document.getElementById('payMonth').value;
        const year = document.getElementById('payYear').value;

        const btn = document.getElementById('generatePayrollBtn');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span> Generating...';

        try {
            const res = await apiFetch(`/api/payroll/generate?employeeId=${empId}&month=${month}&year=${year}`, {
                method: 'POST'
            });
            const data = res ? await res.json() : null;
            if (!res || !res.ok) {
                throw new Error(data && data.message ? data.message : 'static mode - fallback');
            }
            showToast('Payroll processed and disbursed successfully!');
            window.open(`/payslip.html?emp=${empId}&month=${month}&year=${year}`, '_blank');
            updatePayrollPreview();
        } catch(err) {
            const localPayrolls = JSON.parse(localStorage.getItem('payroll_records') || '[]');
            const exists = localPayrolls.some(p => p.employeeId == empId && p.month == month && p.year == year);
            if (exists) {
                showToast(`Payroll record already exists for this period!`, true);
            } else {
                const emp = emps.find(x => x.id == empId);
                const attList = JSON.parse(localStorage.getItem('payroll_attendance') || '[]');
                const att = attList.find(a => a.employeeId == empId && a.month == month && a.year == year) || 
                            { totalWorkingDays: 30, daysPresent: 30, unpaidLeaves: 0, overtimeHours: 0 };
                
                const basic = Number(emp.basicSalary);
                const hra = Number(emp.hra);
                const allowances = Number(emp.specialAllowances);
                const otRate = (basic / att.totalWorkingDays) * 1.5;
                const otPay = otRate * att.overtimeHours;
                const gross = basic + hra + allowances + otPay;
                const lop = (gross / att.totalWorkingDays) * att.unpaidLeaves;
                const pf = basic * 0.12;
                const pt = 200.00;
                const annualGross = gross * 12;
                let tdsAnnual = 0;
                if (annualGross > 1000000) tdsAnnual = (annualGross - 1000000) * 0.30 + 112500;
                else if (annualGross > 500000) tdsAnnual = (annualGross - 500000) * 0.20 + 12500;
                else if (annualGross > 250000) tdsAnnual = (annualGross - 250000) * 0.05;
                const tds = tdsAnnual / 12;
                const totalDeductions = lop + pf + pt + tds;
                const netSalary = gross - totalDeductions;

                const newRec = {
                    id: Date.now(),
                    employeeId: parseInt(empId),
                    employeeName: emp.fullName,
                    employeeCustomId: emp.employeeId,
                    month: parseInt(month),
                    year: parseInt(year),
                    grossSalary: gross,
                    lopDeduction: lop,
                    pf: pf,
                    pt: pt,
                    tds: tds,
                    totalDeductions: totalDeductions,
                    netSalary: netSalary
                };
                localPayrolls.push(newRec);
                localStorage.setItem('payroll_records', JSON.stringify(localPayrolls));

                showToast('Payroll processed and disbursed successfully!');
                window.open(`/payslip.html?emp=${empId}&month=${month}&year=${year}`, '_blank');
                updatePayrollPreview();
            }
        } finally {
            btn.disabled = false;
            btn.innerHTML = '<i class="fa-solid fa-bolt me-1"></i> Disburse & Generate Payslip';
        }
    });
}

async function updatePayrollPreview() {
    const empId = document.getElementById('payEmployeeSelect').value;
    const month = document.getElementById('payMonth').value;
    const year = document.getElementById('payYear').value;
    const preview = document.getElementById('payrollCalculationOutput');

    if (!empId) {
        preview.innerHTML = `<div class="text-center py-5 text-muted">Select an employee above to preview real-time salary calculations.</div>`;
        return;
    }

    const emps = JSON.parse(localStorage.getItem('payroll_employees') || '[]');
    const emp = emps.find(e => e.id == empId);
    if (!emp) return;

    let att = { totalWorkingDays: 30, daysPresent: 30, unpaidLeaves: 0, overtimeHours: 0 };
    try {
        const attRes = await apiFetch(`/api/attendance/employee/${empId}/month/${month}/year/${year}`);
        if (attRes && attRes.ok) att = await attRes.json();
        else throw new Error();
    } catch(e) {
        const localAtt = JSON.parse(localStorage.getItem('payroll_attendance') || '[]');
        att = localAtt.find(a => a.employeeId == empId && a.month == month && a.year == year) || att;
    }

    let existingPayroll = null;
    try {
        const payRes = await apiFetch(`/api/payroll/employee/${empId}/month/${month}/year/${year}`);
        if (payRes.ok) existingPayroll = await payRes.json();
        else throw new Error();
    } catch(e) {
        const localPay = JSON.parse(localStorage.getItem('payroll_records') || '[]');
        existingPayroll = localPay.find(p => p.employeeId == empId && p.month == month && p.year == year);
    }

    const basic = Number(emp.basicSalary);
    const hra = Number(emp.hra);
    const allowances = Number(emp.specialAllowances);
    const otRate = (basic / att.totalWorkingDays) * 1.5;
    const otPay = otRate * att.overtimeHours;
    const gross = basic + hra + allowances + otPay;

    const lop = (gross / att.totalWorkingDays) * att.unpaidLeaves;
    const pf = basic * 0.12;
    const pt = 200.00;

    const annualGross = gross * 12;
    let tdsAnnual = 0;
    if (annualGross > 1000000) {
        tdsAnnual = (annualGross - 1000000) * 0.30 + 112500;
    } else if (annualGross > 500000) {
        tdsAnnual = (annualGross - 500000) * 0.20 + 12500;
    } else if (annualGross > 250000) {
        tdsAnnual = (annualGross - 250000) * 0.05;
    }
    const tds = tdsAnnual / 12;

    const totalDeductions = lop + pf + pt + tds;
    const netSalary = gross - totalDeductions;

    preview.innerHTML = `
        ${existingPayroll ? `
            <div class="alert alert-success d-flex justify-content-between align-items-center py-2 px-3 mb-3">
                <span><i class="fa-solid fa-check-double me-1"></i> Payroll already disbursed for this period.</span>
                <a href="/payslip.html?emp=${empId}&month=${month}&year=${year}" target="_blank" class="btn btn-sm btn-primary">
                    <i class="fa-solid fa-receipt me-1"></i> View Official Payslip
                </a>
            </div>
        ` : ''}

        <div class="row g-3 text-start">
            <div class="col-md-6">
                <div class="p-3 bg-light rounded-3 border">
                    <h6 class="fw-bold text-success mb-2"><i class="fa-solid fa-plus-circle me-1"></i> Earnings Summary</h6>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>Basic Salary:</span><span class="fw-bold">${formatCurrency(basic)}</span></div>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>HRA:</span><span>${formatCurrency(hra)}</span></div>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>Special Allowances:</span><span>${formatCurrency(allowances)}</span></div>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>Overtime Pay (${att.overtimeHours}h):</span><span>${formatCurrency(otPay)}</span></div>
                    <div class="d-flex justify-content-between pt-2 fw-bold text-dark"><span>Total Gross:</span><span class="text-success">${formatCurrency(gross)}</span></div>
                </div>
            </div>

            <div class="col-md-6">
                <div class="p-3 bg-light rounded-3 border">
                    <h6 class="fw-bold text-danger mb-2"><i class="fa-solid fa-minus-circle me-1"></i> Statutory Deductions</h6>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>LOP Deduction (${att.unpaidLeaves}d):</span><span>${formatCurrency(lop)}</span></div>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>Provident Fund (12%):</span><span>${formatCurrency(pf)}</span></div>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>Professional Tax (PT):</span><span>${formatCurrency(pt)}</span></div>
                    <div class="d-flex justify-content-between py-1 border-bottom small"><span>TDS (Income Tax):</span><span>${formatCurrency(tds)}</span></div>
                    <div class="d-flex justify-content-between pt-2 fw-bold text-dark"><span>Total Deductions:</span><span class="text-danger">-${formatCurrency(totalDeductions)}</span></div>
                </div>
            </div>

            <div class="col-12">
                <div class="p-3 rounded-3 text-center border" style="background: #eff6ff; border-color: #3b82f6 !important;">
                    <span class="text-muted small fw-semibold text-uppercase d-block">Estimated Net In-Hand Salary</span>
                    <h2 class="fw-bolder text-primary mb-0">${formatCurrency(netSalary)}</h2>
                    <small class="text-muted">Attendance Basis: ${att.daysPresent} Present / ${att.totalWorkingDays} Working Days</small>
                </div>
            </div>
        </div>
    `;
}

/* ========================================================
   PAYSLIP HISTORY TAB
   ======================================================== */
async function loadPayslipHistory() {
    const container = document.getElementById('mainContainer');
    container.innerHTML = `
        <div class="card custom-table p-4">
            <div class="d-flex justify-content-between align-items-center mb-4">
                <h6 class="fw-bold mb-0">Generated Payslips Archive</h6>
                <button class="btn btn-sm btn-outline-primary" onclick="loadPayslipHistory()">
                    <i class="fa-solid fa-arrows-rotate me-1"></i> Refresh
                </button>
            </div>

            <div class="table-responsive">
                <table class="table align-middle">
                    <thead>
                        <tr>
                            <th>Employee ID</th>
                            <th>Employee Name</th>
                            <th>Month / Year</th>
                            <th>Gross Earnings</th>
                            <th>Deductions</th>
                            <th>Net Disbursed</th>
                            <th class="text-end">Payslip Action</th>
                        </tr>
                    </thead>
                    <tbody id="payslipsHistoryBody">
                        <tr><td colspan="7" class="text-center py-4 text-muted">Loading payslips history...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    `;

    let list = [];
    try {
        const res = await apiFetch('/api/payroll/all');
        if (res && res.ok) {
            list = await res.json();
            localStorage.setItem('payroll_records', JSON.stringify(list));
        } else {
            throw new Error();
        }
    } catch(e) {
        list = JSON.parse(localStorage.getItem('payroll_records') || '[]');
    }

    const tbody = document.getElementById('payslipsHistoryBody');
    if (!tbody) return;
    if (list.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">No historical payslips generated yet.</td></tr>`;
        return;
    }
    tbody.innerHTML = list.map(p => `
        <tr>
            <td class="fw-bold">${p.employeeCustomId || 'EMP-' + p.employeeId}</td>
            <td class="fw-semibold">${p.employeeName || 'Staff Member'}</td>
            <td><span class="badge bg-light text-dark border">${monthNames[p.month]} ${p.year}</span></td>
            <td>${formatCurrency(p.grossSalary)}</td>
            <td class="text-danger">-${formatCurrency(p.totalDeductions)}</td>
            <td class="fw-bold text-success">${formatCurrency(p.netSalary)}</td>
            <td class="text-end">
                <a href="/payslip.html?emp=${p.employeeId}&month=${p.month}&year=${p.year}" target="_blank" class="btn btn-sm btn-primary">
                    <i class="fa-solid fa-print me-1"></i> View / Print
                </a>
            </td>
        </tr>
    `).join('');
}

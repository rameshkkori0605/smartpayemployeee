# 💼 Employee Payroll Management System (PayMaster)

> Enterprise-grade Employee Payroll Management System built with **Java 17+ (Backend)** and responsive **HTML5/Bootstrap 5 (Frontend)**. Designed for academic and production evaluation, supporting both local full-stack Java execution and seamless Vercel cloud deployment.

---

## 🚀 Live Access & Quick Demo

* **Localhost URL:** [http://localhost:8080/login.html](http://localhost:8080/login.html)
* **Default Admin Credentials:**
  * **Email:** `admin@payroll.com`
  * **Password:** `admin123`

---

## 🛠️ Technical Stack

* **Backend:** Java 17+ (Spring Boot 3.x / Standalone Java HTTP Engine)
* **Financial Math:** `java.math.BigDecimal` (Strict financial precision, zero float/double drift)
* **Database:** MySQL 8.x (`schema.sql` provided) & Embedded In-Memory Database (zero setup needed)
* **Frontend:** Responsive HTML5, CSS3, Bootstrap 5, FontAwesome 6, Vanilla JavaScript (`fetch()` API)
* **Deployment Ready:** Vercel (`vercel.json`), GitHub, Maven (`pom.xml`)
* **Total Project Size:** `< 1 MB` (Well under the 20 MB requirement)

---

## 🗂️ Core Functional Modules

1. **Authentication & Role-Based Access:** Protected endpoints, secure session storage, pre-seeded admin user.
2. **Interactive KPI Dashboard:** Real-time metrics for Active Employees, Monthly Gross Payroll, Total Deductions, and Net Disbursed Salary.
3. **Employee Management (Full CRUD):** Add, view, edit, and deactivate employees across departments with full financial metadata (Basic, HRA, Allowances, Bank A/C, IFSC, PAN).
4. **Attendance & Leave Tracker:** Log monthly total working days, days present, unpaid leaves (LOP), and overtime hours.
5. **Compliant Payroll Calculation Engine:**
   * $\text{Gross Salary} = \text{Basic} + \text{HRA} + \text{Special Allowances} + \text{Overtime Pay}$
   * $\text{LOP Deduction} = \left(\frac{\text{Gross Salary}}{\text{Total Working Days}}\right) \times \text{Unpaid Leaves}$
   * $\text{Provident Fund (PF)} = 12\% \text{ of Basic Salary}$
   * $\text{Professional Tax (PT)} = \text{₹200.00 Fixed}$
   * $\text{TDS (Income Tax)} = \text{Progressive annual tax slab}$
   * $\text{Total Deductions} = \text{LOP} + \text{PF} + \text{PT} + \text{TDS}$
   * $\text{Net In-Hand Salary} = \text{Gross Salary} - \text{Total Deductions}$
   * **Duplicate Prevention:** Prevents generating duplicate payroll for the same employee in the same month/year.
6. **Printable Itemized Payslip Generator:** Official payslip with company header, itemized earnings vs. deductions, and Net Payable in numbers and words.

---

## 📁 Repository Directory Structure

```text
├── pom.xml                               # Complete Maven Project Configuration
├── vercel.json                           # Vercel Deployment Configuration
├── .gitignore                            # Git clean commit rules
├── run.bat                               # 1-Click Windows Local Run Script
├── src/
│   ├── main/
│   │   ├── java/com/example/payroll/
│   │   │   ├── PayrollAppServer.java     # Zero-dependency Java HTTP Server (Port 8080)
│   │   │   ├── PayrollApplication.java   # Spring Boot Application Entry Point
│   │   │   ├── model/                    # Employee, User, Attendance, PayrollRecord
│   │   │   ├── dto/                      # EmployeeDto, AttendanceDto, PayrollDto, etc.
│   │   │   ├── repository/               # Repositories & In-Memory Storage
│   │   │   ├── service/                  # PayrollService (BigDecimal math), EmployeeService, DataSeeder
│   │   │   └── exception/                # Exception handlers
│   │   └── resources/
│   │       ├── application.properties    # Spring Boot Configuration
│   │       ├── schema.sql                # MySQL 8.x Table Definitions
│   │       └── static/                   # Production Responsive Frontend
│   │           ├── login.html            # Admin Sign-In Page
│   │           ├── index.html            # Dashboard, Employee CRUD, Attendance, Payroll
│   │           ├── payslip.html          # Printable Itemized Payslip
│   │           ├── css/styles.css        # Custom CSS styling
│   │           └── js/app.js             # Dynamic frontend integration
└── pom.xml                               # Complete Maven Project Configuration
```

---

## 💻 Local Run Instructions

### Option 1: 1-Click Launch (Recommended)
Double-click `run.bat` in the project root. The Java application will compile and launch on `http://localhost:8080`.

### Option 2: Maven Command Line
```bash
mvn clean package
mvn spring-boot:run
```

---

## ☁️ How to Deploy on Vercel

1. **Initialize Git & Push to GitHub:**
   ```bash
   git init
   git add .
   git commit -m "Initial commit - Employee Payroll Management System"
   git branch -M main
   git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPOSITORY>.git
   git push -u origin main
   ```
2. **Import into Vercel:**
   * Go to [vercel.com](https://vercel.com/) and click **"Add New Project"**.
   * Import your GitHub repository.
   * Framework Preset: **Other** (Vercel automatically detects `vercel.json` and `public/`).
   * Click **Deploy**.
3. **Done!** Your system will be live at `https://<your-project>.vercel.app`!

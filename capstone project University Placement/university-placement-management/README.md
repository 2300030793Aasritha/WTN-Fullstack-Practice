# University Placement Management System

A complete, full-stack **Java 17 & Spring Boot 3 Microservices** platform for managing end-to-end university campus placements — complete with **7 independent microservices**, **MySQL database (14 normalized tables)**, **JWT + BCrypt security**, **3 role-based responsive dashboards** (Student, Placement Officer, Recruiter), and **live Chart.js analytics**.

---

## Microservices Overview

| # | Service | Port | Responsibilities |
|---|---------|------|------------------|
| 1 | `auth-service` | **8081** | Registration, Login, BCrypt password hashing, JWT issuance, Role-Based Access Control |
| 2 | `student-service` | **8082** | Student profiles, CGPA, backlogs, semester academic history, resume URL & file upload |
| 3 | `company-service` | **8083** | Company registration & profiles, recruiter management |
| 4 | `placement-service` | **8084** | Placement drives, job roles, packages, locations, publish/close workflows, eligibility criteria |
| 5 | `eligibility-service` | **8085** | Automated CGPA, branch, backlog, graduation year & percentage checks with rejection reasons |
| 6 | `application-service` | **8086** | Drive applications, duplicate prevention, aptitude/technical tests, interviews, results, history, analytics |
| 7 | `notification-service` | **8087** | Application, drive, test, interview, selection/rejection alerts, broadcast & mark-as-read |

Frontend Portal: **`http://localhost:5500`** (HTML5, CSS3, JavaScript, Bootstrap 5, Chart.js)

---

## Project Structure

```text
university-placement-management/
├── pom.xml                       # Parent Maven multi-module POM (Java 17 / Spring Boot 3.4.10)
├── .vscode/                      # Ready-to-use VS Code launch, tasks, settings, extensions
├── auth-service/                 # Port 8081
├── student-service/              # Port 8082
├── company-service/              # Port 8083
├── placement-service/            # Port 8084
├── eligibility-service/          # Port 8085
├── application-service/          # Port 8086
├── notification-service/         # Port 8087
├── frontend/                     # Responsive multi-role web portal
├── database/
│   ├── schema.sql                # MySQL schema (14 tables with PKs, FKs, indexes)
│   └── seed.sql                  # Realistic demo data (password: Password@123)
├── documentation/
│   ├── ARCHITECTURE.md           # Mermaid system & ER diagrams
│   ├── API_DOCUMENTATION.md      # Complete REST API reference
│   └── University_Placement_API.postman_collection.json
├── scripts/                      # Start/stop helpers for macOS & Windows
└── README.md
```

---

## Prerequisites

1. **Java 17+** (JDK 17 recommended; project targets `--release 17`)
2. **Apache Maven 3.9+**
3. **MySQL 8.0+** (running on port `3306`)
4. **Visual Studio Code** with recommended extensions:
   - Extension Pack for Java (`vscjava.vscode-java-pack`)
   - Spring Boot Extension Pack (`vmware.vscode-boot-dev-pack`)
   - Spring Boot Dashboard (`vscjava.vscode-spring-boot-dashboard`)
   - Maven for Java (`vscjava.vscode-maven`)
   - Live Server (`ritwickdey.LiveServer`)
   - MySQL Client (`cweijan.vscode-mysql-client2`)
   - REST Client (`humao.rest-client`)

---

## Step 1: Database Setup (MySQL)

Start your MySQL server and run both SQL scripts:

### macOS / Linux
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

### Windows (PowerShell / Command Prompt)
```cmd
mysql -u root -p < database\schema.sql
mysql -u root -p < database\seed.sql
```

> **Note on MySQL credentials**: Each microservice reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables, defaulting to:
> - `DB_URL`: `jdbc:mysql://localhost:3306/university_placement_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
> - `DB_USERNAME`: `root`
> - `DB_PASSWORD`: `root`
>
> Set `export DB_PASSWORD="your_password"` (macOS) or `set DB_PASSWORD=your_password` (Windows) if your MySQL password differs.

---

## Step 2: Build & Run Automated Tests

```bash
cd university-placement-management
mvn clean verify
```

This compiles all 7 microservices, executes unit & integration tests (using H2 in MySQL compatibility mode so tests run anywhere without mutating your MySQL DB), and packages runnable Spring Boot JARs in each module's `target/` directory.

---

## Step 3: Running the Project in VS Code

### Option A: Using VS Code Run & Debug (Easiest)
1. Open the `university-placement-management` folder in VS Code.
2. Install recommended extensions when prompted.
3. Press **Ctrl+Shift+D** (Windows) / **Cmd+Shift+D** (macOS) to open **Run & Debug**.
4. Select **"Run All 7 Microservices"** and press **F5**.
5. Right-click `frontend/index.html` and click **"Open with Live Server"** (or run the task `Frontend: Serve on Port 5500`).

### Option B: Using One-Click Scripts

**macOS / Linux:**
```bash
chmod +x scripts/start-all-mac.sh scripts/stop-all-mac.sh
DB_PASSWORD="your_mysql_password" ./scripts/start-all-mac.sh
# To stop everything:
./scripts/stop-all-mac.sh
```

**Windows:**
```cmd
set DB_PASSWORD=your_mysql_password
scripts\start-all-win.bat
```

### Option C: Run Individual Services Manually
Open separate terminals inside VS Code and run:
```bash
mvn -pl auth-service spring-boot:run
mvn -pl student-service spring-boot:run
mvn -pl company-service spring-boot:run
mvn -pl placement-service spring-boot:run
mvn -pl eligibility-service spring-boot:run
mvn -pl application-service spring-boot:run
mvn -pl notification-service spring-boot:run
```

Start the frontend:
```bash
python3 -m http.server 5500 --directory frontend
```
Then open: **`http://localhost:5500`**

---

## Demo Login Credentials

All seeded accounts use password: **`Password@123`**

| Role | Email | Dashboard |
|------|-------|-----------|
| **Placement Officer** | `officer@university.edu` | `officer-dashboard.html` |
| **Student (CSE, 9.18 CGPA)** | `ananya.iyer@university.edu` | `student-dashboard.html` |
| **Student (CSE, Placed at Amazon)** | `aarav.sharma@university.edu` | `student-dashboard.html` |
| **Student (MECH, 2 Active Backlogs)** | `karan.m@university.edu` | `student-dashboard.html` |
| **Recruiter (Amazon India)** | `recruiter.amazon@company.com` | `recruiter-dashboard.html` |
| **Recruiter (Infosys Digital)** | `recruiter.infosys@company.com` | `recruiter-dashboard.html` |
| **Recruiter (TCS Digital)** | `recruiter.tcs@company.com` | `recruiter-dashboard.html` |

---

## Health Check Endpoints

- http://localhost:8081/api/auth/health
- http://localhost:8082/api/students/health
- http://localhost:8083/api/companies/health
- http://localhost:8084/api/drives/health
- http://localhost:8085/api/eligibility/health
- http://localhost:8086/api/applications/health
- http://localhost:8087/api/notifications/health

---

## API & Architecture Docs

- [API Documentation](documentation/API_DOCUMENTATION.md)
- [Architecture & ER Diagrams](documentation/ARCHITECTURE.md)
- [Postman Collection](documentation/University_Placement_API.postman_collection.json)

---

## Troubleshooting

- **Port already in use**: Check running processes (`lsof -i :8081` on macOS or `netstat -ano | findstr 8081` on Windows).
- **MySQL Access denied**: Verify `DB_USERNAME` and `DB_PASSWORD` match your local MySQL root credentials.
- **CORS issues in browser**: Always serve `frontend/` over HTTP (`http://localhost:5500`) via Live Server or `python3 -m http.server` rather than double-clicking the HTML file.
- **JWT secret mismatch**: All 7 services share the same `JWT_SECRET` environment variable. Leave it at default for local development or set the same value for every service.

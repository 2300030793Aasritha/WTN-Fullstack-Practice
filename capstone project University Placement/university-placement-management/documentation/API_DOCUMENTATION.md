# API Documentation — University Placement Management System

Base URLs:
- **AuthService**: `http://localhost:8081/api/auth`
- **StudentService**: `http://localhost:8082/api/students`
- **CompanyService**: `http://localhost:8083/api`
- **PlacementService**: `http://localhost:8084/api/drives`
- **EligibilityService**: `http://localhost:8085/api/eligibility`
- **ApplicationService**: `http://localhost:8086/api/applications`
- **NotificationService**: `http://localhost:8087/api/notifications`

All protected endpoints expect header:
```http
Authorization: Bearer <JWT_TOKEN>
```

## 1. AuthService (8081)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/auth/health` | Public | Health check |
| POST | `/api/auth/register` | Public | Register Student / Recruiter / Officer |
| POST | `/api/auth/login` | Public | Authenticate & receive JWT + profile IDs |
| GET | `/api/auth/me` | Authenticated | Get current user profile |
| GET | `/api/auth/users` | OFFICER | List all users |
| GET | `/api/auth/users/role/{role}` | OFFICER | List users by role |
| PATCH | `/api/auth/users/{id}/status` | OFFICER | Activate/deactivate account |
| DELETE | `/api/auth/users/{id}` | OFFICER | Delete user |

## 2. StudentService (8082)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/students/health` | Public | Health check |
| GET | `/api/students/stats` | Public | Total/placed/branch counts |
| POST | `/api/students` | Authenticated | Create student profile |
| GET | `/api/students` | OFFICER/RECRUITER | Search/filter students (`branch`, `minCgpa`, `maxBacklogs`, `graduationYear`, `placed`, `search`) |
| GET | `/api/students/{id}` | Owner/OFFICER/RECRUITER | Get student by ID |
| GET | `/api/students/user/{userId}` | Owner/OFFICER/RECRUITER | Get student by userId |
| PUT | `/api/students/{id}` | Owner/OFFICER | Update student profile |
| DELETE | `/api/students/{id}` | OFFICER | Delete student |
| PUT | `/api/students/{id}/resume-url` | Owner/OFFICER | Save resume URL |
| POST | `/api/students/{id}/resume` | Owner/OFFICER | Upload resume file (multipart PDF/DOC/DOCX) |
| GET | `/api/students/{id}/resume/download` | Owner/OFFICER/RECRUITER | Download uploaded resume |
| PATCH | `/api/students/{id}/placement-status` | OFFICER/RECRUITER/INTERNAL | Update placement status |
| GET | `/api/students/{studentId}/academics` | Owner/OFFICER/RECRUITER | List academic records |
| POST | `/api/students/{studentId}/academics` | Owner/OFFICER | Add semester record |
| PUT | `/api/students/{studentId}/academics/{academicId}` | Owner/OFFICER | Update semester record |
| DELETE | `/api/students/{studentId}/academics/{academicId}` | Owner/OFFICER | Delete semester record |

## 3. CompanyService (8083)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/companies/health` | Public | Health check |
| GET | `/api/companies/stats` | Public | Company & recruiter counts |
| GET | `/api/companies` | Public | List/search companies |
| GET | `/api/companies/{id}` | Public | Get company details |
| POST | `/api/companies` | OFFICER/RECRUITER | Register company |
| PUT | `/api/companies/{id}` | OFFICER/Owning RECRUITER | Update company |
| DELETE | `/api/companies/{id}` | OFFICER | Delete company |
| POST | `/api/recruiters` | OFFICER/RECRUITER | Register recruiter profile |
| GET | `/api/recruiters` | OFFICER | List all recruiters |
| GET | `/api/recruiters/user/{userId}` | Authenticated | Get recruiter by userId |
| GET | `/api/recruiters/company/{companyId}` | OFFICER/RECRUITER | List recruiters of company |
| PUT | `/api/recruiters/{id}` | Owner/OFFICER | Update recruiter |
| DELETE | `/api/recruiters/{id}` | OFFICER | Delete recruiter |

## 4. PlacementService (8084)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/drives/health` | Public | Health check |
| GET | `/api/drives/stats` | Public | Drive counts |
| GET | `/api/drives` | Public | List/filter drives (`status`, `companyId`, `branch`, `minPackage`, `search`) |
| GET | `/api/drives/{id}` | Public | Get drive + eligibility criteria |
| POST | `/api/drives` | OFFICER/Owning RECRUITER | Create drive + criteria |
| PUT | `/api/drives/{id}` | OFFICER/Owning RECRUITER | Update drive + criteria |
| PATCH | `/api/drives/{id}/publish` | OFFICER/Owning RECRUITER | Publish drive & notify students |
| PATCH | `/api/drives/{id}/close` | OFFICER/Owning RECRUITER | Close drive |
| DELETE | `/api/drives/{id}` | OFFICER/Owning RECRUITER | Delete drive |
| GET | `/api/drives/{driveId}/criteria` | Public | Get criteria |
| PUT | `/api/drives/{driveId}/criteria` | OFFICER/Owning RECRUITER | Update criteria |

## 5. EligibilityService (8085)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/eligibility/health` | Public | Health check |
| GET | `/api/eligibility/stats` | Public | Eligible student count |
| GET | `/api/eligibility/check?studentId=X&driveId=Y` | Authenticated | Detailed eligibility check & rejection reasons |
| GET | `/api/eligibility/student/{studentId}/drives` | Authenticated | Evaluate all drives for student |
| GET | `/api/eligibility/drive/{driveId}/students` | OFFICER/RECRUITER | List eligible students for drive |

## 6. ApplicationService (8086)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/applications/health` | Public | Health check |
| GET | `/api/applications/analytics` | Public | Full aggregated placement analytics |
| POST | `/api/applications` | STUDENT/OFFICER | Apply (checks eligibility + prevents duplicates) |
| GET | `/api/applications` | Role-scoped | List applications |
| GET | `/api/applications/{id}` | Authorized | Get single application |
| GET | `/api/applications/student/{studentId}` | Owner/OFFICER/RECRUITER | Student applications |
| GET | `/api/applications/drive/{driveId}` | OFFICER/Owning RECRUITER | Drive applications |
| GET | `/api/applications/{id}/history` | Authorized | Status history timeline |
| PATCH | `/api/applications/{id}/status` | OFFICER/Owning RECRUITER | Update status & notify |
| POST | `/api/applications/{id}/aptitude` | OFFICER/Owning RECRUITER | Save aptitude result & notify |
| GET | `/api/applications/aptitude/student/{studentId}` | Authorized | Student aptitude scores |
| POST | `/api/applications/{id}/technical` | OFFICER/Owning RECRUITER | Add technical round result & notify |
| GET | `/api/applications/technical/student/{studentId}` | Authorized | Student technical scores |
| POST | `/api/applications/{id}/interviews` | OFFICER/Owning RECRUITER | Schedule interview & notify |
| PUT | `/api/applications/interviews/{interviewId}` | OFFICER/Owning RECRUITER | Update/reschedule interview |
| GET | `/api/applications/interviews` | Role-scoped | List interviews |
| GET | `/api/applications/interviews/student/{studentId}` | Authorized | Student interviews |
| POST | `/api/applications/{id}/result` | OFFICER/Owning RECRUITER | Publish selection/rejection & notify |
| GET | `/api/applications/results` | Role-scoped | List final results |
| GET | `/api/applications/results/student/{studentId}` | Authorized | Student final results |

## 7. NotificationService (8087)
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/notifications/health` | Public | Health check |
| POST | `/api/notifications` | OFFICER/RECRUITER/INTERNAL | Create single notification |
| POST | `/api/notifications/broadcast` | OFFICER/RECRUITER/INTERNAL | Broadcast to role/branch/users |
| GET | `/api/notifications` | OFFICER | View all notifications |
| GET | `/api/notifications/user/{userId}` | Owner/OFFICER | User notifications |
| GET | `/api/notifications/user/{userId}/unread-count` | Owner/OFFICER | Unread count |
| PATCH | `/api/notifications/{id}/read` | Owner/OFFICER | Mark read |
| PATCH | `/api/notifications/user/{userId}/read-all` | Owner/OFFICER | Mark all read |
| DELETE | `/api/notifications/{id}` | Owner/OFFICER | Delete notification |

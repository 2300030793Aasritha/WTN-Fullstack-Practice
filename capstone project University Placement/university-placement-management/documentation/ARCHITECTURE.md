# System Architecture — University Placement Management System

## Microservices Topology

```mermaid
flowchart LR
    FE["Frontend Portal\nHTML / CSS / JS / Bootstrap 5\n(Port 5500)"]
    AUTH["AuthService\n(Port 8081)"]
    STU["StudentService\n(Port 8082)"]
    COM["CompanyService\n(Port 8083)"]
    PLC["PlacementService\n(Port 8084)"]
    ELG["EligibilityService\n(Port 8085)"]
    APP["ApplicationService\n(Port 8086)"]
    NOT["NotificationService\n(Port 8087)"]
    DB[("MySQL Database\nuniversity_placement_db\n(14 Normalized Tables)")]

    FE --> AUTH
    FE --> STU
    FE --> COM
    FE --> PLC
    FE --> ELG
    FE --> APP
    FE --> NOT

    AUTH --> STU
    AUTH --> COM
    AUTH --> NOT
    PLC --> COM
    PLC --> NOT
    ELG --> STU
    ELG --> PLC
    APP --> ELG
    APP --> STU
    APP --> PLC
    APP --> COM
    APP --> NOT
    NOT --> AUTH
    NOT --> STU

    AUTH --> DB
    STU --> DB
    COM --> DB
    PLC --> DB
    APP --> DB
    NOT --> DB
```

## Database Entity Relationships

```mermaid
erDiagram
    users ||--o| students : "has profile"
    users ||--o| recruiters : "has profile"
    users ||--o{ notifications : "receives"
    students ||--o{ academic_details : "has semesters"
    companies ||--o{ recruiters : "employs"
    companies ||--o{ placement_drives : "hosts"
    placement_drives ||--|| eligibility_criteria : "requires"
    students ||--o{ applications : "submits"
    placement_drives ||--o{ applications : "receives"
    applications ||--o| aptitude_results : "scores"
    applications ||--o{ technical_results : "scores"
    applications ||--o{ interviews : "schedules"
    applications ||--o| placement_results : "decides"
    applications ||--o{ application_status_history : "tracks"
```

## Security Design

- **Authentication**: `AuthService` hashes passwords with **BCrypt** and issues **HMAC-SHA256 JWT** tokens containing `userId`, `email`, `fullName`, and `role`.
- **Stateless Validation**: All 7 microservices validate `Authorization: Bearer <token>` on every protected route using a shared secret configured via `jwt.secret` / `JWT_SECRET`.
- **Inter-Service Security**: Internal server-to-server calls attach `X-Service-Key` (`INTERNAL_SERVICE_KEY`), enabling safe orchestration (e.g., eligibility verification before applying, notifications on status change).
- **Authorization Rules**:
  - `STUDENT`: Private access only to own student profile, academics, applications, test scores, interviews, offers, and notifications.
  - `RECRUITER`: Scoped strictly to their authorized company profile, drives, applicants, and hiring decisions.
  - `OFFICER`: Full administrative management and analytics visibility.

# LifeLink – Blood Donor and Request Management System

Spring Boot 3 + MySQL backend that also serves the HTML/CSS/JavaScript frontend from the same origin
(no CORS needed). Members register, log in, create donor profiles and send blood requests; an
administrator approves or rejects requests, and matching donors are notified.

## Requirements
- JDK 17+
- Maven 3.9+ (or an IDE such as IntelliJ / VS Code that bundles Maven)
- MySQL 8 running locally

## Run
```bash
cd backend/Lifelink

# 1. configure (see ../../.env.example)
export DB_PASSWORD=your_mysql_password
export ADMIN_EMAIL=admin@lifelink.local
export ADMIN_PASSWORD='ChangeMe-12345'     # PowerShell: $env:ADMIN_PASSWORD='ChangeMe-12345'

# 2. test, then start
mvn clean test
mvn spring-boot:run
```
Open http://localhost:8080. The database `lifelink` and its tables are created automatically
(or run `database/lifelink-schema.sql` yourself and start with `DDL_AUTO=none`).
To add the Maven wrapper once: `mvn -N wrapper:wrapper`.

Frontend files live in `frontend/` and are copied into the app at build time, so re-run
`mvn spring-boot:run` after editing them.

## Pages
| Page | Who |
|---|---|
| index.html, search-donors.html | everyone |
| register.html, login.html | visitors |
| dashboard.html, donor-register.html, request-blood.html | logged-in members |
| admin-login.html, admin.html | administrator |

## API
| Method & path | Access |
|---|---|
| GET `/api/auth/csrf` | public (token for POST/PUT) |
| POST `/api/auth/register`, `/login` | public |
| POST `/api/auth/logout`, GET `/api/auth/me` | logged in |
| GET `/api/donors/search?bloodGroup=&city=&availability=` | public, no contact details |
| POST `/api/donors/profile`, GET `/api/donors/profile/me` | member |
| POST `/api/requests`, GET `/api/requests/my`, GET `/api/requests/{id}`, PUT `/api/requests/{id}/cancel` | member (own requests only) |
| GET `/api/notifications/me`, PUT `/api/notifications/{id}/read`, PUT `/api/notifications/read-all` | member |
| GET `/api/admin/stats`, GET `/api/admin/requests?status=&page=&size=` | admin |
| PUT `/api/admin/requests/{id}/approve`, `/reject` (remark required), `/fulfill` | admin |
| GET `/api/admin/donors`, PUT `/api/admin/donors/{id}/activate`, `/deactivate` | admin |

## Security design
- BCrypt password hashing; HttpOnly, SameSite=Lax session cookie; CSRF token on every state-changing call.
- Deny-by-default authorization; role is assigned by the server only (a `role` field in a request body is ignored).
- Requesters can only read or cancel their own requests; other people's requests return 404.
- Public search returns only name, blood group, city and availability, and only for active donors who consented.
- Login throttling (5 failures per email → 15-minute lock), session id rotation on login, Content-Security-Policy.
- Approval, history row and notifications run in one database transaction.

## Demo script
1. Register a member, then complete the donor profile (tick the consent box).
2. Register a second member in the same city with a different blood group and submit a request.
3. Log in at `admin-login.html`, approve the request (add a remark).
4. Back as the requester, see the status timeline and notification; as the matching donor, see the donor alert.

## Known limits (future work)
Email/SMS delivery, password reset, donor-to-requester contact consent flow beyond the approved alert,
blood-group compatibility matching (currently exact match), and a persistent login-throttle store.
Use only fictional data in demos. LifeLink does not verify donor medical eligibility.

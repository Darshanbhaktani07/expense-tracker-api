# Expense Tracker API — Spring Boot + Docker + AWS CI/CD

A REST API for tracking personal expenses, built to demonstrate a real backend-to-cloud
delivery pipeline: **Java/Spring Boot → Docker → GitHub Actions → Amazon ECR → EC2**,
inside a properly configured VPC with least-privilege IAM.

This isn't just a CRUD demo — it's meant to show the *whole path* code takes from a
laptop to a running cloud service, which is what a DevOps/backend internship actually
wants to see.

---

## What it does

A CRUD API for expenses with categorization, date-range filtering, and a
category-wise spending summary.

| Method | Endpoint                              | Description                          |
|--------|----------------------------------------|---------------------------------------|
| POST   | `/api/v1/expenses`                    | Create an expense                     |
| GET    | `/api/v1/expenses`                    | List all expenses                     |
| GET    | `/api/v1/expenses/{id}`               | Get one expense                       |
| PUT    | `/api/v1/expenses/{id}`               | Update an expense                     |
| DELETE | `/api/v1/expenses/{id}`               | Delete an expense                     |
| GET    | `/api/v1/expenses/category/{category}`| Filter by category (e.g. `FOOD`)      |
| GET    | `/api/v1/expenses/range?start=&end=`  | Filter by date range (ISO dates)      |
| GET    | `/api/v1/expenses/summary`            | Total spent & count, grouped by category |
| GET    | `/actuator/health`                    | Health check (used by Docker/EC2/monitoring) |

Categories: `FOOD, TRAVEL, UTILITIES, ENTERTAINMENT, HEALTH, EDUCATION, RENT, OTHER`

### Example request
```bash
curl -X POST http://localhost:8080/api/v1/expenses \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Groceries",
    "amount": 45.50,
    "category": "FOOD",
    "expenseDate": "2026-08-20",
    "notes": "Weekly shopping"
  }'
```

---

## Architecture

```
 Developer                GitHub                    AWS
 ─────────      push      ──────────      CI/CD      ─────────────────────────
 git commit  ─────────►   main branch  ──────────►   GitHub Actions runner
                                                        │
                                                        ├─ 1. mvn test (build gate)
                                                        ├─ 2. mvn package → jar
                                                        ├─ 3. docker build (multi-stage)
                                                        └─ 4. docker push ──► Amazon ECR
                                                                                │
                                                                                ▼
                                              EC2 instance (private/public subnet, VPC)
                                              ├─ docker pull latest image
                                              ├─ docker run (env vars: DB_HOST, etc.)
                                              └─ connects to MySQL (RDS or same VPC)

                                              IAM: scoped roles/users for ECR push + EC2 pull
                                              CloudWatch: container + instance metrics
```

**Why this shape, and what it's meant to demonstrate:**
- **Multi-stage Dockerfile** — build stage compiles with Maven, runtime stage ships only
  a slim JRE + the jar. Smaller image, faster pulls, no build tooling in production.
- **Spring profiles (`dev` / `prod`)** — `dev` uses in-memory H2 so anyone can run it
  with zero setup; `prod` uses MySQL with all connection details injected via
  environment variables, never hardcoded. This is the actual pattern used in real
  deployments — config lives in the environment, not the code.
- **GitHub Actions split into two jobs** — `build-and-test` always runs (including on
  pull requests); `push-to-ecr` only runs after a merge to `main`. Untested code can
  never become a deployable image.
- **Least-privilege IAM** — the GitHub Actions AWS user only has permission to push to
  *this one* ECR repository, not full AWS access (see `deploy/iam-policy-github-actions.json`).
- **Health checks** — Spring Actuator's `/actuator/health` is wired into the Docker
  `HEALTHCHECK` instruction, so both Docker and any AWS load balancer/monitoring can
  tell if the app is actually healthy, not just "the process is running."

---

## Running locally

### Option A — quickest (H2, no DB setup)
```bash
mvn spring-boot:run
```
API comes up on `http://localhost:8080`. H2 console at `/h2-console`.

### Option B — full stack with real MySQL (mirrors production)
```bash
docker compose up --build
```
This builds the image and runs it alongside a real MySQL container — the same
`prod` code path that runs on EC2, testable entirely on your laptop.

### Running tests
```bash
mvn test
```

---

## Deploying to AWS

1. **Create the ECR repository**
   ```bash
   aws ecr create-repository --repository-name expense-tracker-api --region ap-south-1
   ```

2. **Set up IAM**
   Create an IAM user/role for GitHub Actions using the least-privilege policy in
   `deploy/iam-policy-github-actions.json` (replace `ACCOUNT_ID`). Add its access
   key/secret as GitHub repo secrets: `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`.

3. **Launch an EC2 instance** inside a VPC (reuse a public subnet + security group
   allowing inbound 8080/22, or put it behind an ALB in a private subnet if you want
   to go further). Then bootstrap it:
   ```bash
   ./deploy/ec2-setup.sh
   ```

4. **Push to `main`** — GitHub Actions builds, tests, and pushes the image to ECR
   automatically.

5. **Deploy on the EC2 host** (manually first time, or uncomment the SSH deploy step
   in `.github/workflows/ci-cd.yml` to automate it):
   ```bash
   export ECR_REGISTRY=<account_id>.dkr.ecr.ap-south-1.amazonaws.com
   export DB_HOST=<your-rds-or-mysql-host>
   export DB_USERNAME=expense_user
   export DB_PASSWORD=<your-password>
   ./deploy/run-container.sh
   ```

6. **Monitoring** — the app exposes `/actuator/health` and `/actuator/metrics`; point
   CloudWatch Agent or a container insights setup at the EC2 host to track CPU/memory,
   and optionally scrape `/actuator/metrics` for app-level numbers.

---

## Tech stack

Java 25 · Spring Boot 3.3 (Web, Data JPA, Validation, Actuator) · MySQL 8 / H2 ·
Maven · Docker (multi-stage build) · GitHub Actions · Amazon ECR · EC2 · IAM

---

## Project structure
```
expense-tracker-api/
├── src/main/java/com/darshan/expensetracker/
│   ├── controller/       REST endpoints
│   ├── service/          Business logic
│   ├── repository/       Spring Data JPA repositories
│   ├── model/             JPA entities + enums
│   ├── dto/               Request/response objects (never expose entities directly)
│   ├── exception/         Custom exceptions + global handler
│   └── ExpenseTrackerApplication.java
├── src/main/resources/
│   ├── application.properties          Shared config
│   ├── application-dev.properties      H2, local dev
│   ├── application-prod.properties     MySQL, env-var driven
│   └── schema-mysql.sql                Prod DB schema
├── src/test/java/...                   Unit tests (Mockito)
├── .github/workflows/ci-cd.yml         CI/CD pipeline
├── deploy/
│   ├── ec2-setup.sh                    Bootstrap EC2 host
│   ├── run-container.sh                Pull latest image & run
│   └── iam-policy-github-actions.json  Least-privilege IAM policy
├── Dockerfile                          Multi-stage build
├── docker-compose.yml                  Local API + MySQL stack
└── pom.xml
```

---

## Resume line

> Built and deployed a Spring Boot microservice with an automated CI/CD pipeline
> (GitHub Actions → ECR → EC2), containerized with a multi-stage Docker build,
> environment-driven configuration for dev/prod, least-privilege IAM, and
> Actuator-based health monitoring.

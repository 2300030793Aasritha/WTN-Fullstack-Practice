#!/usr/bin/env bash
set -e

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

echo "============================================================"
echo "  University Placement Management System - Setup & Launcher"
echo "============================================================"
echo ""

# 1. Prompt safely for MySQL credentials (not echoed)
read -r -p "MySQL username [root]: " DB_USERNAME
DB_USERNAME="${DB_USERNAME:-root}"

if [ -z "${DB_PASSWORD:-}" ]; then
  read -r -s -p "MySQL password for '$DB_USERNAME': " DB_PASSWORD
  echo ""
fi

export DB_USERNAME
export DB_PASSWORD
export DB_URL="${DB_URL:-jdbc:mysql://localhost:3306/university_placement_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}"

# 2. Verify MySQL connection
echo "[1/5] Checking MySQL connection..."
if ! MYSQL_PWD="$DB_PASSWORD" mysql -u "$DB_USERNAME" -e "SELECT 1;" >/dev/null 2>&1; then
  echo "ERROR: Could not connect to MySQL as '$DB_USERNAME' with that password."
  echo "       Please verify MySQL is running and try again."
  exit 1
fi
echo "      MySQL connection successful."

# 3. Load schema and seed data
echo "[2/5] Initializing database schema and demo data..."
MYSQL_PWD="$DB_PASSWORD" mysql -u "$DB_USERNAME" < "$ROOT_DIR/database/schema.sql"
MYSQL_PWD="$DB_PASSWORD" mysql -u "$DB_USERNAME" < "$ROOT_DIR/database/seed.sql"
echo "      Database 'university_placement_db' ready (14 tables seeded)."

# 4. Stop any previous instances cleanly
"$ROOT_DIR/scripts/stop-all-mac.sh" >/dev/null 2>&1 || true

# 5. Start all 7 microservices + frontend
echo "[3/5] Starting all 7 microservices and frontend..."
"$ROOT_DIR/scripts/start-all-mac.sh"

# 6. Wait for health checks
echo "[4/5] Waiting for all 7 microservices to report UP..."
PORTS=(8081 8082 8083 8084 8085 8086 8087)
NAMES=(auth-service student-service company-service placement-service eligibility-service application-service notification-service)

for i in "${!PORTS[@]}"; do
  port="${PORTS[$i]}"
  name="${NAMES[$i]}"
  printf "      Checking %-22s (port %s)... " "$name" "$port"
  ok=0
  for attempt in $(seq 1 30); do
    if curl -sf "http://localhost:${port}/api/$(echo "$name" | sed 's/auth-service/auth/;s/student-service/students/;s/company-service/companies/;s/placement-service/drives/;s/eligibility-service/eligibility/;s/application-service/applications/;s/notification-service/notifications/')/health" >/dev/null 2>&1; then
      ok=1
      break
    fi
    sleep 1
  done
  if [ "$ok" -eq 1 ]; then
    echo "UP"
  else
    echo "FAILED (see logs/${name}.log)"
  fi
done

echo "[5/5] Opening http://localhost:5500 in your browser..."
if command -v open >/dev/null 2>&1; then
  open "http://localhost:5500"
fi

echo ""
echo "============================================================"
echo "  Portal Running:  http://localhost:5500"
echo "  Demo Password:   Password@123"
echo "  Officer Login:   officer@university.edu"
echo "  Student Login:   ananya.iyer@university.edu"
echo "  Recruiter Login: recruiter.amazon@company.com"
echo "  Stop All:        ./scripts/stop-all-mac.sh"
echo "============================================================"

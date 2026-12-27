#!/usr/bin/env bash
set -e

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
LOG_DIR="$ROOT_DIR/logs"
mkdir -p "$LOG_DIR"

export DB_URL="${DB_URL:-jdbc:mysql://localhost:3306/university_placement_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}"
export DB_USERNAME="${DB_USERNAME:-root}"
export DB_PASSWORD="${DB_PASSWORD:-root}"

SERVICES=(
  "auth-service:8081"
  "student-service:8082"
  "company-service:8083"
  "placement-service:8084"
  "eligibility-service:8085"
  "application-service:8086"
  "notification-service:8087"
)

JAVA_BIN="$(command -v java 2>/dev/null || true)"
if ! "$JAVA_BIN" -version >/dev/null 2>&1; then
  if [ -x /opt/homebrew/opt/openjdk/bin/java ]; then
    JAVA_BIN="/opt/homebrew/opt/openjdk/bin/java"
  elif [ -x /usr/local/opt/openjdk/bin/java ]; then
    JAVA_BIN="/usr/local/opt/openjdk/bin/java"
  else
    echo "Java 17+ not found! Install OpenJDK or add it to PATH."
    exit 1
  fi
fi

echo "Starting all 7 microservices using $JAVA_BIN..."
for entry in "${SERVICES[@]}"; do
  svc="${entry%%:*}"
  port="${entry##*:}"
  jar=$(ls "$ROOT_DIR/$svc/target/"*.jar 2>/dev/null | grep -v 'original' | head -n 1 || true)
  if [ -n "$jar" ]; then
    nohup "$JAVA_BIN" -jar "$jar" > "$LOG_DIR/$svc.log" 2>&1 &
    echo $! > "$LOG_DIR/$svc.pid"
    echo "  Started $svc (port $port) PID $(cat "$LOG_DIR/$svc.pid")"
  else
    echo "  JAR missing for $svc — run 'mvn clean package -DskipTests' first!"
    exit 1
  fi
done

echo "Starting frontend on http://localhost:5500 ..."
nohup python3 -m http.server 5500 --directory "$ROOT_DIR/frontend" > "$LOG_DIR/frontend.log" 2>&1 &
echo $! > "$LOG_DIR/frontend.pid"

echo ""
echo "All services launched! Logs are in $LOG_DIR"
echo "Frontend Portal: http://localhost:5500"

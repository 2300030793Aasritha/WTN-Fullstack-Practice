@echo off
setlocal
set ROOT=%~dp0..
if "%DB_USERNAME%"=="" set DB_USERNAME=root
if "%DB_PASSWORD%"=="" set DB_PASSWORD=root

echo Starting all 7 microservices...
for %%S in (auth-service student-service company-service placement-service eligibility-service application-service notification-service) do (
    start "%%S" cmd /k "cd /d %ROOT% && mvn -pl %%S spring-boot:run"
)

echo Starting Frontend on http://localhost:5500 ...
start "Frontend Portal" cmd /k "cd /d %ROOT% && python -m http.server 5500 --directory frontend"
echo All services starting in separate windows!

@echo off
chcp 65001 >nul
REM 启动 Resource Manager
REM 用法: start_rm.bat <RMName>
REM 例如: start_rm.bat RMFlights

if "%1"=="" (
    echo 用法: start_rm.bat ^<RMName^>
    echo 可用的 RM: RMFlights, RMRooms, RMCars, RMCustomers
    exit /b 1
)

echo 启动 Resource Manager: %1...
java -cp bin -Djava.security.policy=security-policy -DrmiPort=8080 -DrmiName=%1 transaction.ResourceManagerImpl


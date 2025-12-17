@echo off
chcp 65001 >nul
REM 运行测试客户端

echo 运行测试客户端...
java -cp bin transaction.Client
pause


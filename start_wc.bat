@echo off
chcp 65001 >nul
REM 启动 Workflow Controller

echo 启动 Workflow Controller...
java -cp bin -Djava.security.policy=security-policy transaction.WorkflowControllerImpl


@echo off
chcp 65001 >nul
REM 启动 Transaction Manager

echo 启动 Transaction Manager...
java -cp bin -Djava.security.policy=security-policy -DrmiPort=8080 transaction.TransactionManagerImpl


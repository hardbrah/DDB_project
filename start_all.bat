@echo off
chcp 65001 >nul
REM 启动所有组件

echo ====================================
echo DDB 分布式事务系统 - 启动所有组件
echo ====================================
echo.
echo 请按照以下顺序在不同的命令行窗口中启动：
echo.
echo 1. start_tm.bat         (启动 Transaction Manager)
echo 2. start_rm.bat RMFlights    (启动航班 RM)
echo 3. start_rm.bat RMRooms      (启动酒店 RM)
echo 4. start_rm.bat RMCars       (启动租车 RM)
echo 5. start_rm.bat RMCustomers  (启动客户 RM)
echo 6. start_wc.bat         (启动 Workflow Controller)
echo 7. start_client.bat     (运行测试客户端)
echo.
echo ====================================
echo.
echo 提示：
echo - 每个组件需要在独立的命令行窗口中运行
echo - 等待每个组件完全启动后再启动下一个
echo - 观察每个窗口的输出以确认启动成功
echo.
pause


@echo off
chcp 65001 >nul
setlocal
REM DDB Project - 编译脚本

echo ====================================
echo DDB 分布式事务系统 - 编译
echo ====================================

REM 创建 bin 目录
if not exist bin mkdir bin

where javac >nul 2>nul
if errorlevel 1 (
    echo 未找到 javac，请先安装 JDK 并配置 JAVA_HOME 和 PATH。
    echo 例如：setx JAVA_HOME "C:\Program Files\Java\jdk-17"
    echo        setx PATH "%%JAVA_HOME%%\bin;%%PATH%%"
    pause
    exit /b 1
)

echo.
echo [1/2] 编译 Java 源文件...
javac -encoding UTF-8 -d bin -sourcepath src src\lockmgr\*.java src\transaction\*.java
if errorlevel 1 (
    echo 编译失败！
    pause
    exit /b 1
)

echo.
echo [2/2] 检查编译结果...
echo 注意：现代 JDK (8+) 使用动态 RMI stub，无需 rmic 工具
if not exist bin\transaction\*.class (
    echo 编译的类文件未找到！
    pause
    exit /b 1
)

echo.
echo ====================================
echo 编译成功！
echo ====================================
pause


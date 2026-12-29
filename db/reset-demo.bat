@echo off
chcp 936 >nul
cd /d "%~dp0"
if exist "%~dp0..\local.env.bat" call "%~dp0..\local.env.bat"
set "MYSQL=%MYSQL_HOME%\bin\mysql.exe"
if not exist "%MYSQL%" set "MYSQL=mysql"
set "PWD=%MYSQL_PASSWORD%"
if "%PWD%"=="" set /p PWD=请输入 MySQL root 密码: 
echo 正在重置演示数据（仅清空业务数据并重新写入演示数据，不影响表结构与管理员账号）...
"%MYSQL%" -uroot -p%PWD% --default-character-set=utf8mb4 < demo.sql
if errorlevel 1 goto :fail
echo 演示数据已重置！今日订单 9 笔（8 笔已支付合计 805.00 元 + 1 笔待支付）、排片 32 场、订单 106 笔、热门影片 8 部（含高清海报）。
echo.
pause
exit /b 0

:fail
echo [失败] 请检查 MySQL80 服务与 root 密码（当前脚本 PWD=%PWD%）
echo.
pause
exit /b 1

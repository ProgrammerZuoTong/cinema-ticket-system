@echo off
chcp 936 >nul
cd /d "%~dp0"
if exist "%~dp0..\local.env.bat" call "%~dp0..\local.env.bat"
set "MYSQL=%MYSQL_HOME%\bin\mysql.exe"
if not exist "%MYSQL%" set "MYSQL=mysql"
set "PWD=%MYSQL_PASSWORD%"
if "%PWD%"=="" set /p PWD=请输入 MySQL root 密码: 
if not exist "%MYSQL%" goto :nomysql
echo [1/2] 执行 init.sql（建库建表 + 管理员账号 + 电影分类）...
"%MYSQL%" -uroot -p%PWD% --default-character-set=utf8mb4 < init.sql
if errorlevel 1 goto :fail
echo [2/2] 执行 demo.sql（演示数据：用户/电影/影厅/排片/订单/评论）...
"%MYSQL%" -uroot -p%PWD% --default-character-set=utf8mb4 < demo.sql
if errorlevel 1 goto :fail
echo.
echo 数据库初始化完成！数据库名：gy_cinema
echo 演示账号：user1 ~ user5，密码均为 123456；管理员：admin / admin123（含 8 部热门演示影片与高清海报、想看片单与操作日志表）
echo.
pause
exit /b 0

:nomysql
echo [错误] 未找到 MySQL 客户端：%MYSQL%
echo.
pause
exit /b 1

:fail
echo.
echo [失败] 数据库脚本执行失败，请检查 MySQL80 服务是否启动、root 密码是否为 %PWD%
echo 如密码不同：请修改本脚本中的 PWD 以及 springboot/src/main/resources/application.yml 的 password
echo.
pause
exit /b 1

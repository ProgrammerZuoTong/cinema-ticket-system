@echo off
chcp 936 >nul
cd /d "%~dp0..\springboot"
if exist "%~dp0..\local.env.bat" call "%~dp0..\local.env.bat"
if not defined JAVA_HOME set "JAVA_HOME="
set "PATH=%JAVA_HOME%\bin;%PATH%"
title Guangyu-API-8080
echo 正在启动后端 Spring Boot（端口 8080）...
echo 数据库：gy_cinema @ localhost:3306（首次使用请先执行 db\setup-db.bat）
echo.
"%JAVA_HOME%\bin\java.exe" -XX:TieredStopAtLevel=1 -XX:+UseSerialGC -Dfile.encoding=UTF-8 -jar "target\gy-cinema-server.jar"
echo.
echo 后端进程已退出（如为异常退出，请查看上方报错信息）。
pause

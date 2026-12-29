@echo off
chcp 936 >nul
setlocal
cd /d "%~dp0"

if exist "%~dp0local.env.bat" call "%~dp0local.env.bat"
if defined JAVA_HOME (set "JAVA_EXE=%JAVA_HOME%\bin\java.exe") else (set "JAVA_EXE=java")
set "JAR=%~dp0springboot\target\gy-cinema-server.jar"

echo ============================================================
echo   光屿电影 - 一键启动
echo   前台：http://localhost:5173    后台：http://localhost:5173/admin
echo   后端：http://localhost:8080    接口文档：http://localhost:8080/doc.html
echo   账号：user1 / 123456           管理员：admin / admin123
echo ============================================================
echo.

if not exist "%JAVA_EXE%" goto :nojava
if not exist "%JAR%" goto :nojar
where node >nul 2>nul
if errorlevel 1 goto :nonode
where curl >nul 2>nul
if errorlevel 1 goto :nocurl

echo [1/3] 清理旧的 8080 / 5173 端口占用...
call "%~dp0stop-port.bat"

echo [2/3] 启动后端（新窗口，端口 8080）...
start "Guangyu-API-8080" cmd /k call "%~dp0scripts\run-api.bat"

echo [3/3] 启动前端（新窗口，端口 5173）...
start "Guangyu-Web-5173" cmd /k call "%~dp0scripts\run-web.bat"

echo 正在等待服务就绪（通常 3~4 秒，就绪后立即打开浏览器）...
set "API_OK="
set "WEB_OK="
for /l %%i in (1,1,45) do (
  if not defined API_OK (
    for /f %%c in ('curl -s -o nul -m 1 -w "%%{http_code}" http://localhost:8080/api/gy/v1/movies/home 2^>nul') do if "%%c"=="200" set "API_OK=1"
  )
  if not defined WEB_OK (
    for /f %%c in ('curl -s -o nul -m 1 -w "%%{http_code}" http://localhost:5173/ 2^>nul') do if "%%c"=="200" set "WEB_OK=1"
  )
  if defined API_OK if defined WEB_OK goto :ready
  ping -n 2 127.0.0.1 >nul
)
echo [提示] 等待超时：服务可能仍在启动，请稍等几秒后手动刷新页面。
goto :open
:ready
echo 服务已就绪。
:open
start "" "http://localhost:5173"
echo.
echo 已在浏览器打开 http://localhost:5173
echo 若浏览器仍显示旧页面，请按 Ctrl+F5 强制刷新（首次会自动清理旧缓存）。
echo 停止服务：双击 stop.bat，或直接关闭两个黑色窗口。
echo.
pause
exit /b 0

:nojava
echo [错误] 未找到 JDK 21：%JAVA_EXE%
echo 请安装 JDK 21 并设置 JAVA_HOME（或复制 local.env.bat.example 为 local.env.bat）
echo.
pause
exit /b 1

:nojar
echo [错误] 未找到后端 jar：%JAR%
echo 请先打包后端，或确认 springboot\target\gy-cinema-server.jar 存在
echo.
pause
exit /b 1

:nonode
echo [错误] 未找到 Node.js，请安装 Node.js 18+ 并加入 PATH
echo.
pause
exit /b 1

:nocurl
echo [错误] 未找到系统自带 curl（C:\Windows\System32\curl.exe），无法自动检测服务是否就绪。
echo 可自行确认两个服务窗口启动后打开 http://localhost:5173
echo.
pause
exit /b 1

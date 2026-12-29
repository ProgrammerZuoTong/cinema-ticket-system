@echo off
chcp 936 >nul
echo 正在停止占用 8080 / 5173 端口的进程...
call "%~dp0stop-port.bat"
echo 已释放 8080 / 5173 端口。
echo （如仍有两个黑色服务窗口，直接关闭即可）
echo.
pause

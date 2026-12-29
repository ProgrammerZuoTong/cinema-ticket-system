@echo off
chcp 936 >nul
cd /d "%~dp0..\vue"
title Guangyu-Web-5173
echo 正在启动前端 Vite 开发服务器（端口 5173）...
if not exist "node_modules\vite\bin\vite.js" (
  echo [提示] 未检测到前端依赖，正在首次安装...
  call npm install --registry=https://registry.npmmirror.com
)
echo.
node "node_modules\vite\bin\vite.js"
echo.
echo 前端进程已退出。
pause

@echo off
rem 启动带窗口的 Android 模拟器（Mandu / Pixel 6 / Android 14）
rem 直接双击本文件即可；首次启动约 30-60 秒
setlocal
set ANDROID_SDK_ROOT=E:\learn\.tools\android-sdk
set ANDROID_HOME=E:\learn\.tools\android-sdk
set ANDROID_AVD_HOME=E:\learn\.tools\avd
set ANDROID_USER_HOME=E:\learn\.tools\android-user
set ANDROID_EMULATOR_HOME=E:\learn\.tools\android-user
set PATH=E:\learn\.tools\android-sdk\platform-tools;%PATH%

start "Mandu Emulator" "E:\learn\.tools\android-sdk\emulator\emulator.exe" -avd mandu -gpu auto -no-boot-anim
endlocal

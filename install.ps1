# 构建并安装到手机（PowerShell）
# 用法：.\install.ps1                  -> 构建并装 debug 包
#       .\install.ps1 -Release         -> 构建并装 release 包
#       .\install.ps1 -SkipBuild       -> 跳过构建，直接装现有 APK
#       .\install.ps1 -Release -Start  -> 装完自动启动 App
#       .\install.ps1 -Release -Start -Smoke -> 启动后检查 logcat 是否有崩溃
#
# 说明：华为/HarmonyOS 对 adb install 常弹「是否安装」确认框。
# 这里优先用「push + pm install」的 shell 安装方式，通常不弹框；
# 失败时回退 adb install，并在安装期间自动点掉确认按钮。
param(
    [switch]$Release,
    [switch]$Start,
    [switch]$Smoke,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$env:JAVA_HOME = 'E:\learn\.tools\jdk17'
$env:ANDROID_HOME = 'E:\learn\.tools\android-sdk'
$env:GRADLE_USER_HOME = 'E:\learn\.tools\gradle-home'
$gradle = 'E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat'
$adb = 'E:\learn\.tools\android-sdk\platform-tools\adb.exe'
$project = 'E:\learn\ManDu'

Set-Location $project
$apk = if ($Release) {
    Join-Path $project 'app\build\outputs\apk\release\app-release.apk'
} else {
    Join-Path $project 'app\build\outputs\apk\debug\app-debug.apk'
}

if (-not $SkipBuild) {
    $task = if ($Release) { 'assembleRelease' } else { 'assembleDebug' }
    & $gradle --console=plain $task
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed" }
}

$devices = & $adb devices | Select-String 'device$'
if (-not $devices) {
    Write-Host "未检测到设备：请开启 USB 调试并在手机上允许本机调试。" -ForegroundColor Yellow
    exit 1
}

# 自动点掉安装确认框（华为等机型可能出现）
function Accept-InstallDialogs([int]$seconds = 20) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        & $adb shell uiautomator dump /sdcard/ui.xml 2>$null | Out-Null
        $xml = (& $adb shell cat /sdcard/ui.xml 2>$null) -join "`n"
        if ($xml -match 'text="(安装|继续安装|允许|确定)"') {
            $m = [regex]::Match($xml, 'text="(安装|继续安装|允许|确定)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
            if ($m.Success) {
                $x = ([int]$m.Groups[2].Value + [int]$m.Groups[4].Value) / 2
                $y = ([int]$m.Groups[3].Value + [int]$m.Groups[5].Value) / 2
                Write-Host "自动确认安装：$($m.Groups[1].Value) ($x,$y)" -ForegroundColor Yellow
                & $adb shell input tap $x $y 2>$null | Out-Null
            }
        }
        Start-Sleep -Milliseconds 700
    }
}

# 优先 shell 安装（一般无确认框）
& $adb push $apk /data/local/tmp/mandu-install.apk | Out-Null
$pmResult = (& $adb shell pm install -r -g /data/local/tmp/mandu-install.apk 2>&1) -join "`n"
& $adb shell rm -f /data/local/tmp/mandu-install.apk 2>$null | Out-Null
$ok = ($LASTEXITCODE -eq 0) -and ($pmResult -notmatch 'Failure')
if (-not $ok) {
    Write-Host "pm install 未成功，回退 adb install（将自动确认弹窗）" -ForegroundColor Yellow
    $job = Start-Job -ScriptBlock {
        param($adb, $apk)
        & $adb install -r --no-streaming $apk 2>&1
    } -ArgumentList $adb, $apk
    Accept-InstallDialogs -seconds 40
    $installOut = Receive-Job -Job $job -Wait
    Remove-Job -Job $job -Force
    if ($installOut -match 'Failure|Error') { throw "安装失败：$installOut" }
}

if ($Start) {
    & $adb shell am start -n com.linxi.mandu/.MainActivity
}

if ($Smoke) {
    Start-Sleep -Seconds 6
    $resumed = & $adb shell dumpsys activity activities | Select-String 'mResumedActivity' | Select-Object -First 1
    Write-Host "前台 Activity: $resumed"
    $crashes = & $adb logcat -d -t 300 -s AndroidRuntime:E 2>$null | Select-String 'FATAL EXCEPTION'
    if ($crashes) {
        Write-Host "检测到崩溃：" -ForegroundColor Red
        $crashes | Select-Object -First 5
    } else {
        Write-Host "冒烟检查：未发现 FATAL EXCEPTION" -ForegroundColor Green
    }
}

Write-Host "安装完成：$apk" -ForegroundColor Green

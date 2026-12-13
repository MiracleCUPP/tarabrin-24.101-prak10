@echo off
cd /d "%~dp0"
set "D=%USERPROFILE%\.gradle\pz-bootstrap"
if not exist "%D%\gradle-8.9\bin\gradle.bat" (
 powershell -NoProfile -Command "$ErrorActionPreference='Stop'; New-Item -ItemType Directory -Force '%D%' | Out-Null; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' -OutFile '%D%\gradle.zip'; Expand-Archive '%D%\gradle.zip' '%D%' -Force"
 if errorlevel 1 exit /b 1
)
call "%D%\gradle-8.9\bin\gradle.bat" %*

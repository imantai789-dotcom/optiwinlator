@echo off
set APP_HOME=%~dp0
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set DIST_HOME=%GRADLE_USER_HOME%\wrapper\dists\gradle-8.10.2-bin
set GRADLE_HOME=%DIST_HOME%\gradle-8.10.2
if not exist "%GRADLE_HOME%\bin\gradle.bat" (
    powershell -NoProfile -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-8.10.2-bin.zip' -OutFile '%DIST_HOME%\gradle.zip'"
    powershell -NoProfile -Command "Expand-Archive -Force '%DIST_HOME%\gradle.zip' '%DIST_HOME%'"
)
"%GRADLE_HOME%\bin\gradle.bat" -p "%APP_HOME%" %*

@echo off
setlocal
set "WRAPPER_JAR=%~dp0gradle\wrapper\gradle-wrapper.jar"
set "WRAPPER_HASH=2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046"
if exist "%WRAPPER_JAR%" goto verify
set "WRAPPER_TMP=%WRAPPER_JAR%.%RANDOM%.%RANDOM%.tmp"
curl.exe --fail --silent --show-error --location --proto "=https" --output "%WRAPPER_TMP%" https://raw.githubusercontent.com/gradle/gradle/v8.11.1/gradle/wrapper/gradle-wrapper.jar
if errorlevel 1 goto fail
powershell.exe -NoProfile -Command "if ((Get-FileHash -LiteralPath $env:WRAPPER_TMP -Algorithm SHA256).Hash -ne $env:WRAPPER_HASH) { exit 1 }"
if errorlevel 1 goto fail
move /Y "%WRAPPER_TMP%" "%WRAPPER_JAR%" >nul
if errorlevel 1 goto fail

:verify
powershell.exe -NoProfile -Command "if ((Get-FileHash -LiteralPath $env:WRAPPER_JAR -Algorithm SHA256).Hash -ne $env:WRAPPER_HASH) { Write-Error 'Gradle wrapper checksum mismatch'; exit 1 }"
if errorlevel 1 exit /b 1
set "JAVA_EXE=java.exe"
if defined JAVA_HOME set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%

:fail
if exist "%WRAPPER_TMP%" del "%WRAPPER_TMP%"
echo Could not retrieve or verify the pinned Gradle wrapper. 1>&2
exit /b 1

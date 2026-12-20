@echo off
setlocal
cd /d "%~dp0"
if not exist "target\VertexRemover.jar" (
    echo Build the project first with mvn clean package.
    pause
    exit /b 1
)
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" (
    start "" "%JAVA_HOME%\bin\javaw.exe" -jar "target\VertexRemover.jar"
    exit /b 0
)
for %%J in (javaw.exe) do if not "%%~$PATH:J"=="" (
    start "" "%%~$PATH:J" -jar "target\VertexRemover.jar"
    exit /b 0
)
for /d %%I in ("D:\IntelliJ IDEA *" "%ProgramFiles%\JetBrains\IntelliJ IDEA *" "%LOCALAPPDATA%\Programs\IntelliJ IDEA *") do (
    if exist "%%~fI\jbr\bin\javaw.exe" (
        start "" "%%~fI\jbr\bin\javaw.exe" -jar "target\VertexRemover.jar"
        exit /b 0
    )
)
echo Java 17 or newer is required. Set JAVA_HOME or run Main in IntelliJ IDEA.
pause
exit /b 1

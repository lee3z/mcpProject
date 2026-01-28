@echo off
REM MCP Server for Oracle 12c - Windows 배치 파일

echo.
echo ==========================================
echo MCP Server for Oracle 12c
echo ==========================================
echo.

REM Java 버전 확인
java -version

echo.
echo Maven 빌드를 시작합니다...
echo.

call mvn clean package -DskipTests

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo 빌드 실패!
    pause
    exit /b 1
)

echo.
echo ==========================================
echo 빌드 완료!
echo ==========================================
echo.
echo 서버를 시작합니다...
echo.

cd /d "%~dp0"
java -jar target\oracle-mcp-server-1.0.0-jar-with-dependencies.jar

pause

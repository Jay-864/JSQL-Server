@echo off
REM Simple build script for JSQL Server (no Gradle required)

echo Building JSQL Server...

REM Create build directory
if not exist build\classes mkdir build\classes

REM Compile Java files
echo Compiling Java sources...
javac -d build\classes -sourcepath src src\engine\*.java src\model\*.java src\parser\*.java src\server\*.java src\storage\*.java src\Main.java

if %ERRORLEVEL% EQU 0 (
    echo Build successful!
    echo.
    echo To run the demo:
    echo   java -cp build\classes Main
    echo.
    echo To run the CLI:
    echo   java -cp build\classes Main --cli
) else (
    echo Build failed!
    exit /b 1
)
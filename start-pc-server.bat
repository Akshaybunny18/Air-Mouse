@echo off   

set "BASE_DIR=%~dp0"
set "SERVER_DIR=%BASE_DIR%PCServer"
set "JAR_FILE=%SERVER_DIR%\gson-2.10.1.jar"
set "CLASS_FILE=%SERVER_DIR%\pcserver\ServerMain.class"

if not exist "%SERVER_DIR%\ServerMain.java" (
    echo [ERROR] ServerMain.java not found in PCServer folder.
    echo Expected path: %SERVER_DIR%\ServerMain.java
    pause
    exit /b 1
)

if not exist "%JAR_FILE%" (
    echo [ERROR] gson-2.10.1.jar not found in PCServer folder.
    echo Download gson-2.10.1.jar and place it here:
    echo %JAR_FILE%
    pause
    exit /b 1
)

pushd "%SERVER_DIR%"

if not exist "%CLASS_FILE%" (
    echo [INFO] Compiling server...
    javac -cp ".;gson-2.10.1.jar" -d . ServerMain.java
    if errorlevel 1 (
        echo [ERROR] Compilation failed.
        popd
        pause
        exit /b 1
    )
)

echo [INFO] Starting Air Mouse Remote PC Server on port 8080...
echo [INFO] Keep this window open while using the mobile app.
java -cp ".;gson-2.10.1.jar" pcserver.ServerMain

popd
endlocal
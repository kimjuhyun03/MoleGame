@echo off
cd /d "%~dp0"
powershell -NoProfile -Command "$ErrorActionPreference='Stop'; $base='https://raw.githubusercontent.com/gradle/gradle/v8.11.1/'; Invoke-WebRequest -UseBasicParsing ($base+'gradle/wrapper/gradle-wrapper.jar') -OutFile 'gradle/wrapper/gradle-wrapper.jar'; Invoke-WebRequest -UseBasicParsing ($base+'gradlew') -OutFile 'gradlew'; Invoke-WebRequest -UseBasicParsing ($base+'gradlew.bat') -OutFile 'gradlew.bat'"
if errorlevel 1 (
    echo Download failed. Check your internet connection.
    exit /b 1
)
echo Gradle wrapper is ready. Open this folder in Android Studio.

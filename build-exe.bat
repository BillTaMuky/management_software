@echo off
rem ============================================================================
rem  PM System: збирає папку PMSystem\ з PMSystem.exe у корені проєкту.
rem  Java і PostgreSQL вбудовано, встановлювати нічого не потрібно.
rem  Для збирання потрібен JDK 25 (JAVA_HOME або jpackage у PATH) і інтернет при першому запуску Gradle.
rem  Дані попередніх запусків (PMSystem\data: база, файли, журнал) під час перезбирання зберігаються.
rem ============================================================================
chcp 65001 >nul
setlocal EnableExtensions
cd /d "%~dp0"

set APP_NAME=PMSystem
set APP_VERSION=1.0.0
set INPUT=build\jpackage-input
set IMAGE=build\jpackage-image
set KEEP=%APP_NAME%-data-backup

rem ---- jpackage: спершу JAVA_HOME, потім PATH ----
set "JPACKAGE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
if not defined JPACKAGE (
    for /f "delims=" %%J in ('where jpackage 2^>nul') do if not defined JPACKAGE set "JPACKAGE=%%J"
)
if not defined JPACKAGE (
    echo [ПОМИЛКА] Не знайдено jpackage. Встановіть JDK 25 і задайте JAVA_HOME,
    echo           наприклад: set JAVA_HOME=C:\Program Files\Java\jdk-25
    exit /b 1
)

tasklist /fi "imagename eq %APP_NAME%.exe" 2>nul | find /i "%APP_NAME%.exe" >nul
if not errorlevel 1 (
    echo [ПОМИЛКА] %APP_NAME%.exe зараз запущено. Закрийте його вікно й повторіть.
    exit /b 1
)

if exist "%KEEP%" if exist "%APP_NAME%\data" (
    echo [ПОМИЛКА] Є і %KEEP%, і %APP_NAME%\data. Залиште одну з цих папок і повторіть.
    exit /b 1
)

echo === 1/2  Збирання pm-system.jar (Gradle) ===
call gradlew.bat clean bootJar --no-daemon
if errorlevel 1 (
    echo [ПОМИЛКА] Gradle не зібрав проєкт.
    exit /b 1
)

echo.
echo === 2/2  Пакування в %APP_NAME%.exe (jpackage) ===
mkdir "%INPUT%"
copy /y build\libs\pm-system.jar "%INPUT%\" >nul
copy /y packaging\application.properties "%INPUT%\" >nul

"%JPACKAGE%" --type app-image ^
  --name %APP_NAME% ^
  --app-version %APP_VERSION% ^
  --vendor "Lobko O., IA-44" ^
  --description "PM System - software project management" ^
  --icon packaging\pm-system.ico ^
  --input "%INPUT%" ^
  --main-jar pm-system.jar ^
  --win-console ^
  --java-options "-Dapp.desktop=true" ^
  --java-options "-Dspring.profiles.active=desktop" ^
  --java-options "-Dfile.encoding=UTF-8" ^
  --java-options "-Xmx1g" ^
  --dest "%IMAGE%"
if errorlevel 1 (
    echo [ПОМИЛКА] jpackage завершився з помилкою.
    exit /b 1
)

rem ---- замінити стару папку PMSystem, зберігши data ----
if exist "%APP_NAME%\data" move "%APP_NAME%\data" "%KEEP%" >nul
if exist "%APP_NAME%" rmdir /s /q "%APP_NAME%"
move "%IMAGE%\%APP_NAME%" "%APP_NAME%" >nul
if exist "%KEEP%" move "%KEEP%" "%APP_NAME%\data" >nul
copy /y packaging\README.txt "%APP_NAME%\" >nul

echo.
echo Готово: %CD%\%APP_NAME%\%APP_NAME%.exe
echo Папку %APP_NAME% можна скопіювати на інший комп'ютер з Windows разом з даними.
endlocal

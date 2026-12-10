@echo off
setlocal
cd /d "%~dp0"
where javac >nul 2>nul || (echo JDK 17 ou superior nao encontrado. & exit /b 1)
if exist build\classes rmdir /s /q build\classes
mkdir build\classes
javac --release 17 -encoding UTF-8 -d build\classes src\vetcare\*.java src\vetcare\modelo\*.java src\vetcare\dao\*.java src\vetcare\console\*.java
if errorlevel 1 exit /b 1
jar --create --file VetCare.jar --main-class vetcare.Main -C build\classes .
if errorlevel 1 exit /b 1
echo Compilacao concluida: VetCare.jar

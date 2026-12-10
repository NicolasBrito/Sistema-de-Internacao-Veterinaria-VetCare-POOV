@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
if not exist VetCare.jar (echo Execute compilar.bat primeiro. & exit /b 1)
if not exist lib\postgresql-*.jar (echo Coloque o driver postgresql-*.jar na pasta lib. & exit /b 1)
java -Dfile.encoding=UTF-8 -cp "VetCare.jar;lib/*" vetcare.Main

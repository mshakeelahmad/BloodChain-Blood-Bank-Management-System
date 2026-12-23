@echo off
cd /d "%~dp0"
java -jar BloodChain.jar
if errorlevel 1 pause

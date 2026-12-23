@echo off
rem Recompiles BloodChain.jar after you change the source code. Needs a JDK.
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
javac -encoding UTF-8 -d out src\bloodchain\*.java || goto :failed
copy src\schema.sql out\schema.sql >nul
echo Class-Path: lib/mariadb-java-client.jar> out\manifest.txt
jar cfme BloodChain.jar out\manifest.txt bloodchain.App -C out bloodchain -C out schema.sql || goto :failed
rmdir /s /q out
echo Built BloodChain.jar
pause
exit /b 0
:failed
echo Build failed.
pause
exit /b 1

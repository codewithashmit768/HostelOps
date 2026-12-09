@echo off
REM Compile and run HostelOps (Windows).
REM   run.bat            website + Swing warden console
REM   run.bat web        website only
REM   run.bat swing      Swing console only
REM   run.bat --demo     run without MySQL (in-memory data)
cd /d %~dp0
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
if errorlevel 1 (
  del sources.txt
  echo Compilation failed.
  pause
  exit /b 1
)
del sources.txt
java -cp "out;lib/*" com.hostelops.Main %*
pause

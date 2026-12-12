@echo off
rmdir /s /q app\src
xcopy /E /I /Y WaveSync_HiFi79_Clean\* .
echo Cleanly replaced app\src and Gradle configs.

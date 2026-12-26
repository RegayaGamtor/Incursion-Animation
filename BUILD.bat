@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (echo. & echo BUILD GAGAL - kirim tulisan error di atas ke Claude) else (echo. & echo BERHASIL: file jar ada di folder build\libs)
pause

@echo off
cd /d "%~dp0"
where dotnet >nul 2>&1 || (echo Instala .NET 8 SDK & exit /b 1)
dotnet publish RayoBrowser.csproj -c Release -r win-x64 --self-contained true -o publish
if errorlevel 1 exit /b 1
set "NSIS=%ProgramFiles(x86)%\NSIS\makensis.exe"
if not exist "%NSIS%" (echo Instala NSIS desde nsis.sourceforge.io & exit /b 1)
"%NSIS%" setup.nsi
if errorlevel 1 exit /b 1
echo Setup generado: %CD%\RayoBrowser-Setup.exe
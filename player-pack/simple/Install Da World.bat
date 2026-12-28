@echo off
setlocal EnableExtensions DisableDelayedExpansion
title Da World player pack 3.0
rem Copies the files next to this one into your All the Mods 10 game. It downloads nothing and deletes nothing:
rem the old Da World mods go to the folder mods_backup_daworld inside the game.
set "HERE=%~dp0"
set "NEW=projectgargantua-1.0.1.jar"
echo.
echo   === Da World player pack 3.0 ===
echo.
if not exist "%HERE%files\mods\%NEW%" (
  echo   Please extract the whole zip first: right-click it, Extract All.
  echo   Then start this file again from the extracted folder.
  goto end
)
echo   Close Minecraft before you go on.
echo.
set "GAME=%~1"
if defined GAME goto check

set /a COUNT=0
for /d %%D in ("%USERPROFILE%\curseforge\minecraft\Instances\*") do call :look "%%~fD"
if "%COUNT%"=="1" (
  echo   Found your game:
  for /f "tokens=1* delims==" %%A in ('set GAME1') do echo     %%B
  set "ANSWER=Y"
  set /p "ANSWER=  Install into this one? (Y/n) "
) else set "ANSWER=N"
if "%COUNT%"=="1" if /i not "%ANSWER%"=="N" set "GAME=%GAME1%"
if defined GAME goto check
if %COUNT% GTR 1 (
  echo   Found more than one:
  for /f "tokens=1* delims==" %%A in ('set GAME') do echo     %%A: %%B
  set /p "PICK=  Type only the number after GAME, or press Enter to choose a folder yourself: "
)
if defined PICK call set "GAME=%%GAME%PICK%%%"
if defined GAME goto check
echo   In CurseForge, right-click All the Mods 10, choose Open Folder and copy that folder's path.
set /p "GAME=  Paste the path here: "

:check
if not defined GAME goto nogame
set "GAME=%GAME:"=%"
if not exist "%GAME%\mods\" goto nogame
if not exist "%GAME%\config\" goto nogame
set "BACK=%GAME%\mods_backup_daworld"
if not exist "%BACK%\" mkdir "%BACK%"

echo.
echo   Moving the old Da World mods to the backup folder...
set "FAILED="
for %%M in (dwquests dwvault dwnetfix ironstar starhold startouched starwrought stararmory starcharts starlinks stellarores stellarmobs projectgargantua) do (
  for %%F in ("%GAME%\mods\%%M-*.jar") do call :away "%%~fF"
)
if defined FAILED goto open

echo   Copying the new files...
xcopy "%HERE%files\*" "%GAME%\" /E /I /Y /Q >nul
if errorlevel 1 goto open
if not exist "%GAME%\mods\%NEW%" goto open

rem The pack's own title and loading screens go to the backup, so two don't lie on top of each other
set "MENU=%GAME%\config\fancymenu"
for %%F in (title_screen_layout.txt drippy_loading_overlay_layout.txt) do if exist "%MENU%\customization\%%F" (
  if not exist "%BACK%\fancymenu\" mkdir "%BACK%\fancymenu"
  move /Y "%MENU%\customization\%%F" "%BACK%\fancymenu\" >nul
)

echo.
set "MISSING="
call :need "sliceanddice-" "Create Slice and Dice 4.3.4      https://modrinth.com/mod/slice-and-dice"
call :need "puffish_skills-" "Pufferfish's Skills 0.19.2       https://modrinth.com/mod/skills"
call :need "puffish_attributes-" "Pufferfish's Attributes 0.8.4    https://modrinth.com/mod/attributes"
call :need "luckyblock-" "Lucky Block 0.5.0                https://modrinth.com/mod/luckyblock"
if defined MISSING (
  echo.
  echo   The rest is installed. Put the mods above into this folder, then you can join:
  echo     "%GAME%\mods"
) else echo   All set! Start the game and join Da World.
goto end

:look
if not exist "%~1\mods\" exit /b
echo "%~nx1" | findstr /i /c:"All the Mods 10" /c:"ATM10" >nul || exit /b
set /a COUNT+=1
set "GAME%COUNT%=%~1"
exit /b

:away
if /i "%~nx1"=="%NEW%" exit /b
move /Y "%~1" "%BACK%\" >nul 2>nul
if exist "%~1" (set "FAILED=1") else echo     %~nx1
exit /b

:need
if exist "%GAME%\mods\%~1*.jar" exit /b
if not defined MISSING echo   Your game still needs these mods:
set "MISSING=1"
echo     %~2
exit /b

:nogame
echo.
echo   That isn't a game folder: it needs "mods" and "config" in it. Nothing was changed.
goto end

:open
echo.
echo   Some files could not be moved or copied. Is Minecraft still open?
echo   Close it and start this file again. Nothing was deleted.

:end
echo.
pause

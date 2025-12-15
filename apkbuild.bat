@echo off
setlocal EnableDelayedExpansion

if "%~1"=="" (
    echo Usage: %~nx0 ^<apk-file^>
    exit /b 1
)

set "APK_FILE=%~1"

:: adjust paths to local directories
set "BUILD_TOOLS=C:\path\to\android-sdk\build-tools\34.0.0"
set "ANDROID_PLATFORM=C:\path\to\android-sdk\platforms\android-34"

if not exist "%APK_FILE%" (
    echo Error: APK file not found: %APK_FILE%
    exit /b 1
)

if not exist "%BUILD_TOOLS%\zipalign.exe" (
    echo Error: zipalign.exe not found in: %BUILD_TOOLS%
    exit /b 1
)

if not exist "%BUILD_TOOLS%\apksigner.bat" (
    echo Error: apksigner.bat not found in: %BUILD_TOOLS%
    exit /b 1
)

if not exist "%BUILD_TOOLS%\d8.bat" (
    echo Error: d8.bat not found in: %BUILD_TOOLS%
    exit /b 1
)

if not exist "%ANDROID_PLATFORM%\android.jar" (
    echo Error: android.jar not found in: %ANDROID_PLATFORM%
    exit /b 1
)

set "APK_DIR=%~dp1"
set "APK_BASENAME=%~n1"
set "WORK_DIR=%APK_DIR%%APK_BASENAME%"
set "JADX_DIR=%APK_DIR%%APK_BASENAME%-jadx"

if not exist "%JADX_DIR%" (
    echo Error: jadx dir not found: %JADX_DIR%
    exit /b 1
)

if not exist "%WORK_DIR%" (
    echo Error: work dir not found: %WORK_DIR%
    exit /b 1
)

echo [*] Searching for updated JARs in %JADX_DIR%...

set "JAR_LIST="
for %%F in ("%JADX_DIR%\updated-classes*.jar") do (
    set "JAR_LIST=!JAR_LIST! %%F"
)

echo "[*] Converting JARs to dex..."

call "%BUILD_TOOLS%\d8.bat" ^
    --output "%WORK_DIR%" ^
    --lib "%ANDROID_PLATFORM%\android.jar" ^
    --min-api 24 ^
    %JAR_LIST%
if errorlevel 1 (
    echo Error: D8 dex conversion failed
    exit /b 1
)

echo [*] Removing old META-INF signatures...
if exist "%WORK_DIR%\META-INF" rmdir /s /q "%WORK_DIR%\META-INF"

set "UNSIGNED_APK=%APK_DIR%%APK_BASENAME%-unsigned.apk"
set "ALIGNED_APK=%APK_DIR%%APK_BASENAME%-aligned.apk"
set "SIGNED_APK=%APK_DIR%%APK_BASENAME%-signed.apk"

echo [*] Rebuilding unsigned APK...
pushd "%WORK_DIR%"
del "%UNSIGNED_APK%" >nul 2>&1
del "%ALIGNED_APK%" >nul 2>&1
del "%SIGNED_APK%" >nul 2>&1
zip -r -q -0 "%UNSIGNED_APK%" *
popd

echo [*] Aligning APK...
"%BUILD_TOOLS%\zipalign.exe" -p 4 "%UNSIGNED_APK%" "%ALIGNED_APK%"
if errorlevel 1 (
    echo Error: zipalign failed
    exit /b 1
)

echo [*] Signing APK...

:: adjust all options to fit your key store
call "%BUILD_TOOLS%\apksigner.bat" sign ^
  --ks "%USERPROFILE%\.android\debug.keystore" ^
  --ks-key-alias androiddebugkey ^
  --ks-pass pass:android ^
  --key-pass pass:android ^
  --out "%SIGNED_APK%" "%ALIGNED_APK%"
if errorlevel 1 (
    echo Error: signing failed
    exit /b 1
)

echo [*] Verifying signature...
call "%BUILD_TOOLS%\apksigner.bat" verify "%SIGNED_APK%"
if errorlevel 1 (
    echo Error: verification failed
    exit /b 1
)

echo [*] Done. Signed APK: %SIGNED_APK%

echo [*] Cleanup...
del /q "%UNSIGNED_APK%" 2>nul
del /q "%ALIGNED_APK%" 2>nul

echo [*] Finished APK build.

endlocal

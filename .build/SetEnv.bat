@ECHO OFF

:: Reset ERRORLEVEL
VERIFY OTHER 2>nul



CALL :SetVersionsEnvHelper 2>nul



:: -------------------------------------------------------------------
:: Set environment variables
:: -------------------------------------------------------------------
CALL :SetLocalEnvHelper 2>nul

:: Java
CALL :CheckJavaHomeHelper > nul 2>&1
IF ERRORLEVEL 1 (
    CALL :SetJavaHomeHelper > nul 2>&1
    IF ERRORLEVEL 1 GOTO ERROR_JDK
    CALL ECHO SET JAVA_HOME=%%JAVA_HOME%%
)

:: Salesforce CLI
FOR /F "delims=-" %%i IN ("%_SF_VERSION%") DO SET _SF_TAG=%%i
SET SF_HOME=%CD%\.tmp\sf-v%_SF_VERSION%-win32-x64
IF NOT EXIST "%SF_HOME%\bin\sf.cmd" (
    IF NOT EXIST .tmp MKDIR .tmp
    powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy ByPass -Command "& { $ErrorActionPreference = 'Stop'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest https://github.com/salesforcecli/cli/releases/download/%_SF_TAG%/sf-v%_SF_VERSION%-win32-x64.tar.gz -OutFile .tmp\sf-v%_SF_VERSION%-win32-x64.tar.gz; }"
    IF ERRORLEVEL 1 GOTO ERROR_SF
    IF NOT EXIST "%SF_HOME%" MKDIR "%SF_HOME%"
    "%SystemRoot%\System32\tar.exe" -xf .tmp\sf-v%_SF_VERSION%-win32-x64.tar.gz --strip-components=1 -C "%SF_HOME%"
    IF ERRORLEVEL 1 GOTO ERROR_SF
)
ECHO SET SF_HOME=%SF_HOME%

IF NOT EXIST "%CD%\.tmp\cloc.exe" (
    IF NOT EXIST .tmp MKDIR .tmp
    powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy ByPass -Command "& { $ErrorActionPreference = 'Stop'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest https://github.com/AlDanial/cloc/releases/download/v$Env:_CLOC_VERSION/cloc-$Env:_CLOC_VERSION.exe -OutFile .tmp\cloc.exe; }"
    IF ERRORLEVEL 1 GOTO ERROR_CLOC
)


GOTO END



:CheckJavaHomeHelper
SETLOCAL
IF NOT EXIST "%JAVA_HOME%\bin\javac.exe" EXIT /B 1
SET _JAVA_HOME_VERSION=
FOR /F "tokens=2 delims==" %%i IN ('FINDSTR /B /C:"JAVA_VERSION=" "%JAVA_HOME%\release"') DO SET "_JAVA_HOME_VERSION=%%~i"
FOR /F "delims=." %%i IN ("%_JAVA_HOME_VERSION%") DO (
    IF "%%i"=="%_JAVA_VERSION%" EXIT /B 0
)
EXIT /B 1



:SetLocalEnvHelper
IF EXIST .env (
    FOR /F "eol=# tokens=1* delims==" %%i IN (.env) DO (
        SET "%%i=%%j"
        ECHO SET %%i=%%j
    )
    ECHO.
)
EXIT /B 0



:SetVersionsEnvHelper
IF EXIST .build\versions.env (
    FOR /F "eol=# tokens=1* delims==" %%i IN (.build\versions.env) DO (
        SET "%%i=%%j"
        ECHO SET %%i=%%j
    )
    ECHO.
)
EXIT /B 0



:SetJavaHomeHelper
SET JAVA_HOME=
FOR /F "tokens=1,2*" %%i IN ('REG QUERY "HKLM\SOFTWARE\JavaSoft\JDK\%_JAVA_VERSION%" /V JavaHome') DO (
    IF "%%i"=="JavaHome" (
        SET "JAVA_HOME=%%k"
    )
)
IF "%PROCESSOR_ARCHITECTURE%"=="AMD64" (
    FOR /F "tokens=1,2*" %%i IN ('REG QUERY "HKLM\SOFTWARE\Wow6432Node\JavaSoft\JDK\%_JAVA_VERSION%" /V JavaHome') DO (
        IF "%%i"=="JavaHome" (
            SET "JAVA_HOME=%%k"
        )
    )
)
IF "%JAVA_HOME%"=="" EXIT /B 1
EXIT /B 0



:ERROR_EXT
ECHO [31mCould not activate command extensions[0m 1>&2
GOTO END_ERROR

:ERROR_JDK
ECHO [31mCould not find Java JDK %_JAVA_VERSION%[0m 1>&2
GOTO END_ERROR

:ERROR_CLOC
ECHO [31mCould not install CLOC  %_CLOC_VERSION%[0m 1>&2
GOTO END_ERROR

:ERROR_SF
ECHO [31mCould not install the Salesforce CLI %_SF_VERSION%[0m 1>&2
GOTO END_ERROR

:END_ERROR
EXIT /B 1

:END

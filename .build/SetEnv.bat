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

:: Ant
SET ANT_HOME=%CD%\.tmp\apache-ant-%_ANT_VERSION%
IF NOT EXIST "%ANT_HOME%\bin\ant.bat" (
    IF NOT EXIST .tmp MKDIR .tmp
    powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy ByPass -Command "& { $ErrorActionPreference = 'Stop'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest https://archive.apache.org/dist/ant/binaries/apache-ant-$Env:_ANT_VERSION-bin.zip -OutFile .tmp\apache-ant-$Env:_ANT_VERSION-bin.zip; }"
    IF ERRORLEVEL 1 GOTO ERROR_ANT
    "%SystemRoot%\System32\tar.exe" -xf .tmp\apache-ant-%_ANT_VERSION%-bin.zip -C .tmp
    IF ERRORLEVEL 1 GOTO ERROR_ANT
)
ECHO SET ANT_HOME=%ANT_HOME%

:: PMD
:: Best would to be able to manage PMD with Apache Ivy but this looks like an impossible task...
SET PMD_HOME=%CD%\.tmp\pmd-bin-%_PMD_VERSION%
IF NOT EXIST "%PMD_HOME%\bin\pmd.bat" (
    IF NOT EXIST .tmp MKDIR .tmp
    powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy ByPass -Command "& { $ErrorActionPreference = 'Stop'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest https://github.com/pmd/pmd/releases/download/pmd_releases%%2F$Env:_PMD_VERSION/pmd-dist-$Env:_PMD_VERSION-bin.zip -OutFile .tmp\pmd-dist-$Env:_PMD_VERSION-bin.zip; }"
    IF ERRORLEVEL 1 GOTO ERROR_PMD
    "%SystemRoot%\System32\tar.exe" -xf .tmp\pmd-dist-%_PMD_VERSION%-bin.zip -C .tmp
    IF ERRORLEVEL 1 GOTO ERROR_PMD
)
ECHO SET PMD_HOME=%PMD_HOME%

IF NOT EXIST "%CD%\.tmp\cloc.exe" (
    IF NOT EXIST .tmp MKDIR .tmp
    powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy ByPass -Command "& { $ErrorActionPreference = 'Stop'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest https://github.com/AlDanial/cloc/releases/download/v$Env:_CLOC_VERSION/cloc-$Env:_CLOC_VERSION.exe -OutFile .tmp\cloc.exe; }"
    IF ERRORLEVEL 1 GOTO ERROR_CLOC
)


SET PATH=%ANT_HOME%\bin;%PATH%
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

:ERROR_ANT
ECHO [31mCould not install Apache Ant %_ANT_VERSION%[0m 1>&2
GOTO END_ERROR

:ERROR_PMD
ECHO [31mCould not install PMD %_PMD_VERSION%[0m 1>&2
GOTO END_ERROR

:ERROR_CLOC
ECHO [31mCould not install CLOC  %_CLOC_VERSION%[0m 1>&2
GOTO END_ERROR

:END_ERROR
EXIT /B 1

:END

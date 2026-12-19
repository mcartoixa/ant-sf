@ECHO OFF
:: Simulates the Salesforce CLI by outputting a json file corresponding to the supplied command parameters.
:: For instance sf.cmd org list  will output the content of org\list.json
:: The longest matching command is used: sf.cmd org list metadata-types  will output the content of org\list\metadata-types.json
:: When _SF_VARIANT is set (cf. sf-failure.cmd), the variant file is used instead: org\list-failure.json
:: The exit code is the top-level status in the json file, as with the real CLI.

:: Reset ERRORLEVEL
VERIFY OTHER 2>nul
SETLOCAL ENABLEEXTENSIONS ENABLEDELAYEDEXPANSION
IF ERRORLEVEL 1 GOTO ERROR_EXT

SET _RESULT_FILE_PATH=%~dp0
SET _RESULT_FILE=
SET _SUFFIX=
IF DEFINED _SF_VARIANT SET _SUFFIX=-%_SF_VARIANT:~3%
:ARGS_PARSE
IF "%~1" EQU "" GOTO ARGS_DONE
SET _ARG=%~1
IF "%~1" EQU "import" SET _ARG=imp
IF "%~1" EQU "package" SET _ARG=pkg
SET _RESULT_FILE_PATH=%_RESULT_FILE_PATH%\%_ARG%
IF EXIST "%_RESULT_FILE_PATH%%_SUFFIX%.json" SET _RESULT_FILE=%_RESULT_FILE_PATH%%_SUFFIX%.json
IF NOT EXIST "%_RESULT_FILE_PATH%\" GOTO ARGS_DONE
SHIFT
GOTO ARGS_PARSE
:ARGS_DONE

SET _EXIT_CODE=0
IF NOT DEFINED _RESULT_FILE GOTO END
type "%_RESULT_FILE%"
FOR /F "tokens=2 delims=:, " %%s IN ('findstr /R /C:"^  \"status\": *[0-9]" "%_RESULT_FILE%"') DO SET _EXIT_CODE=%%s
GOTO END



:ERROR_EXT
ECHO [31mCould not activate command extensions[0m 1>&2
SET _EXIT_CODE=1
GOTO END

:END
ENDLOCAL & EXIT /B %_EXIT_CODE%

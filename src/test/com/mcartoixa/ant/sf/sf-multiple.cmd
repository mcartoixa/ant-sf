@ECHO OFF
:: Simulates a Salesforce CLI that returns several results: outputs the json file with the variant suffix named after this script (cf. sf.cmd).
SETLOCAL
SET _SF_VARIANT=%~n0
CALL "%~dp0sf.cmd" %*
EXIT /B %ERRORLEVEL%

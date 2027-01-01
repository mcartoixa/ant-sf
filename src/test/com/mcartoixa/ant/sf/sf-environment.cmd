@ECHO OFF
:: Simulates a Salesforce CLI that outputs the environment variables it has been given.
ECHO {"status":0,"result":{"SF_AUTOUPDATE_DISABLE":"%SF_AUTOUPDATE_DISABLE%","SF_CONTAINER_MODE":"%SF_CONTAINER_MODE%","SF_SKIP_NEW_VERSION_CHECK":"%SF_SKIP_NEW_VERSION_CHECK%"}}

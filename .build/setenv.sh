#!/bin/bash

error() {
    echo
    echo -e "\033[0;31m${1}\033[0m"
}

if [ -f ~/.bashrc ]; then
    . ~/.bashrc;
fi

if [ -f ./.build/versions.env ]; then
    # xargs does not support the -d option on BSD (MacOS X)
    export $(grep -a -v -e '^#' -e '^[[:space:]]*$' .build/versions.env | tr '\n' '\0' | xargs -0 )
    grep -a -v -e '^#' -e '^[[:space:]]*$' .build/versions.env | tr '\n' '\0' | xargs -0 printf "\$%s\n"
    echo
fi



if [ ! -d .tmp ]; then mkdir .tmp; fi

case "$-" in
    *i*) _wget_interactive_options="--show-progress" ;;
      *) _wget_interactive_options= ;;
esac



# Salesforce CLI
case "$(uname -s)-$(uname -m)" in
    Linux-x86_64)              _sf_platform=linux-x64 ;;
    Linux-aarch64|Linux-arm64) _sf_platform=linux-arm64 ;;
    Darwin-x86_64)             _sf_platform=darwin-x64 ;;
    Darwin-arm64)              _sf_platform=darwin-arm64 ;;
    *)                         _sf_platform= ;;
esac
if [ -z "$_sf_platform" ]; then
    error "Could not install the Salesforce CLI: unsupported platform $(uname -s) $(uname -m)"
else
    export SF_HOME=$(pwd)/.tmp/sf-v$_SF_VERSION-$_sf_platform
    if [ ! -f "$SF_HOME/bin/sf" ]; then
        # The GitHub release tag is the version without the commit SHA
        wget -nv $_wget_interactive_options -O .tmp/sf-v$_SF_VERSION-$_sf_platform.tar.gz https://github.com/salesforcecli/cli/releases/download/${_SF_VERSION%%-*}/sf-v$_SF_VERSION-$_sf_platform.tar.gz \
            && mkdir -p "$SF_HOME" \
            && tar -xzf .tmp/sf-v$_SF_VERSION-$_sf_platform.tar.gz --strip-components=1 -C "$SF_HOME" \
            || error "Could not install the Salesforce CLI $_SF_VERSION"
    fi
    echo \$SF_HOME=$SF_HOME
fi

if [ ! -f $(pwd)/.tmp/cloc.pl ]; then
    wget -nv $_wget_interactive_options -O .tmp/cloc.pl https://github.com/AlDanial/cloc/releases/download/v$_CLOC_VERSION/cloc-$_CLOC_VERSION.pl
fi



if [ -f ./.env ]; then
    # xargs does not support the -d option on BSD (MacOS X)
    export $(grep -a -v -e '^#' -e '^[[:space:]]*$' .env | tr '\n' '\0' | xargs -0)
    grep -a -v -e '^#' -e '^[[:space:]]*$' .env | tr '\n' '\0' | xargs -0 printf "\$%s\n"
    echo
fi

if [ ! -d $JAVA_HOME ]; then error "Could not find Java JDK 11"; fi
echo \$JAVA_HOME=$JAVA_HOME

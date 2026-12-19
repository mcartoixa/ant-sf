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

#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ ! -f VetCare.jar ]; then echo 'Execute sh compilar.sh primeiro.'; exit 1; fi
if ! ls lib/postgresql-*.jar >/dev/null 2>&1; then echo 'Coloque o driver postgresql-*.jar na pasta lib.'; exit 1; fi
java -Dfile.encoding=UTF-8 -cp 'VetCare.jar:lib/*' vetcare.Main

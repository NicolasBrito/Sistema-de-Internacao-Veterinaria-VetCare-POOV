#!/bin/sh
set -eu
cd "$(dirname "$0")"
rm -rf build/classes
mkdir -p build/classes
javac --release 17 -encoding UTF-8 -d build/classes src/vetcare/*.java src/vetcare/modelo/*.java src/vetcare/dao/*.java src/vetcare/console/*.java
jar --create --file VetCare.jar --main-class vetcare.Main -C build/classes .
echo 'Compilação concluída: VetCare.jar'

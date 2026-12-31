#!/bin/bash
# Builds liquid-glass-<version>.zip against Bitwig 6.1.10 for macOS. KIT = folder with bitwig.jar relabelled to class version 65 (b21.jar), pf13.jar (preferences framework 1.3 API), bml.jar and the ffm folder
set -e; cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; V=$(cat VERSION); KIT=${KIT:-../kit}; I=liquid-glass
rm -rf build dist; mkdir -p build/{tool,new} dist/$I
A="--add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED --add-exports java.base/jdk.internal.org.objectweb.asm.commons=ALL-UNNAMED"
javac $A -nowarn -d build/tool tools/*.java
javac -source 21 -target 21 -proc:none -nowarn --patch-module java.base=$KIT/ffm -cp $KIT/b21.jar:$KIT/pf13.jar:$KIT/bml.jar -d build/new src/*.java 2>&1 > build/javac.txt || { cat build/javac.txt; exit 1; }
java $A -cp build/tool Relocate build/new
(cd build/new && jar --create --file ../../dist/$I/helper.jar --date=2026-12-31T00:00:00Z .)
cp README.md preferences.properties dist/$I/; python3 manifest.py $V dist/$I/mod.json
chmod -R u+rwX,go+rX dist; rm -f $I-$V.zip; (cd dist && zip -qrX ../$I-$V.zip $I); ls -la $I-$V.zip; md5sum $I-$V.zip

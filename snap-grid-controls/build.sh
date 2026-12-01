#!/bin/bash
# Builds dist/snap-grid-controls-<version>.zip
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# J: a Java 25 runtime (for the mod kit). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
# The Settings framework's public API is compiled from Patchbay's sources; the real framework loads at runtime.
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
T=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
export PATCHBAY_TOOLS=$T
ID=snap-grid-controls
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/snapgrid/Mod.java || { echo "VERSION constant != $V"; exit 1; }
P=$T/../frameworks/preferences-composition-framework/src/bml/preferences
rm -rf mout dist fout && mkdir -p mout fout dist/$ID
javac -proc:none --release 21 -nowarn -d fout $P/*.java
CP=$K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:fout
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $CP -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md preferences.properties dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src tools README.md mod.source.json preferences.properties build.sh .gitignore

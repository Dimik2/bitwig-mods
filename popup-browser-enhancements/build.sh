#!/bin/bash
# Builds dist/popup-browser-enhancements-<version>.zip and its source zip.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# JAVA: a Java 25 runtime (for the mod kit). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
export PATCHBAY_TOOLS=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
ID=popup-browser-enhancements
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
rm -rf mout dist fout && mkdir -p mout fout dist/$ID
# The settings framework's public API is compiled from Patchbay's sources; the real framework loads at runtime.
javac -proc:none --release 21 -nowarn -d fout -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar $(ls $PATCHBAY_TOOLS/../frameworks/preferences-composition-framework/src/bml/preferences/*.java)
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:fout -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp *.png preferences.properties dist/$ID/
# Patchbay shows the README itself and has no collapsed sections: without their tags there.
sed -E "/^<\/?details>$/d; /^<summary>.*<\/summary>$/d" README.md | cat -s > dist/$ID/README.md
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src tools README.md *.png mod.source.json preferences.properties build.sh

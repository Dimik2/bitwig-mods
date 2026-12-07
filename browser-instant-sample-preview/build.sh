#!/bin/bash
# Builds dist/browser-instant-sample-preview-<version>.zip
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
T=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
export PATCHBAY_TOOLS=$T
ID=browser-instant-sample-preview
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/instantpreview/InstantPreview.java || { echo "VERSION constant != $V"; exit 1; }
rm -rf mout dist && mkdir -p mout dist/$ID
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)

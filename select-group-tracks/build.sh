#!/bin/bash
# Builds dist/select-group-tracks-<version>.zip and its source zip.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# JAVA: a Java 25 runtime (for the mod kit). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
T=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
export PATCHBAY_TOOLS=$T
ID=select-group-tracks
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/selectgrouptracks/SelectGroupTracks.java || { echo "VERSION constant != $V"; exit 1; }
A=$T/../frameworks/action-menu-composition-framework/src/bml/actions
rm -rf mout fout dist && mkdir -p mout fout dist/$ID
javac -proc:none --release 21 -nowarn -d fout $A/Action.java $A/ActionContext.java $A/ActionProvider.java $A/Actions.java $A/Menu.java $A/Submenu.java $A/BitwigAction.java
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:fout -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md actions.properties dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src tools README.md mod.source.json actions.properties build.sh .gitignore

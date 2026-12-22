#!/bin/bash
# Builds dist/mute-on-in-time-selection-<version>.zip
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# JAVA: a Java 25 runtime (for the mod kit). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
# The action-menu framework's public API is compiled from Patchbay's sources, notifications from the stub;
# the real frameworks load at runtime.
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
T=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
export PATCHBAY_TOOLS=$T
ID=mute-on-in-time-selection
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/muteonintimeselection/MuteOnInTimeSelection.java || { echo "VERSION constant != $V"; exit 1; }
A=$T/../frameworks/action-menu-composition-framework/src/bml/actions
rm -rf mout dist fout && mkdir -p mout fout dist/$ID
mkdir -p tout && javac -d tout src/io/github/badwor7h/muteonintimeselection/MutePlan.java test/MutePlanTest.java && java -cp tout io.github.badwor7h.muteonintimeselection.MutePlanTest
javac -proc:none --release 21 -nowarn -d fout -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar \
  $A/Action.java $A/ActionContext.java $A/ActionProvider.java $A/Actions.java $A/Menu.java $A/Submenu.java $A/BitwigAction.java \
  stubs/bml/notifications/Notifications.java
CP=$K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:fout
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $CP -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md actions.properties dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src stubs test tools README.md mod.source.json actions.properties build.sh

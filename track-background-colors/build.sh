#!/bin/bash
# Builds dist/track-background-colors-<version>.zip and its source zip.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# JAVA: a Java 25 runtime (for the mod kit). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
T=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
export PATCHBAY_TOOLS=$T
ID=track-background-colors
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/trackbackgroundcolors/TrackBackgroundColors.java || { echo "VERSION constant != $V"; exit 1; }
# The Settings framework's public API, compiled from Patchbay's sources; the real framework loads at runtime.
P=$T/../frameworks/preferences-composition-framework/src/bml/preferences
rm -rf mout fout tout dist && mkdir -p mout fout tout dist/$ID
javac -d tout src/io/github/badwor7h/trackbackgroundcolors/Pick.java test/PickTest.java && java -cp tout io.github.badwor7h.trackbackgroundcolors.PickTest
mkdir -p fout/stubs
echo 'package bml.preferences.internal; public class Refresh { public static void bitwig() {} public static void settings() {} }' > fout/stubs/Refresh.java
echo 'package bml.preferences.internal; public class RestartNotice { public static void show(String what) {} }' > fout/stubs/RestartNotice.java
javac -proc:none --release 21 -nowarn -d fout $P/*.java fout/stubs/*.java
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:fout -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md preferences.properties dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src test tools README.md mod.source.json preferences.properties build.sh

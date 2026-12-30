#!/bin/bash
# Builds dist/audio-clip-strip-silence-<version>.zip and its source zip.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar) with fout/, the
# compiled public APIs of the actions and notifications frameworks. JAVA: a Java 25 runtime. PATCHBAY_TOOLS: Patchbay's tools.
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
export PATCHBAY_TOOLS=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
ID=audio-clip-strip-silence
S=src/io/github/badwor7h/stripsilence
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" $S/Log.java || { echo "VERSION constant != $V"; exit 1; }
rm -rf mout tout dist && mkdir -p mout tout dist/$ID/icons
javac -d tout $S/SilenceDetector.java $S/Plan.java $S/Material.java test/*.java
java -cp tout io.github.badwor7h.stripsilence.PlanTest | tail -1; java -cp tout io.github.badwor7h.stripsilence.SilenceDetectorTest | tail -1; java -cp tout io.github.badwor7h.stripsilence.MaterialTest | tail -1
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:$K/fout -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -3
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
jdeps -s --multi-release 21 dist/$ID/helper.jar | grep -v "not found" || true
cp README.md actions.properties dist/$ID/; cp icons/* dist/$ID/icons/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src test tools icons README.md actions.properties mod.source.json build.sh -x '*__pycache__*'

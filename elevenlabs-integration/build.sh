#!/bin/bash
# Builds dist/elevenlabs-integration-<version>.zip
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, the frameworks' jars, bml-modkit.jar,
# bitwig.jar, libs.jar). J: a Java 21 runtime.
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
ID=elevenlabs-integration
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/elevenlabs/VoiceChanger.java || { echo "VERSION constant != $V"; exit 1; }
CP=$K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:$K/fw-actions.jar:$K/fw-notifications.jar:$K/fw-preferences.jar
rm -rf mout dist && mkdir -p mout dist/$ID/icons
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $CP -d mout $(find src -name "*.java")
rm -rf /tmp/vct && javac -proc:none -nowarn -cp $CP:mout -d /tmp/vct test/*.java
for t in PureTest HttpTest DecodeTest FramesTest; do $J -ea -cp /tmp/vct:mout:$K/bml-api.jar io.github.badwor7h.elevenlabs.$t | tail -1; done
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md actions.properties preferences.properties notification-rows.properties dist/$ID/ && cp icons/*.svg dist/$ID/icons/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src test icons README.md mod.source.json actions.properties preferences.properties notification-rows.properties build.sh tools .gitignore CHANGELOG.md

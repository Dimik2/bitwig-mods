#!/bin/bash
# Builds dist/export-snapshots-<version>.zip
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# J: a Java 25 runtime (for the mod kit and the tests). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
# The notifications framework is compiled against the stub in stubs/; the real one loads at runtime.
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
ID=export-snapshots
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/exportsnapshots/ExportSnapshots.java || { echo "VERSION constant != $V"; exit 1; }
rm -rf mout dist sout && mkdir -p mout sout dist/$ID
javac -proc:none --release 21 -nowarn -d sout stubs/bml/notifications/Notifications.java
CP=$K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar:sout
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $CP -d mout $(find src -name "*.java")
rm -rf /tmp/esn-tests && javac -proc:none -nowarn -cp mout -d /tmp/esn-tests test/*.java
$J -ea -cp /tmp/esn-tests:mout io.github.badwor7h.exportsnapshots.StoreTest
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -1
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src test stubs tools README.md mod.source.json build.sh .gitignore

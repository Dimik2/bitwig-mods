#!/bin/bash
# Builds dist/transport-display-shape-<version>.zip without the mod kit's Java 25 step:
# the helper is compiled in the unnamed package against bitwig.jar (class files relabelled
# to Java 21), then moved into its package; hooks.json (what `finish` would write) is
# kept by hand. K: folder with bitwig.jar and bml-api.jar. PATCHBAY_TOOLS: Patchbay's tools.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
K=${BML_KIT:-$PWD/kit}
ID=transport-display-shape
PKG=io/github/badwor7h/transportdisplay
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/TransportDisplayShape.java || { echo "VERSION constant != $V"; exit 1; }
[ -f $K/bitwig21.jar ] || python3 tools/relabel.py $K/bitwig.jar $K/bitwig21.jar
[ -f $K/bml-api21.jar ] || python3 tools/relabel.py $K/bml-api.jar $K/bml-api21.jar
rm -rf out mout dist && mkdir -p out mout/$PKG dist/$ID
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/bitwig21.jar:$K/bml-api21.jar -d out src/TransportDisplayShape.java
cp out/TransportDisplayShape.class mout/$PKG/
python3 tools/rename_class.py mout/$PKG/TransportDisplayShape.class TransportDisplayShape $PKG/TransportDisplayShape
python3 tools/merge_manifest.py mod.source.json hooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
cp README.md dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)

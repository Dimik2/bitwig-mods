#!/bin/bash
# Builds dist/rgb-color-picker-<version>.zip and its source zip.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
cd "$(dirname "$0")"
# K: the mod kit folder (compile21.jar, libs21.jar, bml-api21.jar, bml-modkit.jar, bitwig.jar, libs.jar).
# JAVA: a Java 25 runtime (for the mod kit). PATCHBAY_TOOLS: Patchbay's tools folder (build_mod.py).
K=${BML_KIT:-$PWD/kit}
J=${JAVA:-java}
export PATCHBAY_TOOLS=${PATCHBAY_TOOLS:-$PWD/../../Patchbay/tools}
ID=rgb-color-picker
V=$(python3 -c "import json;print(json.load(open('mod.source.json'))['mod']['version'])")
grep -q "VERSION = \"$V\"" src/io/github/badwor7h/rgbcolorpicker/RgbColorPicker.java || { echo "VERSION constant != $V"; exit 1; }
rm -rf mout tout dist && mkdir -p mout tout dist/$ID
javac -d tout src/io/github/badwor7h/rgbcolorpicker/Hsl.java test/HslTest.java && java -cp tout io.github.badwor7h.rgbcolorpicker.HslTest
javac -proc:none --release 21 -nowarn -encoding UTF-8 -cp $K/compile21.jar:$K/libs21.jar:$K/bml-api21.jar -d mout $(find src -name "*.java")
$J -jar $K/bml-modkit.jar finish mout mhooks.json $K/bitwig.jar $K/libs.jar | tail -3
python3 tools/merge_manifest.py mod.source.json mhooks.json dist/$ID/mod.json
(cd mout && jar cf ../dist/$ID/helper.jar .)
jdeps -s --multi-release 21 dist/$ID/helper.jar | grep -v "not found" || true
cp README.md dist/$ID/
(cd dist && zip -q -r $ID-$V.zip $ID && md5sum $ID-$V.zip)
zip -q -r dist/$ID-source-$V.zip src test tools README.md mod.source.json build.sh -x '*__pycache__*'

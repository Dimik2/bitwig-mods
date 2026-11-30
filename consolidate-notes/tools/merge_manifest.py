# Merges mod.source.json with the hooks the mod kit found into the mod.json that ships.
# Needs Patchbay's tools folder (build_mod.py): PATCHBAY_TOOLS, or ../Patchbay/tools by default.
import json, os, sys
sys.path.insert(0, os.environ.get("PATCHBAY_TOOLS", os.path.join(os.path.dirname(__file__), "..", "..", "Patchbay", "tools")))
src, hooks, out = sys.argv[1:4]
manifest = json.load(open(src))
for k in ("targets", "hooks", "opens", "helper"):
    manifest.pop(k, None)
manifest["targets"] = {}
manifest["hooks"] = []
found = json.load(open(hooks))
import build_mod
open(out, "wb").write(build_mod.kit_manifest(manifest["mod"]["id"], manifest, found))
print("manifest ok")

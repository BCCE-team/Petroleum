"""Transparent world shells must render from both directions, with identical culling groups."""
import sys,unittest,tempfile,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from plastic_resources import plastic_shell, double_sided, pane_box, AXIS, OPPOSITE, POSITIVE, GLASS_INSET, FACE_EDGES, MATERIALS, variants
from materialize_sources import materialize, registry

class WorldFaces(unittest.TestCase):
    def check_pairs(self,elements):
        # The inward winding sits just inside the exterior surface, and both
        # are assigned the same culling bucket with no duplicate depth plane.
        direct=[(e,d,f) for e in elements if all(lo!=hi for lo,hi in zip(e["from"],e["to"])) for d,f in e["faces"].items()]
        reverse=[(e,d,f) for e in elements if sum(lo==hi for lo,hi in zip(e["from"],e["to"]))==1 for d,f in e["faces"].items()]
        self.assertEqual(len(direct),len(reverse))
        self.assertTrue(all(e.get("shade") is False for e in elements))
        for e,d,f in direct:
            lo,hi=e["from"][:],e["to"][:];axis=AXIS[d]
            lo[axis]=hi[axis]=hi[axis] if d in POSITIVE else lo[axis]
            lo[axis]=hi[axis]=lo[axis]+(-GLASS_INSET if d in POSITIVE else GLASS_INSET)
            matches=[g for p,dir,g in reverse if p["from"]==lo and p["to"]==hi and dir==OPPOSITE[d] and g["texture"]==f["texture"]]
            self.assertEqual(len(matches),1)
            self.assertEqual(matches[0].get("cullface"),f.get("cullface"))
            if "uv" in f:
                expected=f["uv"][:]
                if axis==1:expected[1],expected[3]=expected[3],expected[1]
                else:expected[0],expected[2]=expected[2],expected[0]
                self.assertEqual(matches[0]["uv"],expected)
        return len(direct)

    def test_shell_has_no_internal_cell_faces(self):
        shapes={"cube":8,"slab":4,"slab_top":4,"stairs":6,"inner_stairs":7,"outer_stairs":5}
        for shape,occupied in shapes.items():
            with self.subTest(shape=shape):
                e=plastic_shell(shape);count=self.check_pairs(e)
                cells={tuple(v//8 for v in x["from"]) for x in e if all(lo!=hi for lo,hi in zip(x["from"],x["to"]))}
                self.assertEqual(len(cells),occupied)
                for x in e:
                    if not all(lo!=hi for lo,hi in zip(x["from"],x["to"])):continue
                    cell=tuple(v//8 for v in x["from"])
                    for face,a in AXIS.items():
                        n=list(cell);n[a]+=1 if face in POSITIVE else -1
                        self.assertEqual(face in x["faces"],tuple(n) not in cells)
                        if face in x["faces"]:
                            self.assertEqual(x["faces"][face].get("cullface"),face if n[a] not in (0,1) else None)
                self.assertGreater(count,0)
        for p in ("post","side","side_alt","noside","noside_alt"):
            self.check_pairs(double_sided([pane_box(p)]))

    def test_all_target_models(self):
        for target,row in registry().items():
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                a=materialize(target,Path(work)/"eff")/"src/main/resources/assets/buildcraftpetroleum"
                def read(p):return json.loads((a/p).read_text())
                def optional(p):
                    primary=read(p)
                    enhanced=read("petroleum_double_sided/"+p)
                    direct=[{k:v for k,v in e.items() if k!="shade"} for e in enhanced["elements"]
                            if all(lo!=hi for lo,hi in zip(e["from"],e["to"]))]
                    if p.endswith("_world.json"):
                        self.assertNotIn("elements",primary)
                        self.assertIn(primary["parent"],{"minecraft:block/"+name for name in
                            ("cube_all","slab","slab_top","stairs","inner_stairs","outer_stairs")})
                        if primary["parent"].endswith("/cube_all"):
                            self.assertEqual(primary["textures"]["all"],enhanced["textures"]["side"])
                        else:
                            self.assertEqual(primary["textures"],enhanced["textures"])
                    else:
                        self.assertEqual(primary["elements"],direct)
                        self.assertEqual(primary["textures"],enhanced["textures"])
                    self.assertEqual(primary.get("render_type"),enhanced.get("render_type"))
                    return enhanced
                for path in (a/"petroleum_double_sided/models/block").glob("*.json"):
                    optional("models/block/"+path.name)
                for mat,shape,col,base,block in variants():
                    if mat not in MATERIALS[:2]:continue
                    if shape=="":
                        for d in FACE_EDGES:
                            for mask in (0,15):
                                m=optional(f"models/block/{base}_joined_{d}_{mask}.json")
                                self.assertEqual(self.check_pairs(m["elements"]),1)
                                self.assertEqual(m["elements"][0]["faces"][d]["cullface"],d)
                        self.assertNotIn("elements",read(f"models/block/{base}.json"))
                    elif shape in ("_slab","_stairs"):
                        v=read(f"blockstates/{block}.json")["variants"]
                        for model in {x["model"].split("/")[-1] for x in v.values()}:
                            self.assertTrue(model.endswith("_world"))
                            self.check_pairs(optional(f"models/block/{model}.json")["elements"])
                        self.assertNotIn("_world",read(f"models/item/{block}.json")["parent"])
                    else:
                        self.check_pairs(optional(f"models/block/{block}_side_0.json")["elements"])
                        self.assertEqual(read(f"models/item/{block}.json")["parent"],"minecraft:item/generated")

if __name__=="__main__":unittest.main()

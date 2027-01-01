#!/usr/bin/env python3
"""Generate the offline, physically-based GLB assets used by the Filament renderer.

Requires: python -m pip install trimesh
Outputs are Android app assets; no runtime network access is needed.
"""
from pathlib import Path
import trimesh

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app" / "src" / "main" / "assets" / "models"
OUT.mkdir(parents=True, exist_ok=True)

def pbr(name, rgb, metallic=0.0, roughness=0.5):
    return trimesh.visual.material.PBRMaterial(
        name=name, baseColorFactor=[*rgb, 255],
        metallicFactor=metallic, roughnessFactor=roughness
    )

IVORY = pbr("Warm ivory resin", (239, 231, 211), 0.04, 0.23)
PIP = pbr("Obsidian recessed pips", (15, 19, 22), 0.12, 0.2)
BRASS = pbr("Brushed brass inlay", (190, 148, 72), 0.72, 0.27)
WALNUT = pbr("Polished walnut", (91, 48, 24), 0.12, 0.31)
FELT = pbr("Deep emerald billiard felt", (14, 76, 55), 0.0, 0.96)

PIP_LAYOUT = {
    0: [],
    1: [(0, 0)],
    2: [(-.075, -.075), (.075, .075)],
    3: [(-.075, -.075), (0, 0), (.075, .075)],
    4: [(-.075, -.075), (.075, -.075), (-.075, .075), (.075, .075)],
    5: [(-.075, -.075), (.075, -.075), (0, 0), (-.075, .075), (.075, .075)],
    6: [(-.075, -.075), (.075, -.075), (-.075, 0), (.075, 0), (-.075, .075), (.075, .075)],
}

def add(scene, mesh, name, material):
    mesh.visual = trimesh.visual.TextureVisuals(material=material)
    scene.add_geometry(mesh, node_name=name, geom_name=name)

def tile_model(left, right):
    scene = trimesh.Scene()
    # Subdivide and Taubin-smooth the box to create genuinely softened,
    # rounded resin edges while retaining a flat playing face and stable scale.
    body = trimesh.creation.box(extents=(.78, .15, .40))
    for _ in range(3):
        body = body.subdivide()
    trimesh.smoothing.filter_taubin(body, lamb=.45, nu=.48, iterations=6)
    body.apply_translation((0, .075, 0))
    add(scene, body, "BeveledIvoryTileBody", IVORY)

    # Fine metallic centre divider.
    seam = trimesh.creation.box(extents=(.012, .006, .34))
    seam.apply_translation((0, .154, 0))
    add(scene, seam, "BrassCentreDivider", BRASS)

    for half, value in enumerate((left, right)):
        x_offset = -.195 if half == 0 else .195
        for index, (px, pz) in enumerate(PIP_LAYOUT[value]):
            # Low-poly UV spheres are deliberately shallow: they read as inset black pips
            # under studio lighting without excessive polygon count on budget phones.
            pip = trimesh.creation.icosphere(subdivisions=1, radius=.027)
            pip.apply_scale((1.0, .34, 1.0))
            pip.apply_translation((x_offset + px, .157, pz))
            add(scene, pip, f"Pip_{half}_{index}", PIP)
    return scene

def table_model(theme=0):
    scene = trimesh.Scene()
    def box(name, size, position, material):
        mesh = trimesh.creation.box(extents=size)
        mesh.apply_translation(position)
        add(scene, mesh, name, material)

    box("SolidWalnutTableTop", (11.2, .42, 8.2), (0, 0, 0), WALNUT)
    felt = [FELT, pbr("Midnight blue felt", (17, 45, 88), 0.0, 0.96), pbr("Burgundy felt", (83, 25, 39), 0.0, 0.96)][theme]
    box("PlayingSurface", (10.15, .035, 7.15), (0, .228, 0), felt)
    box("BrassTrimFront", (10.25, .018, .045), (0, .252, 3.59), BRASS)
    box("BrassTrimBack", (10.25, .018, .045), (0, .252, -3.59), BRASS)
    box("BrassTrimLeft", (.045, .018, 7.2), (-5.1, .252, 0), BRASS)
    box("BrassTrimRight", (.045, .018, 7.2), (5.1, .252, 0), BRASS)
    for x in (-4.65, 4.65):
        for z in (-3.25, 3.25):
            box(f"WalnutLeg_{x}_{z}", (.32, 2.4, .32), (x, -1.38, z), WALNUT)

    # Four low-profile player rails with brass end caps.
    for seat, z in enumerate((-3.34, 3.34)):
        box(f"PlayerRack_{seat}", (2.35, .11, .20), (0, .31, z), WALNUT)
        for x in (-1.10, 1.10):
            box(f"RackBrassCap_{seat}_{x}", (.08, .07, .22), (x, .36, z), BRASS)

    # Two small tea glasses at the rear corners; the amber surface is visible
    # from the top camera and the torus gives each glass a defined rim.
    tea = pbr("Amber tea", (126, 68, 24), 0.0, 0.2)
    glass = pbr("Smoked tea glass", (165, 184, 177), 0.12, 0.18)
    for side, x in (("L", -4.25), ("R", 4.25)):
        cup = trimesh.creation.cylinder(radius=.22, height=.30, sections=32)
        cup.apply_translation((x, .43, -2.95))
        add(scene, cup, f"TeaGlass_{side}", glass)
        liquid = trimesh.creation.cylinder(radius=.185, height=.012, sections=32)
        liquid.apply_translation((x, .586, -2.95))
        add(scene, liquid, f"TeaSurface_{side}", tea)
        rim = trimesh.creation.torus(major_radius=.205, minor_radius=.018,
                                     major_sections=32, minor_sections=10)
        rim.apply_translation((x, .59, -2.95))
        add(scene, rim, f"TeaRim_{side}", BRASS)

    # A compact brass ashtray detail, kept outside the playable chain area.
    ashtray = trimesh.creation.cylinder(radius=.30, height=.075, sections=40)
    ashtray.apply_translation((0, .30, -3.05))
    add(scene, ashtray, "BrassAshtray", BRASS)
    inner = trimesh.creation.cylinder(radius=.235, height=.012, sections=40)
    inner.apply_translation((0, .342, -3.05))
    add(scene, inner, "AshtrayInset", WALNUT)
    return scene

# Double-six set: one offline GLB per ordered face pair, including reverse orientation.
for a in range(7):
    for b in range(a, 7):
        path = OUT / f"tile_{a}_{b}.glb"
        tile_model(a, b).export(path, file_type="glb")

for theme in range(3):
    table_model(theme).export(OUT / f"domino_table_{theme}.glb", file_type="glb")
print(f"Generated {len(list(OUT.glob('*.glb')))} Filament GLB assets in {OUT}")

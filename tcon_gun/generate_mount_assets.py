"""Build the mount's exact pixel masks, native cuboid models, Blockbench source and preview.

Run from any directory with Python and Pillow. All generated project assets stay under
tcon_gun paths, except the conventional item-model lookup path.
"""
from __future__ import annotations

import base64
import copy
import io
import json
import math
from pathlib import Path
import uuid

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/miztinker"
SOURCE = ROOT / "tcon_gun"
PARTS = ("left_leg", "right_leg", "top")
PALETTE = {str(i + 1): (gray, gray, gray, 255) for i, gray in enumerate((48, 80, 112, 144, 176, 208, 240))}

LEFT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "......76........",
    ".....765........",
    ".....65.........",
    "....765.........",
    "....65..........",
    "...765..........",
    "..765...........",
    ".76654..........",
    ".65432..........",
    "................",
]
TOP = [
    "................",
    "....76....76....",
    "....65....65....",
    "....65....65....",
    "....76555565....",
    "....65444454....",
    "......7654......",
    "......6543......",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]
SAMPLE_UV = {"left_leg": [1, 13, 6, 15], "right_leg": [10, 13, 15, 15], "top": [6, 4, 10, 8]}


def cube(name, part, start, end, rotation=None):
    result = {
        "name": name, "from": start, "to": end,
        "faces": {face: {"uv": SAMPLE_UV[part], "texture": "#" + part}
                  for face in ("north", "south", "east", "west", "up", "down")},
    }
    if rotation is not None:
        result["rotation"] = {"origin": rotation[0], "axis": "z", "angle": rotation[1], "rescale": False}
    return result


MODELS = {
    "left_leg": [
        cube("left_leg", "left_leg", [6, 0.8, 7], [8, 10.8, 9], ([7, 10.8, 8], -22.5)),
        cube("left_foot", "left_leg", [1, 0, 5], [5.5, 1.5, 11]),
    ],
    "right_leg": [
        cube("right_leg", "right_leg", [8, 0.8, 7], [10, 10.8, 9], ([9, 10.8, 8], 22.5)),
        cube("right_foot", "right_leg", [10.5, 0, 5], [15, 1.5, 11]),
    ],
    "top": [
        cube("hinge", "top", [5.5, 9, 6], [10.5, 11.5, 10]),
        cube("neck", "top", [7, 11.5, 7], [9, 12.5, 9]),
        cube("cradle_floor", "top", [4, 12.5, 6], [12, 14, 10]),
        cube("cradle_left", "top", [4, 14, 6], [6, 16, 10]),
        cube("cradle_right", "top", [10, 14, 6], [12, 16, 10]),
    ],
}


def save_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def make_textures():
    textures = {}
    destination = ASSETS / "textures/tcon_gun/tinker_gun_mount"
    destination.mkdir(parents=True, exist_ok=True)
    for part, grid in zip(PARTS, (LEFT, [row[::-1] for row in LEFT], TOP)):
        assert len(grid) == 16 and all(len(row) == 16 for row in grid)
        texture = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(grid):
            for x, pixel in enumerate(row):
                if pixel != ".":
                    texture.putpixel((x, y), PALETTE[pixel])
        assert all(r == g == b and a in (0, 255) for r, g, b, a in texture.get_flattened_data())
        u0, v0, u1, v1 = SAMPLE_UV[part]
        assert all(texture.getpixel((x, y))[3] == 255 for x in range(u0, u1) for y in range(v0, v1))
        texture.save(destination / (part + ".png"))
        textures[part] = texture
    return textures


def make_models(textures):
    combined = {"ambientocclusion": False, "textures": {}, "elements": []}
    for part in PARTS:
        texture_id = "miztinker:tcon_gun/tinker_gun_mount/" + part
        save_json(ASSETS / "models/tcon_gun/tinker_gun_mount" / (part + ".json"), {
            "ambientocclusion": False,
            "textures": {part: texture_id, "particle": texture_id},
            "elements": MODELS[part],
        })
        combined["textures"][part] = texture_id
        combined["elements"].extend(MODELS[part])
    combined["textures"]["particle"] = combined["textures"]["top"]
    save_json(ASSETS / "models/tcon_gun/tinker_gun_mount.json", combined)
    # Ready for the later tool registration: the three masks share the same 16x16 canvas.
    save_json(ASSETS / "models/item/tinker_gun_mount.json", {
        "loader": "tconstruct:tool", "parent": "forge:item/default-tool", "gui_light": "front",
        "textures": {part: "miztinker:tcon_gun/tinker_gun_mount/" + part for part in PARTS},
        "parts": [{"name": part, "index": index} for index, part in enumerate(PARTS)],
    })
    elements, groups, embedded = [], [], []
    for index, part in enumerate(PARTS):
        children = []
        for box in MODELS[part]:
            ident = str(uuid.uuid5(uuid.NAMESPACE_URL, "miztinker:tinker_gun_mount/" + box["name"]))
            element = {"name": box["name"], "type": "cube", "uuid": ident,
                       "from": box["from"], "to": box["to"], "box_uv": False,
                       "origin": [8, 0, 8], "faces": copy.deepcopy(box["faces"])}
            if "rotation" in box:
                rotation = box["rotation"]
                element["origin"] = rotation["origin"]
                element["rotation"] = [0, 0, rotation["angle"]]
            for face in element["faces"].values():
                face["texture"] = index
            elements.append(element)
            children.append(ident)
        groups.append({"name": part, "origin": [8, 0, 8], "children": children,
                       "uuid": str(uuid.uuid5(uuid.NAMESPACE_URL, "miztinker:tinker_gun_mount/group/" + part))})
        data = io.BytesIO()
        textures[part].save(data, format="PNG")
        embedded.append({"name": part + ".png", "id": str(index), "width": 16, "height": 16,
                         "uuid": str(uuid.uuid5(uuid.NAMESPACE_URL, "miztinker:tinker_gun_mount/texture/" + part)),
                         "mode": "bitmap", "saved": True,
                         "source": "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()})
    save_json(SOURCE / "tinker_gun_mount.bbmodel", {
        "meta": {"format_version": "4.10", "model_format": "free", "box_uv": False},
        "name": "Tinker Gun Mount", "model_identifier": "tinker_gun_mount",
        "resolution": {"width": 16, "height": 16}, "elements": elements, "outliner": groups,
        "textures": embedded,
    })


def transformed_vertices(box):
    x0, y0, z0 = box["from"]
    x1, y1, z1 = box["to"]
    vertices = [(x0,y0,z0),(x1,y0,z0),(x1,y1,z0),(x0,y1,z0),
                (x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)]
    rotation = box.get("rotation")
    if rotation:
        ox, oy, oz = rotation["origin"]
        angle = math.radians(rotation["angle"])
        c, s = math.cos(angle), math.sin(angle)
        vertices = [(ox + (x-ox)*c - (y-oy)*s, oy + (x-ox)*s + (y-oy)*c, z) for x,y,z in vertices]
    return vertices


def model_preview(textures, colors, width=360, height=350, yaw=-32):
    image = Image.new("RGBA", (width, height), (0,0,0,0))
    draw = ImageDraw.Draw(image)
    angle, pitch = math.radians(yaw), math.radians(18)
    def project(vertex):
        x,y,z = vertex
        x,z = x-8,z-8
        rx = x*math.cos(angle) + z*math.sin(angle)
        rz = -x*math.sin(angle) + z*math.cos(angle)
        sy = y*math.cos(pitch)-rz*math.sin(pitch)
        depth = y*math.sin(pitch)+rz*math.cos(pitch)
        return width/2 + rx*16, height-36-sy*16, depth
    # The front is positive Z; painter ordering uses the same cuboids as the runtime JSON.
    faces = [(0,3,2,1),(5,6,7,4),(4,7,3,0),(1,2,6,5),(4,0,1,5),(3,7,6,2)]
    polygons = []
    for part in PARTS:
        uv = SAMPLE_UV[part]
        region = list(textures[part].crop(tuple(uv)).get_flattened_data())
        gray = sum(p[0] for p in region)/len(region)/255
        base = tuple(int(c*gray) for c in colors[part])
        for box in MODELS[part]:
            vertices = transformed_vertices(box)
            for indices in faces:
                points = [vertices[i] for i in indices]
                a,b,c = points[:3]
                u = [b[i]-a[i] for i in range(3)]
                v = [c[i]-a[i] for i in range(3)]
                normal = [u[1]*v[2]-u[2]*v[1], u[2]*v[0]-u[0]*v[2], u[0]*v[1]-u[1]*v[0]]
                length = math.sqrt(sum(n*n for n in normal))
                normal = [n/length for n in normal]
                view = (-math.sin(angle)*math.cos(pitch), math.sin(pitch), math.cos(angle)*math.cos(pitch))
                if sum(n*d for n,d in zip(normal,view)) <= 0:
                    continue
                shade = 0.68 + max(0, sum(n*d for n,d in zip(normal,(-0.35,0.75,0.56))))*0.32
                projected = [project(p) for p in points]
                polygons.append((sum(p[2] for p in projected)/4, [(p[0],p[1]) for p in projected],
                                 tuple(int(c*shade) for c in base)+(255,)))
    for _,polygon,color in sorted(polygons, key=lambda p:p[0]):
        draw.polygon(polygon, fill=color)
        draw.line(polygon+[polygon[0]], fill=tuple(int(c*0.65) for c in color[:3])+(255,), width=1)
    return image


def make_preview(textures):
    destination = SOURCE / "preview"
    destination.mkdir(exist_ok=True)
    combined = Image.new("RGBA", (16,16), (0,0,0,0))
    for part in PARTS:
        combined.alpha_composite(textures[part])
    combined.save(destination / "combined_grayscale.png")
    image = Image.new("RGB", (1040,650), (28,32,39))
    draw = ImageDraw.Draw(image)
    font_path = Path("C:/Windows/Fonts/msyh.ttc")
    font = ImageFont.truetype(str(font_path), 19)
    small = ImageFont.truetype(str(font_path), 15)
    title = ImageFont.truetype(str(font_path), 28)
    draw.text((30,20), "匠魂枪架  Tinker Gun Mount", font=title, fill=(237,240,245))
    draw.text((31,64), "双脚支架 · 左脚 / 右脚 / 顶端各自使用一份材料", font=small, fill=(170,182,195))
    gray_colors = {part:(255,255,255) for part in PARTS}
    material_colors = {"left_leg":(210,219,231), "right_leg":(238,151,94), "top":(80,153,236)}
    for x,colors,label in ((5,gray_colors,"三维模型 / 灰度"),(355,material_colors,"三份材料独立着色示例")):
        render = model_preview(textures,colors)
        image.paste(render,(x,112),render)
        draw.text((x+60,108),label,font=font,fill=(222,229,237))
    render = model_preview(textures,gray_colors,300,300,yaw=0)
    image.paste(render,(724,127),render)
    draw.text((792,108),"正面",font=font,fill=(222,229,237))
    labels = ("0 左支脚","1 右支脚","2 顶端","三张叠合")
    for i,(texture,label) in enumerate(zip([textures[p] for p in PARTS]+[combined],labels)):
        x,y = 92+i*238,467
        for py in range(0,128,8):
            for px in range(0,128,8):
                c = (57,64,74) if ((px+py)//8)%2 else (45,52,62)
                draw.rectangle((x+px,y+py,x+px+7,y+py+7),fill=c)
        enlarged = texture.resize((128,128),Image.Resampling.NEAREST)
        image.paste(enlarged,(x,y),enlarged)
        draw.text((x,y+137),label+" 16×16",font=small,fill=(204,215,229))
    image.save(destination / "tinker_gun_mount.png")


if __name__ == "__main__":
    textures = make_textures()
    make_models(textures)
    make_preview(textures)
    print("Generated 3 independent grayscale 16x16 masks, 9-cuboid bipod, Blockbench source and preview.")

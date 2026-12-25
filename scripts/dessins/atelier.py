"""Atelier 3D de Klémo : formes douces (champs de distance), pelage et lumière, communs à Léo, au décor et aux cartes."""
import math
import bpy
import numpy as np
from skimage import measure

RNG = np.random.default_rng(7)


def srgb(h, a=1.0):
    h = h.lstrip('#')
    c = np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)]) / 255
    return (*np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4), a)


# ---- Champs de distance : p est un tableau (..., 3) ----

def ellipsoid(p, c, r):
    q = (p - np.array(c)) / np.array(r)
    k0 = np.linalg.norm(q, axis=-1)
    k1 = np.linalg.norm(q / np.array(r), axis=-1)
    return np.where(k1 > 1e-9, k0 * (k0 - 1) / np.maximum(k1, 1e-9), -min(r))


def round_cone(p, a, b, ra, rb):
    a, b = np.array(a, float), np.array(b, float)
    ab = b - a
    t = np.clip(((p - a) @ ab) / (ab @ ab), 0, 1)
    return np.linalg.norm(p - (a + t[..., None] * ab), axis=-1) - (ra + (rb - ra) * t)


def tube(p, points, radii):
    d = None
    for (a, b), (ra, rb) in zip(zip(points, points[1:]), zip(radii, radii[1:])):
        e = round_cone(p, a, b, ra, rb)
        d = e if d is None else np.minimum(d, e)
    return d


def union(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def carve(a, b, k):
    h = np.clip(0.5 - 0.5 * (a + b) / k, 0, 1)
    return a + (-b - a) * h + k * h * (1 - h)


def curve(points, radii, n=40):
    """Une ligne lisse passant par les points (Catmull-Rom), avec son épaisseur."""
    pts = np.column_stack([np.array(points, float), np.array(radii, float)])
    pts = np.vstack([2 * pts[0] - pts[1], pts, 2 * pts[-1] - pts[-2]])
    out = []
    for i in range(1, len(pts) - 2):
        p0, p1, p2, p3 = pts[i - 1:i + 3]
        for t in np.linspace(0, 1, n // (len(pts) - 3), endpoint=False):
            out.append(0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t ** 3))
    out = np.array(out + [pts[-2]])
    return [tuple(q[:3]) for q in out], [max(q[3], 0.05) for q in out]


# ---- Maillages ----

def mesh_from_field(name, field, lo, hi, step, scale=0.01, smooth=True):
    lo, hi = np.array(lo, float), np.array(hi, float)
    axes = [np.arange(l, h + step, step) for l, h in zip(lo, hi)]
    grid = np.stack(np.meshgrid(*axes, indexing='ij'), axis=-1).astype(np.float32)
    v, f, _, _ = measure.marching_cubes(field(grid), 0.0, spacing=(step,) * 3)
    v = v + lo
    me = bpy.data.meshes.new(name)
    me.from_pydata((v * scale).tolist(), [], f[:, ::-1].tolist())
    me.update()
    if smooth:
        me.polygons.foreach_set('use_smooth', np.ones(len(me.polygons), bool))
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)
    return ob


def arrays(ob):
    me = ob.data
    v = np.empty(len(me.vertices) * 3, np.float32)
    me.vertices.foreach_get('co', v)
    me.calc_loop_triangles()
    t = np.empty(len(me.loop_triangles) * 3, np.int32)
    me.loop_triangles.foreach_get('vertices', t)
    return v.reshape(-1, 3), t.reshape(-1, 3)


def scatter(ob, count, weight=None):
    """Des points au hasard sur la surface, avec leur normale."""
    v, t = arrays(ob)
    a, b, c = v[t[:, 0]], v[t[:, 1]], v[t[:, 2]]
    n = np.cross(b - a, c - a)
    area = np.linalg.norm(n, axis=1)
    w = area.copy()
    if weight is not None:
        w *= weight((a + b + c) / 3, n / np.maximum(area, 1e-12)[:, None])
    i = RNG.choice(len(t), count, p=w / w.sum())
    r1, r2 = np.sqrt(RNG.random(count)), RNG.random(count)
    pos = (1 - r1)[:, None] * a[i] + (r1 * (1 - r2))[:, None] * b[i] + (r1 * r2)[:, None] * c[i]
    return pos, (n / np.maximum(area, 1e-12)[:, None])[i]


def unit(v):
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)


def fur(name, ob, count, length, color, comb, material, stand=0.55, root=0.0045, tip=0.0008, wild=0.18, weight=None, points=5, bend=0.5):
    """Pelage : `length`, `color` et `comb` sont des fonctions de la position (et de la normale)."""
    pos, nor = scatter(ob, count, weight)
    if (nor * unit(pos - pos.mean(0))).sum(1).mean() < 0:
        nor = -nor
    size = length(pos, nor) * (0.75 + 0.5 * RNG.random(count))
    flow = comb(pos, nor)
    flow = unit(flow - (flow * nor).sum(1, keepdims=True) * nor)
    start = unit(nor * stand + flow * (1 - stand) + RNG.normal(0, wild, (count, 3)))
    ts = np.linspace(0, 1, points)
    co = np.stack([pos + size[:, None] * (start * t + flow * bend * (1 - stand) * t * t - np.array([0, 0, 0.10]) * t * t) for t in ts], axis=1)
    cu = bpy.data.hair_curves.new(name)
    cu.add_curves([points] * count)
    cu.points.foreach_set('position', co.reshape(-1).astype(np.float32))
    rad = np.tile(root + (tip - root) * ts ** 1.4, count).astype(np.float32)
    cu.points.foreach_set('radius', rad)
    at = cu.attributes.new('teinte', 'FLOAT_COLOR', 'CURVE')
    col = color(pos, nor)
    col = np.column_stack([np.clip(col * (0.9 + 0.2 * RNG.random((count, 1))), 0, 1), np.ones(count)])
    at.data.foreach_set('color', col.reshape(-1).astype(np.float32))
    o = bpy.data.objects.new(name, cu)
    bpy.context.collection.objects.link(o)
    cu.materials.append(material)
    return o


# ---- Matières ----

def material(name, color=(1, 1, 1, 1), rough=0.5, metal=0.0, coat=0.0, sheen=0.0, sss=0.0, emit=None, power=1.0, attribute=None, spec=0.5, sss_scale=0.05):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = color
    b.inputs['Roughness'].default_value = rough
    b.inputs['Metallic'].default_value = metal
    b.inputs['Coat Weight'].default_value = coat
    b.inputs['Coat Roughness'].default_value = 0.08
    b.inputs['Sheen Weight'].default_value = sheen
    b.inputs['Specular IOR Level'].default_value = spec
    if sss:
        b.inputs['Subsurface Weight'].default_value = sss
        b.inputs['Subsurface Scale'].default_value = sss_scale
        b.inputs['Subsurface Radius'].default_value = (1.0, 0.6, 0.4)
    if emit is not None:
        b.inputs['Emission Color'].default_value = emit
        b.inputs['Emission Strength'].default_value = power
    if attribute:
        a = m.node_tree.nodes.new('ShaderNodeAttribute')
        a.attribute_name = attribute
        m.node_tree.links.new(a.outputs['Color'], b.inputs['Base Color'])
    return m


def paint(ob, color, name='teinte'):
    """Une couleur par sommet, fonction de la position."""
    v, _ = arrays(ob)
    at = ob.data.attributes.new(name, 'FLOAT_COLOR', 'POINT')
    col = np.column_stack([np.clip(color(v), 0, 1), np.ones(len(v))])
    at.data.foreach_set('color', col.reshape(-1).astype(np.float32))


def blend(a, b, t):
    t = np.clip(t, 0, 1)[:, None]
    return np.array(a)[:3] * (1 - t) + np.array(b)[:3] * t


def step(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def ball(name, c, r, mat, rot=(0, 0, 0)):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=64, ring_count=32, location=c, rotation=rot)
    o = bpy.context.object
    o.name = name
    o.scale = r if hasattr(r, '__len__') else (r,) * 3
    bpy.ops.object.shade_smooth()
    o.data.materials.append(mat)
    return o


# ---- Scène ----

def scene(width, height, samples, transparent=True, exposure=0.0, look='Khronos PBR Neutral'):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    sc.render.engine = 'CYCLES'
    sc.cycles.device = 'CPU'
    sc.cycles.samples = samples
    sc.cycles.use_adaptive_sampling = True
    sc.cycles.adaptive_threshold = 0.02
    sc.cycles.use_denoising = True
    sc.cycles.max_bounces = 6
    sc.cycles.transparent_max_bounces = 8
    sc.render.resolution_x, sc.render.resolution_y = width, height
    sc.render.film_transparent = transparent
    sc.render.image_settings.file_format = 'PNG'
    sc.render.image_settings.color_mode = 'RGBA'
    sc.view_settings.view_transform = look
    sc.view_settings.exposure = exposure
    sc.render.threads_mode = 'FIXED'
    sc.render.threads = 4
    w = bpy.data.worlds.new('ciel')
    sc.world = w
    w.use_nodes = True
    return sc


def world(top, bottom, strength):
    """Une lumière d'ambiance : bleutée en haut, chaude en bas."""
    nt = bpy.context.scene.world.node_tree
    nt.nodes.clear()
    out, bg = nt.nodes.new('ShaderNodeOutputWorld'), nt.nodes.new('ShaderNodeBackground')
    co, sep, ramp = nt.nodes.new('ShaderNodeTexCoord'), nt.nodes.new('ShaderNodeSeparateXYZ'), nt.nodes.new('ShaderNodeValToRGB')
    mp = nt.nodes.new('ShaderNodeMapRange')
    mp.inputs[1].default_value, mp.inputs[2].default_value = -1, 1
    ramp.color_ramp.elements[0].color, ramp.color_ramp.elements[1].color = bottom, top
    nt.links.new(co.outputs['Generated'], sep.inputs[0])
    nt.links.new(sep.outputs['Z'], mp.inputs[0])
    nt.links.new(mp.outputs[0], ramp.inputs[0])
    nt.links.new(ramp.outputs[0], bg.inputs[0])
    bg.inputs[1].default_value = strength
    nt.links.new(bg.outputs[0], out.inputs[0])


def lamp(loc, target, size, power, color=(1, 1, 1)):
    from mathutils import Vector
    li = bpy.data.lights.new('lampe', 'AREA')
    li.size, li.energy, li.color = size, power, color[:3]
    o = bpy.data.objects.new('lampe', li)
    o.location = loc
    o.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
    bpy.context.collection.objects.link(o)
    return o


def ortho(center, scale, distance=20):
    ca = bpy.data.cameras.new('camera')
    ca.type, ca.ortho_scale = 'ORTHO', scale
    o = bpy.data.objects.new('camera', ca)
    o.location = (center[0], -distance, center[1])
    o.rotation_euler = (math.pi / 2, 0, 0)
    bpy.context.collection.objects.link(o)
    bpy.context.scene.camera = o
    return o


def render(path, show=None):
    """`show` : les seuls objets que la caméra voit ; les autres gardent leur ombre et leur reflet."""
    for o in bpy.data.objects:
        if o.type in ('MESH', 'CURVES', 'CURVE', 'FONT'):
            o.visible_camera = show is None or any(o.name.startswith(s) for s in show)
    bpy.context.scene.render.filepath = path
    bpy.ops.render.render(write_still=True)

"""Generates the astronaut helmet launcher icon as SVG previews and Android vector drawables.

Usage: python3 -I helmet.py <out dir> [<res dir>]
"""
import sys
from pathlib import Path

OUT = Path(sys.argv[1])
RES = Path(sys.argv[2]) if len(sys.argv) > 2 else None
OUT.mkdir(parents=True, exist_ok=True)


def circle(cx, cy, r):
    return f"M{cx - r:g},{cy:g}a{r:g},{r:g} 0 1,0 {2 * r:g},0a{r:g},{r:g} 0 1,0 {-2 * r:g},0Z"


def rrect(x, y, w, h, r):
    return (f"M{x + r:g},{y:g}H{x + w - r:g}Q{x + w:g},{y:g} {x + w:g},{y + r:g}V{y + h - r:g}"
            f"Q{x + w:g},{y + h:g} {x + w - r:g},{y + h:g}H{x + r:g}Q{x:g},{y + h:g} {x:g},{y + h - r:g}"
            f"V{y + r:g}Q{x:g},{y:g} {x + r:g},{y:g}Z")


def sparkle(cx, cy, s):
    k = s * .12
    return (f"M{cx:g},{cy - s:g}C{cx + k:g},{cy - k:g} {cx + k:g},{cy - k:g} {cx + s:g},{cy:g}"
            f"C{cx + k:g},{cy + k:g} {cx + k:g},{cy + k:g} {cx:g},{cy + s:g}"
            f"C{cx - k:g},{cy + k:g} {cx - k:g},{cy + k:g} {cx - s:g},{cy:g}"
            f"C{cx - k:g},{cy - k:g} {cx - k:g},{cy - k:g} {cx:g},{cy - s:g}Z")


def lin(x1, y1, x2, y2, *stops):
    return ("linear", (x1, y1, x2, y2), stops)


def rad(cx, cy, r, *stops):
    return ("radial", (cx, cy, r), stops)


# ---- Geometry (viewport 108 x 108, safe circle radius 33 around 54,54) ----
SHELL = ("M54,23C70.5,23 81,35 81,51C81,61.5 76.5,69.5 69,74.5C64.5,77.5 59.5,78.5 54,78.5"
         "C48.5,78.5 43.5,77.5 39,74.5C31.5,69.5 27,61.5 27,51C27,35 37.5,23 54,23Z")
COLLAR = "M33,73C33,69.5 42,67 54,67C66,67 75,69.5 75,73L75,79C75,83 66,85.5 54,85.5C42,85.5 33,83 33,79Z"
RIM = "M54,31C67.5,31 77,38 77,49.5C77,59.5 71,68.5 54,68.5C37,68.5 31,59.5 31,49.5C31,38 40.5,31 54,31Z"
VISOR = "M54,34C65.5,34 74,40 74,49.5C74,58 69,65.5 54,65.5C39,65.5 34,58 34,49.5C34,40 42.5,34 54,34Z"
PLANET = "M22,80C27,65 40,60 54,60C68,60 81,65 86,80Z"
# The reflected rocket nose: its flanks are the legs of the A, the seam to the body is the crossbar.
NOSE = "M54,38.5C49.8,44.5 46.8,52 45.2,68L62.8,68C61.2,52 58.2,44.5 54,38.5Z"
FLANK_LEFT = "M54,38.5C49.8,44.5 46.8,52 45.2,68"
FLANK_RIGHT = "M54,38.5C58.2,44.5 61.2,52 62.8,68"
SEAM = "M44,52.6Q54,55.6 64,52.6"
PORTHOLE = circle(54, 59.4, 2.1)
# Regions above and below the seam, used to split the rocket in the one colour mask.
ABOVE_SEAM = "M30,28H78V51.9Q54,54.9 30,51.9Z"
BELOW_SEAM = "M30,53.3Q54,56.3 78,53.3V80H30Z"
# A visor lock at the lower right: it crosses the rim like the tail of a Q.
TAIL = "M69.1,60.1L76.2,67.2"
TAIL_SHINE = "M70.3,59.9L75.9,65.5"
PIVOT = circle(69.7, 60.7, 1.7)
# In the one colour mask the tail is a slot cut out of the shell. The clip keeps everything except the slot:
# the slot runs against the outer rectangle, so the default non-zero rule leaves it out.
TAIL_SLOT = ("M67.802,56.398A1.7,1.7 0 0,0 65.398,58.802L73.998,67.402A1.7,1.7 0 0,0 76.402,64.998Z")
WITHOUT_SLOT = "M0,0H108V108H0Z" + TAIL_SLOT
GLASS_SHEEN = "M31,53C38,41 50,34 66,31.6L69.5,34.6C55,37 44,44 35.6,56.4Z"
EAR_L = rrect(23, 43, 8, 16, 3.6)
EAR_R = rrect(77, 43, 8, 16, 3.6)

BACKGROUND = [
    dict(d="M0,0H108V108H0Z", fill=rad(54, 42, 72, (0, "#2E2A6B", 1), (.55, "#17173A", 1), (1, "#0D0E22", 1))),
    *[dict(d=circle(x, y, r), fill="#FFFFFF", alpha=a) for x, y, r, a in [
        (25, 29, .9, .8), (84, 25, 1.1, .9), (90, 61, .7, .55), (19, 63, .8, .6),
        (29, 89, 1.0, .7), (81, 88, .8, .6), (65, 15, .7, .5), (39, 17, .6, .45), (93, 43, .6, .5)]],
    dict(d=sparkle(86.5, 36, 2.2), fill="#FFD476", alpha=.85),
]

FOREGROUND = [
    # Neck ring behind the shell.
    dict(d=COLLAR, fill=lin(54, 67, 54, 85.5, (0, "#C3B4FA", 1), (1, "#6A55C4", 1))),
    dict(d="M36.5,75.2C40.5,72.4 47,71 54,71C61,71 67.5,72.4 71.5,75.2", stroke="#F1ECFF", sw=1.3, alpha=.55),
    # Communication units on both sides.
    dict(d=EAR_L, fill=lin(23, 43, 31, 59, (0, "#B7AAF6", 1), (1, "#7360CF", 1))),
    dict(d=EAR_R, fill=lin(77, 43, 85, 59, (0, "#B7AAF6", 1), (1, "#7360CF", 1))),
    dict(d=circle(26.6, 51, 1.6), fill="#A0FFD8"),
    dict(d=circle(81.4, 51, 1.6), fill="#A0FFD8"),
    # Helmet shell, lit from the upper left.
    dict(d=SHELL, fill=lin(36, 25, 76, 78, (0, "#FFFFFF", 1), (.5, "#E1D8FF", 1), (1, "#A592EC", 1)),
         stroke="#3E2F8F", sw=.9, stroke_alpha=.35),
    dict(d="M36.4,37.5C39.6,31 45.6,27.2 52.2,26.6", stroke="#FFFFFF", sw=2.3, alpha=.95),
    # Helmet lamp.
    dict(d=circle(54, 27.3, 1.45), fill="#A0FFD8"),
    # Visor frame and glass.
    dict(d=RIM, fill=lin(54, 31, 54, 68.5, (0, "#7A65D6", 1), (1, "#33257A", 1))),
    dict(d=VISOR, fill=lin(54, 34, 54, 65.5, (0, "#30267A", 1), (.6, "#1A1348", 1), (1, "#0E0A2C", 1))),
    # Everything reflected in the visor: a planet whose horizon is the crossbar, two glints that are the legs of the A.
    dict(clip=VISOR, children=[
        dict(d=PLANET, fill=lin(54, 60, 54, 70, (0, "#A0FFD8", .34), (1, "#3BB7A6", .1))),
        # A solid rocket, close to the colour of the glass so that it only shows as a reflection.
        dict(d=NOSE, fill=lin(54, 38.5, 54, 66, (0, "#3A308C", 1), (.55, "#261E62", 1), (1, "#181243", 1))),
        dict(clip=NOSE, children=[dict(d=SEAM, stroke="#B2A6F7", sw=1.35, alpha=.72)]),
        dict(d=PORTHOLE, fill="#160F3E", stroke="#7C70D2", sw=.7, stroke_alpha=.36),
        dict(d=circle(53.3, 58.7, .45), fill="#A0FFD8", alpha=.4),
        dict(d=FLANK_LEFT, stroke=lin(54, 38.5, 47, 64, (0, "#C6BBFF", .85), (.7, "#AEA2F6", .55), (1, "#9C8FF0", .25)), sw=1.4),
        dict(d=FLANK_RIGHT, stroke=lin(54, 38.5, 61, 64, (0, "#B3A7F8", .72), (.7, "#9D91EE", .42), (1, "#8A7CE0", .18)), sw=1.2),
        dict(d=circle(54, 39.3, .6), fill="#EDE8FF", alpha=.6),
        dict(d=GLASS_SHEEN, fill="#FFFFFF", alpha=.06),
        dict(d=circle(45.5, 46.5, .6), fill="#FFFFFF", alpha=.7),
        dict(d=circle(69.2, 51.5, .55), fill="#FFFFFF", alpha=.6),
        dict(d=sparkle(66.2, 41.4, 3.1), fill="#FFD476"),
    ]),
    # The lock that turns the round visor into a Q.
    dict(d=TAIL, stroke=lin(69.1, 60.1, 76.2, 67.2, (0, "#8F7BE6", 1), (1, "#3B2C86", 1)), sw=3.8),
    dict(d=TAIL_SHINE, stroke="#FFFFFF", sw=.8, alpha=.38),
    dict(d=PIVOT, fill=lin(68, 59, 71.4, 62.4, (0, "#D9D0FF", 1), (1, "#8C79E2", 1)), stroke="#33257A", sw=.6, stroke_alpha=.6),
]

# One colour silhouette for themed icons and the notification: shell with the visor cut out, A and horizon inside.
MASK = [
    dict(clip=WITHOUT_SLOT, children=[dict(d=SHELL + VISOR, fill="#FFFFFF", even_odd=True)]),
    dict(d="M37.6,77.2C40.8,78.9 47,80.4 54,80.4C61,80.4 67.2,78.9 70.4,77.2L75,77.2L75,79C75,83 66,85.5 54,85.5"
           "C42,85.5 33,83 33,79L33,77.2Z", fill="#FFFFFF"),
    dict(d=EAR_L, fill="#FFFFFF"),
    dict(d=EAR_R, fill="#FFFFFF"),
    dict(clip=VISOR, children=[
        dict(clip=ABOVE_SEAM, children=[dict(d=NOSE, fill="#FFFFFF")]),
        dict(clip=BELOW_SEAM, children=[dict(d=NOSE + PORTHOLE, fill="#FFFFFF", even_odd=True)]),
    ]),
]


# ---- SVG ----
class Svg:
    def __init__(self):
        self.defs = []
        self.n = 0

    def paint(self, p, opacity_attr):
        if isinstance(p, str):
            return p
        self.n += 1
        gid = f"g{self.n}"
        kind, geo, stops = p
        st = "".join(f'<stop offset="{o}" stop-color="{c}" stop-opacity="{a}"/>' for o, c, a in stops)
        if kind == "linear":
            x1, y1, x2, y2 = geo
            self.defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{st}</linearGradient>')
        else:
            cx, cy, r = geo
            self.defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{cx}" cy="{cy}" r="{r}">{st}</radialGradient>')
        return f"url(#{gid})"

    def items(self, items):
        out = []
        for it in items:
            if "clip" in it:
                self.n += 1
                cid = f"c{self.n}"
                self.defs.append(f'<clipPath id="{cid}"><path d="{it["clip"]}"/></clipPath>')
                out.append(f'<g clip-path="url(#{cid})">{self.items(it["children"])}</g>')
                continue
            a = it.get("alpha", 1)
            attrs = [f'd="{it["d"]}"']
            if "fill" in it:
                attrs.append(f'fill="{self.paint(it["fill"], a)}" fill-opacity="{a}"')
                if it.get("even_odd"):
                    attrs.append('fill-rule="evenodd"')
            else:
                attrs.append('fill="none"')
            if "stroke" in it:
                sa = it.get("stroke_alpha", a if "fill" not in it else 1)
                attrs.append(f'stroke="{self.paint(it["stroke"], sa)}" stroke-width="{it["sw"]}" stroke-opacity="{sa}" '
                             f'stroke-linecap="round" stroke-linejoin="round"')
            out.append(f'<path {" ".join(attrs)}/>')
        return "".join(out)


def svg(layers, size=108, scale=1.0):
    s = Svg()
    body = ""
    for items, sc in layers:
        inner = s.items(items)
        if sc != 1.0:
            inner = f'<g transform="translate(54,54) scale({sc}) translate(-54,-54)">{inner}</g>'
        body += inner
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">'
            f'<defs>{"".join(s.defs)}</defs>{body}</svg>')


# ---- Android vector drawable ----
def argb(c, a):
    return f"#{round(a * 255):02X}{c[1:].upper()}"


def vd_paint(name, p, indent):
    kind, geo, stops = p
    pad = " " * indent
    items = "".join(f'\n{pad}        <item android:offset="{o}" android:color="{argb(c, a)}"/>' for o, c, a in stops)
    if kind == "linear":
        x1, y1, x2, y2 = geo
        head = f'android:type="linear" android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}"'
    else:
        cx, cy, r = geo
        head = f'android:type="radial" android:centerX="{cx}" android:centerY="{cy}" android:gradientRadius="{r}"'
    return (f'\n{pad}    <aapt:attr name="android:{name}">\n{pad}      <gradient {head}>{items}\n'
            f'{pad}      </gradient>\n{pad}    </aapt:attr>')


def vd_items(items, indent):
    pad = " " * indent
    out = []
    for it in items:
        if "clip" in it:
            out.append(f'{pad}<group>\n{pad}  <clip-path android:pathData="{it["clip"]}"/>\n'
                       f'{vd_items(it["children"], indent + 2)}\n{pad}</group>')
            continue
        a = it.get("alpha", 1)
        attrs = [f'android:pathData="{it["d"]}"']
        children = ""
        if "fill" in it:
            if isinstance(it["fill"], str):
                attrs.append(f'android:fillColor="{it["fill"]}"')
            else:
                children += vd_paint("fillColor", it["fill"], indent)
            if a != 1:
                attrs.append(f'android:fillAlpha="{a}"')
            if it.get("even_odd"):
                attrs.append('android:fillType="evenOdd"')
        if "stroke" in it:
            sa = it.get("stroke_alpha", a if "fill" not in it else 1)
            if isinstance(it["stroke"], str):
                attrs.append(f'android:strokeColor="{it["stroke"]}"')
            else:
                children += vd_paint("strokeColor", it["stroke"], indent)
            attrs.append(f'android:strokeWidth="{it["sw"]}" android:strokeLineCap="round" android:strokeLineJoin="round"')
            if sa != 1:
                attrs.append(f'android:strokeAlpha="{sa}"')
        joined = f"\n{pad}    ".join(attrs)
        if children:
            out.append(f'{pad}<path\n{pad}    {joined}>{children}\n{pad}</path>')
        else:
            out.append(f'{pad}<path\n{pad}    {joined}/>')
    return "\n".join(out)


def vd(items, size=108, viewport=108, scale=1.0, shift=0.0, comment=""):
    body = vd_items(items, 4)
    group_attrs = []
    if scale != 1.0:
        group_attrs.append(f'android:pivotX="54" android:pivotY="54" android:scaleX="{scale}" android:scaleY="{scale}"')
    if shift:
        group_attrs.append(f'android:translateX="{shift}" android:translateY="{shift}"')
    head = (f'<?xml version="1.0" encoding="utf-8"?>\n'
            f'{comment}<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    xmlns:aapt="http://schemas.android.com/aapt"\n'
            f'    android:width="{size}dp" android:height="{size}dp"\n'
            f'    android:viewportWidth="{viewport}" android:viewportHeight="{viewport}">\n')
    return head + f'  <group {" ".join(group_attrs)}>\n{body}\n  </group>\n</vector>\n'


FG_SCALE = .87
(OUT / "icon.svg").write_text(svg([(BACKGROUND, 1.0), (FOREGROUND, FG_SCALE)]))
(OUT / "foreground.svg").write_text(svg([(FOREGROUND, FG_SCALE)]))
(OUT / "mask.svg").write_text(svg([(MASK, FG_SCALE)]))
(OUT / "mask-tight.svg").write_text(svg([(MASK, 1.0)]).replace('viewBox="0 0 108 108"', 'viewBox="22 22 64 64"'))

if RES:
    note = "<!-- Generated by tools/icon/helmet.py: astronaut helmet, the visor reflects a rocket nose that reads as a subtle A, a visor lock turns the rim into a Q. -->\n"
    (RES / "drawable" / "allgorithmus.xml").write_text(vd(FOREGROUND, scale=FG_SCALE, comment=note))
    (RES / "drawable" / "allgorithmus_background.xml").write_text(vd(BACKGROUND, comment=note))
    (RES / "drawable" / "allgorithmus_mask.xml").write_text(vd(MASK, scale=FG_SCALE, comment=note))
    (RES / "drawable" / "allgorithmus_note.xml").write_text(vd(MASK, size=24, viewport=64, shift=-22, comment=note))
print("ok")

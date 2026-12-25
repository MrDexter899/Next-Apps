#!/usr/bin/env python3
"""Draws the family icons. One shape and palette, one simple symbol per app.

Run after changing a symbol:  python3 tools/icons.py
Writes look/icons/<app>/: foreground.xml, monochrome.xml, icon.svg
(tools/icons_png.js then turns the SVG files into PNG).
"""
import pathlib

BG_TOP, BG_BOTTOM = "#1F4A5A", "#0C222C"
SYMBOL, ACCENT = "#F6E7CB", "#FF9166"
OUT = pathlib.Path(__file__).resolve().parent.parent / "look" / "icons"

# s = stroke, f = fill, then symbol (S) or accent (A) colour, then the path on
# a 108 x 108 canvas. Everything stays inside the 66-wide safe circle.
S, A = SYMBOL, ACCENT
ICONS = {
    "rotation": [("s", S, "M35,38 L73,38 L73,77 L35,77 Z M35,50 L73,50 M45,31 L45,38 M63,31 L63,38"),
                 ("f", A, "M58,58 L66,58 L66,70 L58,70 Z")],
    "weather": [("s", A, "M60,41 A9,9 0 0 1 72,52 M62,31 L62,31.1 M73.5,35.5 L73.5,35.6 M79,46 L79,46.1"),
                ("s", S, "M42,75 A10,10 0 0 1 42,55 A13,13 0 0 1 66,54 A10.5,10.5 0 0 1 67,75 Z")],
    "store": [("s", S, "M35,44 L73,44 L70,78 L38,78 Z M45,44 A9,9 0 0 1 63,44"),
              ("s", A, "M54,52 L54,68 M47,62 L54,69 L61,62")],
    "vault": [("s", S, "M35,50 L73,50 L73,78 L35,78 Z M43,50 L43,42 A11,11 0 0 1 65,42 L65,50"),
              ("s", A, "M54,61 L54,68")],
    "auth": [("s", S, "M54,28 L75,36 L75,54 C75,67 66,75 54,80 C42,75 33,67 33,54 L33,36 Z"),
             ("s", A, "M45,54 L52,61 L64,47")],
    "keyboard": [("s", S, "M31,40 L77,40 L77,70 L31,70 Z M41,50 L41,50.1 M54,50 L54,50.1 M67,50 L67,50.1"),
                 ("s", A, "M44,60 L64,60")],
    "clicker": [("s", A, "M36,44 A16,16 0 0 1 68,44"),
                ("s", S, "M52,76 L52,46 M52,46 L52,58 L68,62 C72,63 73,66 72,70 L70,79 L50,79 L40,66")],
    "share": [("s", S, "M34,45 L72,45 M63,36 L72,45 L63,54"), ("s", A, "M74,65 L36,65 M45,56 L36,65 L45,74")],
    "video": [("s", S, "M31,37 L77,37 L77,71 L31,71 Z"), ("f", A, "M48,46 L63,54 L48,62 Z")],
    "tube": [("s", S, "M54,29 A25,25 0 1 1 53.9,29 Z"), ("f", A, "M48,44 L64,54 L48,64 Z")],
    "music": [("s", S, "M45,71 L45,38 L71,32 L71,65"),
              ("f", A, "M48,71 A8,7 0 1 1 32,71 A8,7 0 1 1 48,71 Z M74,65 A8,7 0 1 1 58,65 A8,7 0 1 1 74,65 Z")],
    "rhythm": [("s", S, "M33,48 L33,60 M43.5,38 L43.5,70 M64.5,40 L64.5,68 M75,48 L75,60"),
               ("s", A, "M54,30 L54,78")],
    "down": [("s", A, "M54,30 L54,60 M43,50 L54,61 L65,50"), ("s", S, "M34,62 L34,76 L74,76 L74,62")],
    "torrent": [("s", S, "M37,42 L37,56 A17,17 0 0 0 71,56 L71,42"),
                ("s", A, "M37,31 L37,33 M71,31 L71,33")],
    "maps": [("s", S, "M54,80 C44,68 36,59 36,48 A18,18 0 0 1 72,48 C72,59 64,68 54,80 Z"),
             ("f", A, "M61,48 A7,7 0 1 1 47,48 A7,7 0 1 1 61,48 Z")],
    "mifi": [("s", S, "M31,48 A33,33 0 0 1 77,48 M40,58 A20,20 0 0 1 68,58"),
             ("f", A, "M59,70 A5,5 0 1 1 49,70 A5,5 0 1 1 59,70 Z")],
    "web": [("s", S, "M32,34 L50,34 L50,52 L32,52 Z M58,56 L76,56 L76,74 L58,74 Z M32,60 L50,60 L50,74 L32,74 Z"),
            ("s", A, "M58,34 L76,34 L76,48 L58,48 Z")],
}
HEAD = ('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" '
        'android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n')


def vector(parts, mono=False):
    out = [HEAD]
    for kind, colour, path in parts:
        colour = "#FFFFFF" if mono else colour
        if kind == "s":
            out.append(f'  <path android:strokeColor="{colour}" android:strokeWidth="6" android:strokeLineCap="round" '
                       f'android:strokeLineJoin="round" android:fillColor="#00000000" android:pathData="{path}"/>\n')
        else:
            out.append(f'  <path android:fillColor="{colour}" android:pathData="{path}"/>\n')
    return "".join(out) + "</vector>\n"


def svg(parts):
    body = "".join(
        f'<path d="{p}" fill="none" stroke="{c}" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/>'
        if k == "s" else f'<path d="{p}" fill="{c}"/>' for k, c, p in parts)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72"><defs><linearGradient id="g" x1="0" y1="0" '
            f'x2="0" y2="1"><stop offset="0" stop-color="{BG_TOP}"/><stop offset="1" stop-color="{BG_BOTTOM}"/>'
            f'</linearGradient></defs><rect x="18" y="18" width="72" height="72" rx="20" fill="url(#g)"/>{body}</svg>\n')


if __name__ == "__main__":
    for app, parts in ICONS.items():
        d = OUT / app
        d.mkdir(parents=True, exist_ok=True)
        (d / "foreground.xml").write_text(vector(parts))
        (d / "monochrome.xml").write_text(vector(parts, mono=True))
        (d / "icon.svg").write_text(svg(parts))
    print(len(ICONS), "icons")

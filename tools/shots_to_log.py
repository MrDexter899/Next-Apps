"""Prints small copies of the test pictures as text, so they can be read from the log alone."""
import base64, io, pathlib, sys
from PIL import Image
for f in sorted(pathlib.Path(sys.argv[1]).glob("*.png"))[:12]:
    try:
        im = Image.open(f).convert("RGB")
    except Exception as e:
        print(f"bad picture {f.name}: {e}"); continue
    im.thumbnail((400, 860))
    out = io.BytesIO(); im.save(out, "WEBP", quality=60)
    print(f"PICTURE {f.stem} {base64.b64encode(out.getvalue()).decode()}")

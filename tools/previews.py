"""Turn preview/*.rgba (written by PreviewTest) into PNG files, and update the launcher icon."""
import pathlib, struct
from PIL import Image

root = pathlib.Path(__file__).resolve().parent.parent
for f in (root / "preview").glob("*.rgba"):
    b = f.read_bytes(); wh, scale = struct.unpack(">II", b[:8]); w, h = wh >> 16, wh & 65535
    im = Image.frombytes("RGBA", (w, h), b[8:]).resize((w * scale, h * scale), Image.NEAREST)
    im.save(f.with_suffix(".png"))
    if f.stem == "ic_launcher":
        im.save(root / "app/src/main/res/mipmap-xxxhdpi/ic_launcher.png")

#!/usr/bin/env python3
"""Build the app icon set from the AI-generated emblem source.

Source: design/icon-source.png (generated with an image model, teal squircle
with a white Pi/heartbeat emblem). The white emblem is extracted by luminance,
placed on a clean full-bleed brand gradient and exported for Android (adaptive
layers, legacy mipmaps, monochrome, brand mark) and the web PWA.
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "design" / "icon-source.png"
OUT_MASTER = ROOT / "design" / "icon-1024.png"
RES = ROOT / "android" / "app" / "src" / "main" / "res"
WEB_PUBLIC = ROOT / "web" / "public"

C1 = np.array([0x0F, 0x76, 0x6E], dtype=np.float32) / 255.0  # deep teal
C2 = np.array([0x14, 0xB8, 0xA6], dtype=np.float32) / 255.0  # bright turquoise


def smoothstep(edge0, edge1, x):
    t = np.clip((x - edge0) / (edge1 - edge0), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def make_background(size: int) -> Image.Image:
    """Diagonal teal gradient with a soft glow in the upper-right corner."""
    y, x = np.mgrid[0:size, 0:size].astype(np.float32) / (size - 1)
    t = np.clip(0.52 * x + 0.48 * (1.0 - y), 0.0, 1.0)[..., None]
    rgb = C1 * (1.0 - t) + C2 * t

    # soft radial glow top-right
    dx = x - 0.92
    dy = y - 0.05
    glow = 0.26 * np.exp(-(dx * dx + dy * dy) / (2 * 0.36 * 0.36))
    rgb = rgb + (1.0 - rgb) * glow[..., None]

    # gentle darkening bottom-left for depth
    dx2 = x - 0.05
    dy2 = y - 0.95
    shade = 0.14 * np.exp(-(dx2 * dx2 + dy2 * dy2) / (2 * 0.45 * 0.45))
    rgb = rgb * (1.0 - shade[..., None])

    arr = np.clip(rgb * 255.0, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGB").convert("RGBA")


def extract_emblem(src: Image.Image) -> Image.Image:
    """White emblem on transparent background, cropped to its bounding box."""
    a = np.asarray(src.convert("RGB")).astype(np.float32) / 255.0
    mn = a.min(axis=2)
    # emblem is near-white (min channel ~0.7-0.9), background teal is ~0.2-0.3
    alpha = smoothstep(0.45, 0.74, mn)
    ys, xs = np.where(alpha > 0.5)
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    pad = 8
    x0, y0 = max(0, x0 - pad), max(0, y0 - pad)
    x1, y1 = min(alpha.shape[1] - 1, x1 + pad), min(alpha.shape[0] - 1, y1 + pad)
    sub = alpha[y0:y1 + 1, x0:x1 + 1]
    white = np.full((*sub.shape, 3), 255, dtype=np.uint8)
    rgba = np.dstack([white, (sub * 255.0).astype(np.uint8)])
    return Image.fromarray(rgba, "RGBA")


def compose_icon(background: Image.Image, emblem: Image.Image, width_ratio: float, shadow: bool = True) -> Image.Image:
    size = background.size[0]
    target_w = int(round(size * width_ratio))
    scale = target_w / emblem.size[0]
    target_h = int(round(emblem.size[1] * scale))
    big = emblem.resize((target_w, target_h), Image.LANCZOS)
    px = (size - target_w) // 2
    py = (size - target_h) // 2
    out = background.copy()

    if shadow:
        sh_alpha = big.getchannel("A").point(lambda v: int(v * 0.30))
        shadow_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        shadow_layer.paste((4, 30, 30, 255), (px, py + int(size * 0.016)), sh_alpha)
        shadow_layer = shadow_layer.filter(ImageFilter.GaussianBlur(size * 0.012))
        out = Image.alpha_composite(out, shadow_layer)

    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    layer.paste(big, (px, py), big)
    return Image.alpha_composite(out, layer)


def rounded_mask(size: int, radius_ratio: float) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    r = int(round(size * radius_ratio))
    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=r, fill=255)
    return mask


def circle_mask(size: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    d.ellipse([0, 0, size - 1, size - 1], fill=255)
    return mask


def save_png(img: Image.Image, path: Path, size: int | None = None):
    path.parent.mkdir(parents=True, exist_ok=True)
    if size is not None and img.size[0] != size:
        img = img.resize((size, size), Image.LANCZOS)
    img.save(path, "PNG", optimize=True)


def main():
    src = Image.open(SRC).convert("RGB")
    emblem = extract_emblem(src)
    print("emblem size:", emblem.size)

    bg = make_background(1024)
    master = compose_icon(bg, emblem, width_ratio=0.47, shadow=True)
    save_png(master, OUT_MASTER)
    print("master:", OUT_MASTER)

    # ---- Android ----
    # Adaptive layers (108dp viewport, emblem stays inside the 66% safe zone).
    fg = compose_icon(Image.new("RGBA", (1024, 1024), (0, 0, 0, 0)), emblem, 0.47, shadow=True)
    save_png(bg, RES / "drawable-nodpi" / "ic_launcher_bg.png", 1024)
    save_png(fg, RES / "drawable-nodpi" / "ic_launcher_fg.png", 1024)
    mono = compose_icon(Image.new("RGBA", (1024, 1024), (0, 0, 0, 0)), emblem, 0.47, shadow=False)
    save_png(mono, RES / "drawable-nodpi" / "ic_launcher_mono.png", 1024)

    # Brand mark (white emblem on transparent) for in-app headers.
    mark = emblem.resize((512, int(round(emblem.size[1] * 512 / emblem.size[0]))), Image.LANCZOS)
    save_png(mark, RES / "drawable-nodpi" / "ic_brand_mark.png")
    save_png(mark, WEB_PUBLIC / "brand-mark.png", 256)

    # Legacy launcher icons (rounded square / circle), densities mdpi..xxxhdpi.
    dens = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in dens.items():
        icon_round = master.copy()
        icon_round.putalpha(rounded_mask(1024, 0.23))
        save_png(icon_round, RES / f"mipmap-{name}" / "ic_launcher.png", px)
        round_img = master.copy()
        round_img.putalpha(circle_mask(1024))
        save_png(round_img, RES / f"mipmap-{name}" / "ic_launcher_round.png", px)

    # ---- Web PWA ----
    icon_any = master.copy()
    icon_any.putalpha(rounded_mask(1024, 0.23))
    save_png(icon_any, WEB_PUBLIC / "icon-512.png", 512)
    save_png(icon_any, WEB_PUBLIC / "icon-192.png", 192)
    save_png(master, WEB_PUBLIC / "icon-512-maskable.png", 512)

    print("done")


if __name__ == "__main__":
    main()

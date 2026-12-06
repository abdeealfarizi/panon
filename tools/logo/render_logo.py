"""Render logo Panon (sama dengan ikon adaptif di res/drawable) ke PNG untuk README.

Pemakaian:  python tools/logo/render_logo.py docs/logo.png
Butuh Pillow. Digambar 4x lebih besar lalu diperkecil supaya tepinya halus.
"""
import sys
from PIL import Image, ImageDraw, ImageFilter

OUT = sys.argv[1] if len(sys.argv) > 1 else "logo.png"
SIZE = 1024
SS = 4
N = SIZE * SS
U = N / 108.0  # satuan viewport ikon adaptif (108)


def radial(img, cx, cy, r, rgba):
    """Cahaya radial: warna di tengah memudar ke transparan di jari-jari r."""
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(glow)
    steps = 120
    for i in range(steps, 0, -1):
        t = i / steps
        a = int(rgba[3] * (1 - t) ** 1.6)
        rr = r * t
        d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=rgba[:3] + (a,))
    return Image.alpha_composite(img, glow)


img = Image.new("RGBA", (N, N), (0, 0, 0, 255))
# Latar: gradien vertikal hampir hitam.
top, bot = (0x0B, 0x0B, 0x0F), (0x12, 0x10, 0x18)
grad = Image.new("RGBA", (1, N))
for y in range(N):
    t = y / (N - 1)
    grad.putpixel((0, y), tuple(int(top[k] + (bot[k] - top[k]) * t) for k in range(3)) + (255,))
img = Image.alpha_composite(img, grad.resize((N, N)))
# Aurora dari bawah.
img = radial(img, 40 * U, 76 * U, 38 * U, (0x5E, 0x5C, 0xE6, 0x99))
img = radial(img, 70 * U, 78 * U, 36 * U, (0xFF, 0x37, 0x5F, 0x88))
img = radial(img, 54 * U, 100 * U, 34 * U, (0x64, 0xD2, 0xFF, 0x55))

# Bayangan pil.
shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
ImageDraw.Draw(shadow).rounded_rectangle([24 * U, 45.5 * U, 84 * U, 69.5 * U], 12 * U, fill=(0, 0, 0, 120))
img = Image.alpha_composite(img, shadow.filter(ImageFilter.GaussianBlur(2 * U)))

# Pil hitam + cahaya Aurora di dasarnya.
pill_box = [24 * U, 42 * U, 84 * U, 66 * U]
mask = Image.new("L", img.size, 0)
ImageDraw.Draw(mask).rounded_rectangle(pill_box, 12 * U, fill=255)
pill = Image.new("RGBA", img.size, (0, 0, 0, 255))
pill = radial(pill, 54 * U, 70 * U, 22 * U, (0xFF, 0x37, 0x5F, 0x55))
img.paste(pill, (0, 0), mask)

# Tepi tipis: terang di atas, memudar ke bawah.
rim = Image.new("RGBA", img.size, (0, 0, 0, 0))
ImageDraw.Draw(rim).rounded_rectangle([24.3 * U, 42.3 * U, 83.7 * U, 65.7 * U], 11.7 * U, outline=(255, 255, 255, 255), width=int(0.6 * U))
fade = Image.new("L", (1, N))
for y in range(N):
    t = min(max((y / U - 42) / 24, 0), 1)
    fade.putpixel((0, y), int(0x66 * (1 - t) + 0x08 * t))
rim.putalpha(Image.composite(fade.resize((N, N)), Image.new("L", img.size, 0), rim.getchannel("A")))
img = Image.alpha_composite(img, rim)

# Lensa (pupil).
d = ImageDraw.Draw(img)
for r, c in ((5.4, (0x1E, 0x1E, 0x26)), (3.4, (0x08, 0x08, 0x0B))):
    d.ellipse([(54 - r) * U, (54 - r) * U, (54 + r) * U, (54 + r) * U], fill=c + (255,))
d.ellipse([(52.6 - 1.1) * U, (52.6 - 1.1) * U, (52.6 + 1.1) * U, (52.6 + 1.1) * U], fill=(0x3C, 0x3C, 0x4A, 255))

# Launcher hanya menampilkan 72 satuan di tengah (ikon adaptif): potong ke sana,
# beri sudut sangat bulat seperti ikon di layar utama, lalu perkecil.
view = img.crop((int(18 * U), int(18 * U), int(90 * U), int(90 * U)))
M = view.size[0]
icon_mask = Image.new("L", view.size, 0)
ImageDraw.Draw(icon_mask).rounded_rectangle([0, 0, M - 1, M - 1], int(M * 0.23), fill=255)
out = Image.new("RGBA", view.size, (0, 0, 0, 0))
out.paste(view, (0, 0), icon_mask)
out.resize((SIZE, SIZE), Image.LANCZOS).save(OUT)
print("saved", OUT)

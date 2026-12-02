#!/usr/bin/env python3
"""
Generator Video Iklan Singkat "Kasir Warung" (1080x1920, 9:16, 30fps, 22 detik).
Gaya minimalis ala iOS terbaru — fokus ke aplikasi, cepat, rapi, mudah dibaca.
Output: /home/lenovo/kasir-warung/promo/kasir-warung-ad.mp4
"""

import math
import os
import struct
import subprocess
import wave
from PIL import Image, ImageDraw, ImageFont

W, H = 1080, 1920
FPS = 30
DURATION = 22.0
TOTAL_FRAMES = int(DURATION * FPS)

OUT_DIR = "/home/lenovo/kasir-warung/promo"
AUDIO_WAV = os.path.join(OUT_DIR, "_bgm.wav")
OUT_MP4 = os.path.join(OUT_DIR, "kasir-warung-ad.mp4")
PREVIEW_DIR = os.path.join(OUT_DIR, "_previews")

FONT_BOLD = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
FONT_REG = "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf"
FONT_MONO = "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf"

# Palette (Latest iOS Light / Subtle Liquid Glass)
BLUE = (0, 122, 255)
BLUE_DARK = (0, 96, 214)
BLUE_SOFT = (232, 242, 255)
GREEN = (36, 138, 61)
GREEN_SOFT = (232, 247, 236)
WA_GREEN = (18, 140, 126)
ORANGE = (217, 119, 6)
ORANGE_SOFT = (254, 243, 199)
RED = (255, 59, 48)
RED_SOFT = (255, 235, 234)
INK = (24, 24, 28)
INK_MUTED = (102, 106, 118)
CANVAS_BG = (242, 244, 248)
WHITE = (255, 255, 255)
BORDER = (224, 228, 236)
PHONE_BODY = (22, 24, 29)

_font_cache = {}


def font(size, bold=False, mono=False):
    key = (size, bold, mono)
    if key not in _font_cache:
        path = FONT_MONO if mono else (FONT_BOLD if bold else FONT_REG)
        _font_cache[key] = ImageFont.truetype(path, size)
    return _font_cache[key]


def clamp01(x):
    return 0.0 if x < 0.0 else (1.0 if x > 1.0 else x)


def ease_out_cubic(t):
    t = clamp01(t)
    return 1.0 - (1.0 - t) ** 3


def ease_in_out(t):
    t = clamp01(t)
    return t * t * (3.0 - 2.0 * t)


def lerp(a, b, t):
    return a + (b - a) * t


def blend_rgb(c1, c2, t):
    t = clamp01(t)
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3))


def create_ambient_bg():
    """Pre-render clean iOS light + subtle liquid-glass pastel ambient background."""
    bg = Image.new("RGB", (W, H), CANVAS_BG)
    px = bg.load()
    # Soft vertical gradient with subtle sky-blue & cool-lavender glow
    for y in range(H):
        ny = y / float(H)
        base = blend_rgb((236, 244, 255), (244, 246, 250), ny)
        for x in range(W):
            px[x, y] = base

    # Add two soft radial glows via downscaled RGBA composite (fast & smooth)
    glow = Image.new("RGBA", (270, 480), (0, 0, 0, 0))
    gpx = glow.load()
    for y in range(480):
        for x in range(270):
            # Top-right cool blue glow
            d1 = math.hypot((x - 220) / 170.0, (y - 60) / 170.0)
            a1 = max(0.0, 1.0 - d1) ** 2 * 44
            # Bottom-left mint/blue glow
            d2 = math.hypot((x - 45) / 180.0, (y - 390) / 180.0)
            a2 = max(0.0, 1.0 - d2) ** 2 * 34
            r = int((0 * a1 + 52 * a2) / max(1.0, a1 + a2))
            g = int((122 * a1 + 199 * a2) / max(1.0, a1 + a2))
            b = int((255 * a1 + 140 * a2) / max(1.0, a1 + a2))
            a = int(min(255, a1 + a2))
            gpx[x, y] = (r, g, b, a)

    glow_up = glow.resize((W, H), Image.Resampling.BILINEAR)
    bg_rgba = bg.convert("RGBA")
    bg_rgba.alpha_composite(glow_up)
    return bg_rgba.convert("RGB")


BASE_BG = create_ambient_bg()


def draw_centered_text(draw, cx, y, text, fnt, fill):
    bbox = draw.textbbox((0, 0), text, font=fnt)
    tw = bbox[2] - bbox[0]
    draw.text((cx - tw // 2, y), text, font=fnt, fill=fill)


def draw_right_text(draw, rx, y, text, fnt, fill):
    bbox = draw.textbbox((0, 0), text, font=fnt)
    tw = bbox[2] - bbox[0]
    draw.text((rx - tw, y), text, font=fnt, fill=fill)


def draw_checkmark(draw, cx, cy, size, fill, width=5):
    """Crisp vector checkmark — never depends on font Unicode glyphs."""
    pts = [
        (cx - int(size * 0.42), cy + int(size * 0.02)),
        (cx - int(size * 0.10), cy + int(size * 0.34)),
        (cx + int(size * 0.44), cy - int(size * 0.32)),
    ]
    draw.line(pts, fill=fill, width=width, joint="curve")


def draw_settings_sliders(draw, cx, cy, fill):
    """Minimal iOS sliders/settings icon inside the top-right circle."""
    for dy, knob_dx in [(-8, -5), (0, 6), (8, -2)]:
        draw.line([(cx - 12, cy + dy), (cx + 12, cy + dy)], fill=fill, width=3)
        draw.ellipse([cx + knob_dx - 4, cy + dy - 4, cx + knob_dx + 4, cy + dy + 4], fill=fill)


def draw_app_icon(draw, cx, cy, size):
    """Minimalist receipt icon matching the real Android launcher icon."""
    half = size // 2
    x0, y0, x1, y1 = cx - half, cy - half, cx + half, cy + half
    r = int(size * 0.24)
    # Soft drop shadow
    draw.rounded_rectangle([x0 + 4, y0 + 12, x1 + 4, y1 + 12], radius=r, fill=(196, 212, 236))
    draw.rounded_rectangle([x0, y0, x1, y1], radius=r, fill=BLUE)
    # Inner white receipt
    pad_x = int(size * 0.26)
    pad_top = int(size * 0.21)
    pad_bot = int(size * 0.23)
    rx0, ry0, rx1, ry1 = x0 + pad_x, y0 + pad_top, x1 - pad_x, y1 - pad_bot
    draw.rounded_rectangle([rx0, ry0, rx1, ry1], radius=int(size * 0.06), fill=WHITE)
    # Receipt lines
    lx0 = rx0 + int(size * 0.08)
    lh = max(4, int(size * 0.048))
    draw.rounded_rectangle([lx0, ry0 + int(size * 0.11), rx1 - int(size * 0.08), ry0 + int(size * 0.11) + lh], radius=4, fill=BLUE)
    draw.rounded_rectangle([lx0, ry0 + int(size * 0.22), rx1 - int(size * 0.16), ry0 + int(size * 0.22) + lh], radius=4, fill=BLUE)
    draw.rounded_rectangle([lx0, ry0 + int(size * 0.33), rx1 - int(size * 0.22), ry0 + int(size * 0.33) + lh], radius=4, fill=GREEN)


def draw_header_block(draw, badge, title, subtitle, progress=1.0):
    p = ease_out_cubic(progress)
    y_off = int((1.0 - p) * 28)

    # Small clean pill badge
    bf = font(26, bold=True)
    bb = draw.textbbox((0, 0), badge, font=bf)
    bw = (bb[2] - bb[0]) + 40
    bx0 = (W - bw) // 2
    by0 = 104 + y_off
    draw.rounded_rectangle([bx0, by0, bx0 + bw, by0 + 48], radius=24, fill=BLUE_SOFT)
    draw_centered_text(draw, W // 2, by0 + 7, badge, bf, BLUE)

    # Crisp large title
    draw_centered_text(draw, W // 2, 174 + y_off, title, font(60, bold=True), INK)
    # Concise readable subtitle
    draw_centered_text(draw, W // 2, 254 + y_off, subtitle, font(32, bold=False), INK_MUTED)


def draw_phone_shell(img, screen_img, y_offset=0):
    """Compose a realistic minimalist iPhone-style frame around a 720x1320 screen canvas."""
    sw, sh = screen_img.size  # 720 x 1320
    bezel = 22
    pw, ph = sw + bezel * 2, sh + bezel * 2
    px0 = (W - pw) // 2
    py0 = 368 + y_offset

    draw = ImageDraw.Draw(img)
    # Soft ambient elevation shadow under phone
    draw.rounded_rectangle(
        [px0 + 10, py0 + 26, px0 + pw + 10, py0 + ph + 26],
        radius=74,
        fill=(206, 214, 228),
    )
    # Outer metallic rim
    draw.rounded_rectangle(
        [px0 - 3, py0 - 3, px0 + pw + 3, py0 + ph + 3],
        radius=72,
        fill=(180, 186, 198),
    )
    # Dark bezel body
    draw.rounded_rectangle([px0, py0, px0 + pw, py0 + ph], radius=70, fill=PHONE_BODY)

    # Mask screen to rounded corners
    mask = Image.new("L", (sw, sh), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([0, 0, sw - 1, sh - 1], radius=52, fill=255)
    img.paste(screen_img, (px0 + bezel, py0 + bezel), mask)

    # Dynamic island pill + bottom home indicator
    di_w, di_h = 160, 32
    dix0 = px0 + (pw - di_w) // 2
    diy0 = py0 + bezel + 14
    draw.rounded_rectangle([dix0, diy0, dix0 + di_w, diy0 + di_h], radius=16, fill=(18, 18, 22))
    draw.rounded_rectangle(
        [px0 + (pw - 210) // 2, py0 + ph - bezel - 18, px0 + (pw + 210) // 2, py0 + ph - bezel - 10],
        radius=4,
        fill=(190, 195, 205),
    )


def new_phone_screen(active_tab="Kasir", store_name="Warung Berkah"):
    sw, sh = 720, 1320
    scr = Image.new("RGB", (sw, sh), (242, 242, 247))
    d = ImageDraw.Draw(scr)

    # Status bar
    d.text((44, 18), "09:41", font=font(22, bold=True), fill=INK)
    # Minimal battery icon top-right
    d.rounded_rectangle([sw - 84, 22, sw - 42, 42], radius=5, outline=INK, width=2)
    d.rounded_rectangle([sw - 80, 26, sw - 48, 38], radius=3, fill=INK)

    # App Top Bar
    d.text((36, 76), store_name, font=font(34, bold=True), fill=INK)
    d.text((36, 118), active_tab, font=font(22, bold=False), fill=INK_MUTED)
    # Settings icon top-right
    d.ellipse([sw - 96, 80, sw - 44, 132], fill=WHITE, outline=BORDER, width=2)
    draw_settings_sliders(d, sw - 70, 106, INK)

    # Floating iOS Bottom Nav Capsule
    nav_y0, nav_y1 = sh - 122, sh - 34
    d.rounded_rectangle([24, nav_y0, sw - 24, nav_y1], radius=32, fill=WHITE, outline=BORDER, width=2)
    tabs = ["Kasir", "Produk", "Kasbon", "Laporan"]
    col_w = (sw - 48) // 4
    for i, label in enumerate(tabs):
        cx = 24 + col_w * i + col_w // 2
        sel = label == active_tab
        if sel:
            d.rounded_rectangle(
                [24 + col_w * i + 10, nav_y0 + 10, 24 + col_w * (i + 1) - 10, nav_y1 - 10],
                radius=22,
                fill=BLUE_SOFT,
            )
        color = BLUE if sel else INK_MUTED
        # Clean dot indicator + label
        d.ellipse([cx - 8, nav_y0 + 22, cx + 8, nav_y0 + 38], fill=color)
        draw_centered_text(d, cx, nav_y0 + 46, label, font(20, bold=sel), color)

    return scr, d


def draw_tap_ripple(d, cx, cy, progress):
    """Subtle clean iOS tap feedback circle."""
    if progress <= 0.0 or progress >= 1.0:
        return
    r = int(14 + progress * 36)
    ring_col = blend_rgb(BLUE, WHITE, progress)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=ring_col, width=4)


# ---------- SCENES ----------

def render_scene_1_intro(t):
    """0.0 - 3.0s: Clean Apple-minimal hook."""
    img = BASE_BG.copy()
    d = ImageDraw.Draw(img)

    p = ease_out_cubic(t / 0.7)
    y_shift = int((1.0 - p) * 40)

    draw_app_icon(d, W // 2, 620 + y_shift, 220)
    draw_centered_text(d, W // 2, 775 + y_shift, "Kasir Warung", font(84, bold=True), INK)
    draw_centered_text(d, W // 2, 888 + y_shift, "Aplikasi Kasir HP Android", font(40, bold=False), INK_MUTED)

    # 3 crisp minimalist pills fading in sequentially
    pills = [
        ("100% Offline • Tanpa Internet", BLUE_SOFT, BLUE, 0.35),
        ("Tanpa Biaya Bulanan", GREEN_SOFT, GREEN, 0.65),
        ("Bisa Pakai Nama Warung Anda", WHITE, INK, 0.95),
    ]
    py = 1015
    for text, bg_c, fg_c, start_t in pills:
        tp = ease_out_cubic((t - start_t) / 0.45)
        if tp > 0.02:
            off = int((1.0 - tp) * 28)
            fnt = font(34, bold=True)
            bb = d.textbbox((0, 0), text, font=fnt)
            pw = (bb[2] - bb[0]) + 72
            px0 = (W - pw) // 2
            d.rounded_rectangle([px0, py + off, px0 + pw, py + 76 + off], radius=38, fill=bg_c, outline=BORDER, width=2)
            draw_centered_text(d, W // 2, py + 15 + off, text, fnt, fg_c)
        py += 98

    return img


def render_scene_2_kasir(t):
    """3.0 - 7.0s (local t: 0..4.0): Fast POS tap + Quick Cash 20rb + Instant Change."""
    img = BASE_BG.copy()
    d_out = ImageDraw.Draw(img)
    draw_header_block(
        d_out,
        "FITUR 1 • KASIR CEPAT",
        "Transaksi Hitungan Detik",
        "Ketuk barang, hitung kembalian otomatis",
        progress=t / 0.45,
    )

    scr, d = new_phone_screen(active_tab="Kasir")
    sw, sh = scr.size

    # Search bar + Barcode scanner button
    d.rounded_rectangle([28, 166, sw - 110, 232], radius=18, fill=WHITE, outline=BORDER, width=2)
    d.text((52, 184), "Cari barang atau barcode...", font=font(24), fill=INK_MUTED)
    d.rounded_rectangle([sw - 96, 166, sw - 28, 232], radius=18, fill=BLUE)
    draw_centered_text(d, sw - 62, 182, "QR", font(24, bold=True), WHITE)

    # Category chips
    chips = ["Semua", "Sembako", "Makanan", "Minuman"]
    cx = 28
    for i, c in enumerate(chips):
        cf = font(22, bold=True)
        cw = (d.textbbox((0, 0), c, font=cf)[2]) + 34
        bg_c = BLUE if i == 0 else WHITE
        fg_c = WHITE if i == 0 else INK
        d.rounded_rectangle([cx, 250, cx + cw, 298], radius=14, fill=bg_c, outline=BORDER if i else BLUE, width=2)
        d.text((cx + 17, 260), c, font=cf, fill=fg_c)
        cx += cw + 12

    # Determine tapped counts by timeline
    qty0 = 1 if t >= 0.45 else 0
    qty1 = 1 if t >= 1.05 else 0
    qty2 = 1 if t >= 1.55 else 0
    total_items = qty0 + qty1 + qty2
    total_price = qty0 * 3500 + qty1 * 4000 + qty2 * 2500

    items = [
        ("Makanan", "Indomie Goreng", "Rp 3.500", "Stok: 48", qty0),
        ("Minuman", "Aqua 600ml", "Rp 4.000", "Stok: 36", qty1),
        ("Sembako", "Telur 1 Butir", "Rp 2.500", "Stok: 90", qty2),
        ("Sembako", "Beras 1kg", "Rp 15.500", "Stok: 20", 0),
    ]

    card_w = (sw - 28 * 2 - 16) // 2
    card_h = 248
    card_centers = []
    for idx, (cat, name, price, stock, qty) in enumerate(items):
        col = idx % 2
        row = idx // 2
        x0 = 28 + col * (card_w + 16)
        y0 = 320 + row * (card_h + 16)
        card_centers.append((x0 + card_w // 2, y0 + card_h // 2))

        selected = qty > 0
        d.rounded_rectangle(
            [x0, y0, x0 + card_w, y0 + card_h],
            radius=24,
            fill=WHITE,
            outline=BLUE if selected else BORDER,
            width=4 if selected else 2,
        )
        # Category pill
        d.rounded_rectangle([x0 + 18, y0 + 18, x0 + 132, y0 + 48], radius=10, fill=(238, 240, 245))
        d.text((x0 + 28, y0 + 22), cat, font=font(18, bold=True), fill=INK_MUTED)
        if selected:
            d.rounded_rectangle([x0 + card_w - 64, y0 + 18, x0 + card_w - 18, y0 + 48], radius=15, fill=BLUE)
            draw_centered_text(d, x0 + card_w - 41, y0 + 21, f"{qty}x", font(19, bold=True), WHITE)

        d.text((x0 + 18, y0 + 66), name, font=font(26, bold=True), fill=INK)
        d.text((x0 + 18, y0 + 114), price, font=font(28, bold=True), fill=BLUE)
        d.text((x0 + 18, y0 + 154), stock, font=font(20), fill=INK_MUTED)

        if selected:
            # Show Batal + -/+ controls matching our real app!
            d.rounded_rectangle([x0 + 18, y0 + 194, x0 + 104, y0 + 230], radius=12, fill=RED_SOFT)
            draw_centered_text(d, x0 + 61, y0 + 201, "Batal", font(19, bold=True), RED)
            d.ellipse([x0 + card_w - 94, y0 + 194, x0 + card_w - 58, y0 + 230], fill=(236, 238, 244))
            draw_centered_text(d, x0 + card_w - 76, y0 + 197, "-", font(24, bold=True), INK)
            d.ellipse([x0 + card_w - 50, y0 + 194, x0 + card_w - 14, y0 + 230], fill=BLUE)
            draw_centered_text(d, x0 + card_w - 32, y0 + 197, "+", font(24, bold=True), WHITE)

    # Tap ripples
    draw_tap_ripple(d, *card_centers[0], (t - 0.35) / 0.35)
    draw_tap_ripple(d, *card_centers[1], (t - 0.95) / 0.35)
    draw_tap_ripple(d, *card_centers[2], (t - 1.45) / 0.35)

    # Floating Cart Bar
    if total_items > 0 and t < 2.15:
        bar_p = ease_out_cubic((t - 0.45) / 0.3)
        by0 = int(lerp(sh - 130, sh - 246, bar_p))
        d.rounded_rectangle([26, by0, sw - 26, by0 + 102], radius=28, fill=BLUE)
        d.text((54, by0 + 16), f"{total_items} barang di keranjang", font=font(21), fill=(215, 234, 255))
        price_fmt = f"Rp {total_price:,}".replace(",", ".")
        d.text((54, by0 + 46), price_fmt, font=font(34, bold=True), fill=WHITE)
        d.rounded_rectangle([sw - 172, by0 + 22, sw - 46, by0 + 80], radius=18, fill=WHITE)
        draw_centered_text(d, sw - 109, by0 + 35, "Bayar", font(25, bold=True), BLUE)

    # Checkout Bottom Sheet sliding up at t >= 2.05s
    if t >= 2.05:
        sp = ease_out_cubic((t - 2.05) / 0.45)
        # Subtle scrim
        scrim = Image.new("RGBA", scr.size, (15, 18, 25, int(110 * sp)))
        scr = Image.alpha_composite(scr.convert("RGBA"), scrim).convert("RGB")
        d = ImageDraw.Draw(scr)

        sheet_top = int(lerp(sh, 540, sp))
        d.rounded_rectangle([0, sheet_top, sw, sh + 40], radius=38, fill=WHITE)
        d.rounded_rectangle([sw // 2 - 42, sheet_top + 16, sw // 2 + 42, sheet_top + 24], radius=4, fill=BORDER)

        d.text((38, sheet_top + 46), "Pembayaran", font=font(36, bold=True), fill=INK)
        d.text((38, sheet_top + 104), "Total Belanja", font=font(24), fill=INK_MUTED)
        draw_right_text(d, sw - 38, sheet_top + 96, "Rp 10.000", font(38, bold=True), BLUE)

        # Tunai / Kasbon toggle
        d.rounded_rectangle([38, sheet_top + 164, sw - 38, sheet_top + 226], radius=18, fill=(238, 240, 245))
        d.rounded_rectangle([44, sheet_top + 170, sw // 2 - 4, sheet_top + 220], radius=14, fill=WHITE)
        draw_centered_text(d, 44 + (sw // 2 - 48) // 2, sheet_top + 180, "Tunai", font(24, bold=True), INK)
        draw_centered_text(d, sw // 2 + (sw // 2 - 48) // 2, sheet_top + 180, "Kasbon", font(24), INK_MUTED)

        # Quick cash chips
        d.text((38, sheet_top + 248), "Pilih Cepat Uang Tunai", font=font(22), fill=INK_MUTED)
        cash_opts = ["Uang Pas", "10rb", "20rb", "50rb", "100rb"]
        picked_20 = t >= 2.75
        qx = 38
        for idx, opt in enumerate(cash_opts):
            of = font(22, bold=True)
            ow = (d.textbbox((0, 0), opt, font=of)[2]) + 30
            active = (idx == 2 and picked_20) or (idx == 0 and not picked_20)
            d.rounded_rectangle(
                [qx, sheet_top + 286, qx + ow, sheet_top + 340],
                radius=14,
                fill=BLUE if active else WHITE,
                outline=BLUE if active else BORDER,
                width=2,
            )
            d.text((qx + 15, sheet_top + 298), opt, font=of, fill=WHITE if active else INK)
            if idx == 2:
                draw_tap_ripple(d, qx + ow // 2, sheet_top + 313, (t - 2.65) / 0.35)
            qx += ow + 10

        # Kembalian box
        d.rounded_rectangle([38, sheet_top + 368, sw - 38, sheet_top + 452], radius=20, fill=GREEN_SOFT)
        d.text((62, sheet_top + 394), "Kembalian", font=font(28, bold=True), fill=GREEN)
        change_txt = "Rp 10.000" if picked_20 else "Rp 0"
        draw_right_text(d, sw - 62, sheet_top + 388, change_txt, font(38, bold=True), GREEN)

        # CTA button
        d.rounded_rectangle([38, sheet_top + 480, sw - 38, sheet_top + 560], radius=22, fill=BLUE)
        draw_centered_text(d, sw // 2, sheet_top + 502, "Selesaikan Transaksi", font(28, bold=True), WHITE)

    draw_phone_shell(img, scr)
    return img


def render_scene_3_struk(t):
    """7.0 - 11.0s (local t: 0..4.0): Success screen + Bluetooth Thermal + Share PNG WA."""
    img = BASE_BG.copy()
    d_out = ImageDraw.Draw(img)
    draw_header_block(
        d_out,
        "FITUR 2 • STRUK INSTAN",
        "Cetak Struk & Kirim WA",
        "Support printer Bluetooth 58mm & 80mm",
        progress=t / 0.45,
    )

    scr, d = new_phone_screen(active_tab="Kasir")
    sw, sh = scr.size

    # Success card inside screen
    d.rounded_rectangle([28, 172, sw - 28, 724], radius=28, fill=WHITE, outline=BORDER, width=2)
    # Green check circle
    cx = sw // 2
    d.ellipse([cx - 46, 204, cx + 46, 296], fill=GREEN_SOFT)
    d.ellipse([cx - 32, 218, cx + 32, 282], fill=GREEN)
    draw_checkmark(d, cx, 250, 36, WHITE, width=6)

    draw_centered_text(d, cx, 314, "Transaksi Berhasil!", font(36, bold=True), INK)
    draw_centered_text(d, cx, 362, "KW-261203-094122", font(22, mono=True), INK_MUTED)

    # Summary strip
    d.rounded_rectangle([54, 408, sw - 54, 530], radius=18, fill=(245, 247, 250))
    d.text((78, 424), "Total Belanja", font=font(23), fill=INK_MUTED)
    draw_right_text(d, sw - 78, 422, "Rp 10.000", font(26, bold=True), INK)
    d.text((78, 474), "Kembalian", font=font(23), fill=INK_MUTED)
    draw_right_text(d, sw - 78, 470, "Rp 10.000", font(28, bold=True), GREEN)

    # 2 Prominent buttons
    d.rounded_rectangle([54, 554, sw - 54, 622], radius=18, fill=BLUE)
    draw_centered_text(d, cx, 572, "Cetak Struk (Bluetooth)", font(25, bold=True), WHITE)

    d.rounded_rectangle([54, 638, sw - 54, 706], radius=18, fill=WA_GREEN)
    draw_centered_text(d, cx, 656, "Kirim Struk Gambar (WA)", font(25, bold=True), WHITE)

    # Animated crisp digital paper receipt sliding up below
    rp = ease_out_cubic((t - 0.55) / 0.65)
    if rp > 0.01:
        ry0 = int(lerp(sh - 120, 754, rp))
        d.rounded_rectangle([72, ry0, sw - 72, ry0 + 422], radius=20, fill=WHITE, outline=BORDER, width=2)
        d.rounded_rectangle([72, ry0, sw - 72, ry0 + 12], radius=6, fill=BLUE)
        draw_centered_text(d, cx, ry0 + 28, "WARUNG BERKAH", font(28, bold=True), INK)
        draw_centered_text(d, cx, ry0 + 66, "Jl. Raya Nakau No. 12 • 0812-3456-7890", font(18), INK_MUTED)
        d.line([104, ry0 + 104, sw - 104, ry0 + 104], fill=BORDER, width=2)

        lines = [
            ("Indomie Goreng (1x)", "3.500"),
            ("Aqua 600ml (1x)", "4.000"),
            ("Telur 1 Butir (1x)", "2.500"),
        ]
        ly = ry0 + 122
        for nm, sub in lines:
            d.text((104, ly), nm, font=font(22, mono=True), fill=INK)
            draw_right_text(d, sw - 104, ly, sub, font(22, mono=True), INK)
            ly += 38

        d.line([104, ly + 8, sw - 104, ly + 8], fill=BORDER, width=2)
        d.text((104, ly + 22), "TOTAL", font=font(26, bold=True), fill=INK)
        draw_right_text(d, sw - 104, ly + 22, "Rp 10.000", font(26, bold=True), BLUE)
        d.text((104, ly + 62), "STATUS: LUNAS", font=font(22, bold=True), fill=GREEN)
        draw_right_text(d, sw - 104, ly + 62, "Terima kasih!", font(20), INK_MUTED)

    draw_tap_ripple(d, cx, 672, (t - 0.4) / 0.4)
    draw_phone_shell(img, scr)
    return img


def render_scene_4_kasbon(t):
    """11.0 - 14.8s (local t: 0..3.8): Buku Kasbon + Tagih WA."""
    img = BASE_BG.copy()
    d_out = ImageDraw.Draw(img)
    draw_header_block(
        d_out,
        "FITUR 3 • BUKU KASBON",
        "Catat Hutang & Tagih WA",
        "Cicil, lunas, dan kirim pengingat sopan",
        progress=t / 0.45,
    )

    scr, d = new_phone_screen(active_tab="Kasbon")
    sw, sh = scr.size

    # Summary hero card
    d.rounded_rectangle([28, 166, sw - 28, 332], radius=26, fill=BLUE)
    d.text((54, 192), "Total Kasbon Belum Lunas", font=font(23), fill=(215, 234, 255))
    d.text((54, 228), "Rp 45.000", font=font(48, bold=True), fill=WHITE)
    d.text((54, 290), "2 pelanggan aktif • 6 sudah lunas", font=font(21), fill=(215, 234, 255))

    # Card 1: Ibu Sari
    y1 = 360
    d.rounded_rectangle([28, y1, sw - 28, y1 + 292], radius=24, fill=WHITE, outline=BORDER, width=2)
    d.text((52, y1 + 24), "Ibu Sari", font=font(30, bold=True), fill=INK)
    d.text((52, y1 + 64), "03 Des 2026 • WA: 0812-8899-1122", font=font(20), fill=INK_MUTED)
    d.rounded_rectangle([sw - 196, y1 + 24, sw - 52, y1 + 60], radius=12, fill=ORANGE_SOFT)
    draw_centered_text(d, sw - 124, y1 + 31, "BELUM LUNAS", font(18, bold=True), ORANGE)

    d.text((52, y1 + 110), "Sisa Hutang", font=font(21), fill=INK_MUTED)
    d.text((52, y1 + 140), "Rp 25.000", font=font(36, bold=True), fill=RED)

    # 3 action buttons: Tagih WA | Cicil | Lunas
    btn_y = y1 + 208
    d.rounded_rectangle([52, btn_y, 290, btn_y + 62], radius=16, fill=WA_GREEN)
    draw_centered_text(d, 171, btn_y + 16, "Tagih WA", font(24, bold=True), WHITE)
    d.rounded_rectangle([304, btn_y, 478, btn_y + 62], radius=16, fill=WHITE, outline=BORDER, width=2)
    draw_centered_text(d, 391, btn_y + 16, "Cicil", font(24, bold=True), INK)
    d.rounded_rectangle([492, btn_y, sw - 52, btn_y + 62], radius=16, fill=BLUE)
    draw_centered_text(d, (492 + sw - 52) // 2, btn_y + 16, "Lunas", font(24, bold=True), WHITE)

    # Card 2: Pak Budi (partially visible)
    y2 = 674
    d.rounded_rectangle([28, y2, sw - 28, y2 + 190], radius=24, fill=WHITE, outline=BORDER, width=2)
    d.text((52, y2 + 24), "Pak Budi", font=font(28, bold=True), fill=INK)
    d.text((52, y2 + 62), "02 Des 2026 • Beras 1kg, Telur", font=font(20), fill=INK_MUTED)
    d.text((52, y2 + 114), "Rp 20.000", font=font(34, bold=True), fill=RED)

    # Tap on Tagih WA -> smooth WhatsApp message preview card slides up!
    draw_tap_ripple(d, 171, btn_y + 31, (t - 0.75) / 0.35)
    wp = ease_out_cubic((t - 1.05) / 0.55)
    if wp > 0.01:
        wy0 = int(lerp(sh - 100, 886, wp))
        d.rounded_rectangle([34, wy0, sw - 34, wy0 + 276], radius=26, fill=(231, 250, 239), outline=WA_GREEN, width=3)
        d.text((62, wy0 + 24), "Pesan WhatsApp Otomatis Siap Kirim", font=font(22, bold=True), fill=WA_GREEN)
        d.rounded_rectangle([58, wy0 + 66, sw - 58, wy0 + 246], radius=18, fill=WHITE)
        msg_lines = [
            "\"Halo Kak Ibu Sari, sekadar mengingatkan",
            "ada catatan belanja di Warung Berkah",
            "sebesar Rp 25.000. Terima kasih ya Kak!\"",
        ]
        my = wy0 + 88
        for line in msg_lines:
            d.text((78, my), line, font=font(23), fill=INK)
            my += 44

    draw_phone_shell(img, scr)
    return img


def render_scene_5_laporan(t):
    """14.8 - 18.6s (local t: 0..3.8): Laporan 1 Layar + Export Excel (.xlsx)."""
    img = BASE_BG.copy()
    d_out = ImageDraw.Draw(img)
    draw_header_block(
        d_out,
        "FITUR 4 • LAPORAN & EXCEL",
        "Pantau Untung & Export",
        "Rekap harian rapi + file Excel (.xlsx)",
        progress=t / 0.45,
    )

    scr, d = new_phone_screen(active_tab="Laporan")
    sw, sh = scr.size

    # Hero card: Omzet Hari Ini
    d.rounded_rectangle([28, 166, sw - 28, 336], radius=26, fill=BLUE)
    d.text((54, 192), "Omzet Hari Ini", font=font(24), fill=(215, 234, 255))
    d.text((54, 228), "Rp 485.000", font=font(50, bold=True), fill=WHITE)
    d.text((54, 294), "35 Tunai • 3 Kasbon", font=font(21), fill=(215, 234, 255))

    # 2 KPI cards
    kw = (sw - 28 * 2 - 16) // 2
    d.rounded_rectangle([28, 356, 28 + kw, 502], radius=22, fill=WHITE, outline=BORDER, width=2)
    d.text((50, 378), "Estimasi Untung", font=font(21), fill=INK_MUTED)
    d.text((50, 412), "Rp 112.500", font=font(34, bold=True), fill=GREEN)
    d.text((50, 460), "Harga Jual - Modal", font=font(18), fill=INK_MUTED)

    x_r = 28 + kw + 16
    d.rounded_rectangle([x_r, 356, sw - 28, 502], radius=22, fill=WHITE, outline=BORDER, width=2)
    d.text((x_r + 22, 378), "Total Transaksi", font=font(21), fill=INK_MUTED)
    d.text((x_r + 22, 412), "38", font=font(38, bold=True), fill=INK)
    d.text((x_r + 22, 460), "Rekap otomatis", font=font(18), fill=INK_MUTED)

    # Export Excel (.xlsx) prominent button
    ep = ease_out_cubic((t - 0.55) / 0.45)
    btn_outline = GREEN if ep > 0.5 else BLUE
    d.rounded_rectangle([28, 524, sw - 28, 602], radius=20, fill=BLUE if ep < 0.85 else GREEN)
    draw_centered_text(d, sw // 2, 546, "Export Data ke Excel (.xlsx)", font(26, bold=True), WHITE)
    draw_tap_ripple(d, sw // 2, 563, (t - 0.7) / 0.4)

    # 5 Barang Terlaris card
    d.rounded_rectangle([28, 624, sw - 28, 1084], radius=24, fill=WHITE, outline=BORDER, width=2)
    d.text((54, 650), "5 Barang Terlaris Hari Ini", font=font(27, bold=True), fill=INK)
    top_items = [
        ("1", "Indomie Goreng", "24 terjual", "Rp 84.000"),
        ("2", "Aqua 600ml", "18 terjual", "Rp 72.000"),
        ("3", "Telur 1 Butir", "30 terjual", "Rp 75.000"),
        ("4", "Beras 1kg", "7 terjual", "Rp 108.500"),
        ("5", "Kopi Kapal Api", "22 terjual", "Rp 44.000"),
    ]
    ty = 708
    for rank, nm, qt, rev in top_items:
        d.ellipse([54, ty + 4, 94, ty + 44], fill=BLUE if rank == "1" else (236, 238, 245))
        draw_centered_text(d, 74, ty + 10, rank, font(22, bold=True), WHITE if rank == "1" else INK)
        d.text((114, ty), nm, font=font(24, bold=True), fill=INK)
        d.text((114, ty + 32), qt, font=font(19), fill=INK_MUTED)
        draw_right_text(d, sw - 54, ty + 10, rev, font(24, bold=True), BLUE)
        ty += 74

    # Subtle confirmation toast after Excel tap
    tp = ease_out_cubic((t - 1.15) / 0.4)
    if tp > 0.02:
        toast_y = int(lerp(sh - 130, sh - 214, tp))
        d.rounded_rectangle([42, toast_y, sw - 42, toast_y + 72], radius=20, fill=(28, 32, 40))
        d.ellipse([68, toast_y + 20, 100, toast_y + 52], fill=GREEN)
        draw_checkmark(d, 84, toast_y + 36, 18, WHITE, width=3)
        d.text((116, toast_y + 20), "File Excel 4 Sheet berhasil disimpan", font=font(23, bold=True), fill=WHITE)

    draw_phone_shell(img, scr)
    return img


def render_scene_6_outro(t):
    """18.6 - 22.0s (local t: 0..3.4): Clean closing CTA."""
    img = BASE_BG.copy()
    d = ImageDraw.Draw(img)

    p = ease_out_cubic(t / 0.6)
    y_shift = int((1.0 - p) * 32)

    draw_app_icon(d, W // 2, 540 + y_shift, 200)
    draw_centered_text(d, W // 2, 684 + y_shift, "Kasir Warung", font(78, bold=True), INK)
    draw_centered_text(d, W // 2, 790 + y_shift, "Simpel. Cepat. 100% Offline.", font(38), INK_MUTED)

    # Feature summary card
    cx0, cy0, cx1, cy1 = 108, 895 + y_shift, W - 108, 1295 + y_shift
    d.rounded_rectangle([cx0, cy0, cx1, cy1], radius=34, fill=WHITE, outline=BORDER, width=2)
    bullets = [
        "Tanpa internet & tanpa biaya bulanan",
        "Bisa pakai nama & warna warung Anda",
        "Cetak thermal Bluetooth & kirim struk WA",
        "Export Excel (.xlsx) & Backup JSON aman",
    ]
    by = cy0 + 48
    for text in bullets:
        d.ellipse([cx0 + 42, by + 6, cx0 + 78, by + 42], fill=GREEN_SOFT)
        draw_checkmark(d, cx0 + 60, by + 24, 20, GREEN, width=4)
        d.text((cx0 + 98, by + 4), text, font=font(32, bold=False), fill=INK)
        by += 82

    # Clean CTA Pill
    cta_p = ease_out_cubic((t - 0.45) / 0.45)
    if cta_p > 0.02:
        off = int((1.0 - cta_p) * 24)
        d.rounded_rectangle([148, 1370 + off, W - 148, 1480 + off], radius=55, fill=WA_GREEN)
        draw_centered_text(d, W // 2, 1402 + off, "Chat WhatsApp untuk Demo", font(38, bold=True), WHITE)

    draw_centered_text(d, W // 2, 1610, "Dibuat dengan cinta oleh CodingMom.ai", font(28), INK_MUTED)
    return img


def render_frame(frame_idx):
    t = frame_idx / float(FPS)
    # Scene boundaries
    # 0.0 - 3.0: Intro
    # 3.0 - 7.0: Kasir
    # 7.0 - 11.0: Struk
    # 11.0 - 14.8: Kasbon
    # 14.8 - 18.6: Laporan
    # 18.6 - 22.0: Outro
    scenes = [
        (0.0, 3.0, render_scene_1_intro),
        (3.0, 7.0, render_scene_2_kasir),
        (7.0, 11.0, render_scene_3_struk),
        (11.0, 14.8, render_scene_4_kasbon),
        (14.8, 18.6, render_scene_5_laporan),
        (18.6, DURATION + 0.1, render_scene_6_outro),
    ]

    fade = 0.22
    for i, (s, e, fn) in enumerate(scenes):
        if s <= t < e:
            cur = fn(t - s)
            # Smooth crossfade into next scene
            if i + 1 < len(scenes) and (e - t) < fade:
                alpha = clamp01(1.0 - (e - t) / fade)
                nxt = scenes[i + 1][2](0.0)
                return Image.blend(cur, nxt, ease_in_out(alpha))
            return cur
    return render_scene_6_outro(DURATION - 18.6)


def generate_soft_audio(wav_path):
    """Generate clean, minimalist warm chord pad + gentle UI tap chimes."""
    sr = 44100
    n_samples = int(DURATION * sr)

    # Gentle uplifting C-major / F-major / G-major / Am progression (soft sine + triangle harmonics)
    chords = [
        (0.0, 5.5, [261.63, 329.63, 392.00, 493.88]),   # Cmaj7
        (5.5, 11.0, [220.00, 261.63, 329.63, 392.00]),  # Am7
        (11.0, 16.5, [174.61, 261.63, 329.63, 440.00]), # Fmaj7
        (16.5, 22.0, [196.00, 246.94, 293.66, 392.00]), # G
    ]
    # Soft UI tap & chime moments (seconds, freq)
    chimes = [
        (0.25, 523.25),
        (3.40, 659.25),
        (4.00, 698.46),
        (4.50, 783.99),
        (5.70, 880.00),
        (7.45, 1046.50),
        (11.80, 783.99),
        (15.55, 880.00),
        (18.85, 1046.50),
    ]

    buf = bytearray(n_samples * 2 * 2)  # stereo 16-bit PCM
    two_pi = 2.0 * math.pi

    for idx in range(n_samples):
        t = idx / float(sr)
        # Global fade in / out
        env_global = 1.0
        if t < 0.6:
            env_global = t / 0.6
        elif t > DURATION - 1.2:
            env_global = max(0.0, (DURATION - t) / 1.2)

        sample = 0.0
        for cs, ce, freqs in chords:
            if cs <= t < ce:
                local = t - cs
                dur = ce - cs
                c_env = min(1.0, local / 0.35) * min(1.0, (dur - local) / 0.35)
                for fi, f in enumerate(freqs):
                    sample += math.sin(two_pi * f * t) * (0.045 if fi == 0 else 0.032) * c_env
                break

        # Gentle UI chimes
        for ct, cf in chimes:
            dt = t - ct
            if 0.0 <= dt < 0.35:
                ch_env = math.exp(-dt * 14.0) * min(1.0, dt / 0.008)
                sample += (math.sin(two_pi * cf * dt) + 0.3 * math.sin(two_pi * cf * 2.0 * dt)) * 0.11 * ch_env

        val = int(max(-0.92, min(0.92, sample * env_global)) * 32767)
        struct.pack_into("<hh", buf, idx * 4, val, val)

    with wave.open(wav_path, "wb") as wf:
        wf.setnchannels(2)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        wf.writeframes(buf)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(PREVIEW_DIR, exist_ok=True)

    print("1/3 Generating clean audio track...")
    generate_soft_audio(AUDIO_WAV)

    print(f"2/3 Rendering {TOTAL_FRAMES} frames ({W}x{H} @ {FPS}fps) directly to FFmpeg...")
    cmd = [
        "ffmpeg", "-y",
        "-f", "rawvideo",
        "-vcodec", "rawvideo",
        "-pix_fmt", "rgb24",
        "-s", f"{W}x{H}",
        "-r", str(FPS),
        "-i", "-",
        "-i", AUDIO_WAV,
        "-c:v", "libx264",
        "-preset", "medium",
        "-crf", "20",
        "-pix_fmt", "yuv420p",
        "-movflags", "+faststart",
        "-c:a", "aac",
        "-b:a", "128k",
        "-shortest",
        OUT_MP4,
    ]

    preview_frames = {
        int(1.6 * FPS): "scene1_intro.png",
        int(6.1 * FPS): "scene2_kasir_checkout.png",
        int(9.2 * FPS): "scene3_struk.png",
        int(13.2 * FPS): "scene4_kasbon_wa.png",
        int(17.2 * FPS): "scene5_laporan_excel.png",
        int(20.4 * FPS): "scene6_outro.png",
    }

    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE)
    try:
        for f_idx in range(TOTAL_FRAMES):
            frame = render_frame(f_idx)
            if f_idx in preview_frames:
                frame.save(os.path.join(PREVIEW_DIR, preview_frames[f_idx]))
            proc.stdin.write(frame.tobytes())
            if (f_idx + 1) % 90 == 0:
                print(f"   rendered {f_idx + 1}/{TOTAL_FRAMES} frames...")
        proc.stdin.close()
        ret = proc.wait()
        if ret != 0:
            raise RuntimeError(f"ffmpeg exited with code {ret}")
    finally:
        if os.path.exists(AUDIO_WAV):
            os.remove(AUDIO_WAV)

    size_mb = os.path.getsize(OUT_MP4) / (1024.0 * 1024.0)
    print(f"3/3 Done! Video saved to {OUT_MP4} ({size_mb:.2f} MB)")


if __name__ == "__main__":
    main()

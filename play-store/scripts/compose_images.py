#!/usr/bin/env python3
"""Compose les images de la fiche Google Play à partir des captures brutes (play-store/build/raw/).

Produit dans play-store/images/ :
  icon-512.png                       icône de la fiche (512 × 512)
  feature-graphic-<lang>.png         bannière (1024 × 500)
  screenshots-<lang>/NN-*.png        7 captures légendées (1080 × 1920)
Police : DejaVu Sans (paquet fonts-dejavu-core sur Ubuntu / Debian).
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(HERE, "..", "build", "raw")
OUT = os.path.join(HERE, "..", "images")
FONT_DIRS = ["/usr/share/fonts/truetype/dejavu", "/usr/share/fonts/dejavu", "/Library/Fonts", "C:/Windows/Fonts"]

BLUE_TOP, BLUE_BOTTOM = (30, 99, 184), (12, 38, 82)
ICON_BLUE = (30, 136, 229)
WHITE, GOLD = (245, 248, 255), (255, 202, 40)

CAPTIONS = {
    "fr": {
        "01-overlay": "Clic automatique\nsur l'appli de votre choix",
        "02-apps": "Choisissez l'appli,\nla cible s'ouvre dessus",
        "03-home": "Réglez la vitesse :\n1 à 1200 clics par minute",
        "04-points": "Takbiss Pro :\njusqu'à 10 points enchaînés",
        "05-cycles": "Cycles clic / pause,\nfixes ou aléatoires",
        "06-pause": "Pause, puis reprise\nautomatique",
        "07-consent": "Transparent :\nvous gardez le contrôle",
    },
    "en": {
        "01-overlay": "Auto clicker,\non top of any app",
        "02-apps": "Pick the app,\nthe target opens on it",
        "03-home": "Set the speed:\n1 to 1200 taps per minute",
        "04-points": "Takbiss Pro:\nup to 10 points in a row",
        "05-cycles": "Tap / pause cycles,\nfixed or random",
        "06-pause": "Pause, then resume\nautomatically",
        "07-consent": "Transparent:\nyou stay in control",
    },
}
BANNER = {
    "fr": "Clic automatique réglable :\n1 à 1200 clics par minute,\ncycles clic / pause avec Pro",
    "en": "Adjustable auto clicker:\n1 to 1200 taps per minute,\ntap / pause cycles with Pro",
}


def font(bold, size):
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    for d in FONT_DIRS:
        p = os.path.join(d, name)
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    sys.exit(f"Police {name} introuvable : installer fonts-dejavu-core")


def gradient(w, h):
    top = Image.new("RGB", (w, h), BLUE_TOP)
    bottom = Image.new("RGB", (w, h), BLUE_BOTTOM)
    mask = Image.linear_gradient("L").resize((w, h))
    return Image.composite(bottom, top, mask)


def rounded(img, radius):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius, fill=255)
    out = img.convert("RGBA")
    out.putalpha(mask)
    return out


def paste_with_shadow(canvas, img, xy, radius, blur=24, offset=12):
    pad = blur * 2
    shadow = Image.new("RGBA", (img.width + pad * 2, img.height + pad * 2), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((pad, pad, pad + img.width, pad + img.height), radius, fill=(0, 0, 0, 150))
    shadow = shadow.filter(ImageFilter.GaussianBlur(blur))
    canvas.alpha_composite(shadow, (xy[0] - pad, xy[1] - pad + offset))
    canvas.alpha_composite(rounded(img, radius), xy)


def icon(size=512):
    """Icône de la fiche : la cible blanche de l'application sur fond bleu (carré plein, Google arrondit)."""
    s = 4  # suréchantillonnage pour des bords lisses
    big = size * s
    img = Image.new("RGB", (big, big), ICON_BLUE)
    d = ImageDraw.Draw(img)
    c = big / 2

    def disc(r, fill):
        d.ellipse((c - r, c - r, c + r, c + r), fill=fill)

    disc(big * 0.30, WHITE)
    disc(big * 0.21, ICON_BLUE)
    disc(big * 0.08, WHITE)
    return img.resize((size, size), Image.LANCZOS)


def screenshot(lang, name, caption):
    w, h, top = 1080, 1920, 380
    canvas = gradient(w, h).convert("RGBA")
    d = ImageDraw.Draw(canvas)
    size = 64
    # Réduit la police si une ligne dépasse la largeur (marge de 60 px de chaque côté).
    while size > 36 and d.multiline_textbbox((0, 0), caption, font=font(True, size), spacing=18)[2] > w - 120:
        size -= 2
    d.multiline_text((w // 2, 200), caption, font=font(True, size), fill=WHITE, anchor="mm", align="center", spacing=18)
    shot = Image.open(os.path.join(RAW, name + ".png")).convert("RGB")
    scale = (h - top - 40) / shot.height
    shot = shot.resize((int(shot.width * scale), int(shot.height * scale)), Image.LANCZOS)
    paste_with_shadow(canvas, shot, ((w - shot.width) // 2, top), 36)
    return canvas.convert("RGB")


def banner(lang, ic):
    w, h = 1024, 500
    canvas = gradient(w, h).convert("RGBA")
    d = ImageDraw.Draw(canvas)
    paste_with_shadow(canvas, ic.resize((190, 190), Image.LANCZOS), (52, 70), 44, blur=16, offset=8)
    d.text((268, 74), "Takbiss", font=font(True, 84), fill=WHITE)
    d.text((272, 176), "Auto Clicker", font=font(True, 38), fill=GOLD)
    d.multiline_text((56, 300), BANNER[lang], font=font(False, 27), fill=WHITE, spacing=10)
    # Aperçu du panneau flottant en action, à droite.
    shot = Image.open(os.path.join(RAW, "04-points.png")).convert("RGB")
    shot = shot.resize((250, int(250 * shot.height / shot.width)), Image.LANCZOS).crop((0, 20, 250, 440))
    paste_with_shadow(canvas, shot, (w - 250 - 50, 40), 22, blur=16, offset=8)
    return canvas.convert("RGB")


def main():
    if not os.path.isdir(RAW):
        sys.exit("Captures brutes absentes : lancer d'abord StoreImagesTest (voir play-store/README.md)")
    os.makedirs(OUT, exist_ok=True)
    ic = icon()
    ic.save(os.path.join(OUT, "icon-512.png"), optimize=True)
    for lang, caps in CAPTIONS.items():
        folder = os.path.join(OUT, f"screenshots-{lang}")
        os.makedirs(folder, exist_ok=True)
        for name, caption in caps.items():
            screenshot(lang, name, caption).save(os.path.join(folder, name + ".png"), optimize=True)
        banner(lang, ic).save(os.path.join(OUT, f"feature-graphic-{lang}.png"), optimize=True)
    for root, _, files in sorted(os.walk(OUT)):
        for f in sorted(files):
            p = os.path.join(root, f)
            print(os.path.relpath(p, OUT), Image.open(p).size)


if __name__ == "__main__":
    main()

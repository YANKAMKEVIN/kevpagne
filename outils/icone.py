#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Pagne du tisserin, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Tiko, le tisserin (le même dessin que dans le jeu, voir
ui/components/Mascot.kt : tête d'or, masque noir, œil rouge, bec conique), en très gros plan sur un
pagne indigo à losanges : pas de texte, lisible à 48 px. La variante de saison (fin d'année) le coiffe
d'un foulard de kente vert, or et rouge, piqué d'une étoile.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

FEATHER = "#F2C11D"
FEATHER_DEEP = "#C98F0A"
MASK = "#2A1D14"
BEAK = "#5A4636"
THREAD = "#E3D2B0"
EYE = "#B8322A"
LOOM = "#8E5A33"
LOOM_DARK = "#5C3418"
LEAF = "#4F8A3C"
SUN_DEEP = "#D9870B"
INDIGO = "#1C2763"
INDIGO_MID = "#34529E"
INDIGO_LIGHT = "#6F95CF"
CREAM = "#F7EEDC"


def foulard(saison: bool) -> str:
    """En saison : un foulard de kente noué sur le crâne (bandes vertes, or, rouges) et une étoile."""
    if not saison:
        return ""
    return (
        '<defs><clipPath id="f"><path d="M28 26Q50 2 72 26Q50 17 28 26Z"/></clipPath></defs>'
        '<path d="M28 26Q50 2 72 26Q50 17 28 26Z" fill="#F3C43A"/>'
        '<g clip-path="url(#f)">'
        '<rect x="20" y="8" width="60" height="3.5" fill="#17703A"/><rect x="20" y="14" width="60" height="3.5" fill="#C2341F"/>'
        '<rect x="20" y="20" width="60" height="3" fill="#17703A"/>'
        '</g>'
        '<path d="M70 22q9-2 12 5q-7 0-12-2z" fill="#C2341F"/>'
        '<path d="M50 4l1.8 3.7 4 .5-3 2.8.8 4-3.6-2-3.6 2 .8-4-3-2.8 4-.5z" fill="#FFF3C4"/>'
    )


def tete(saison: bool = False) -> str:
    """La tête de Tiko, repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse)."""
    eyes = "".join(
        f'<circle cx="{x}" cy="34" r="5.4" fill="{THREAD}"/><circle cx="{x}" cy="34" r="4.2" fill="{EYE}"/>'
        f'<circle cx="{x}" cy="34" r="2.2" fill="{MASK}"/><circle cx="{x - 1.3}" cy="32.6" r="1.1" fill="#fff"/>'
        for x in (41, 59)
    )
    return (
        f'<circle cx="50" cy="32" r="22" fill="{FEATHER_DEEP}"/><circle cx="50" cy="32" r="20.8" fill="{FEATHER}"/>'
        f'<path d="M31 30Q50 22 69 30Q66 52 50 56Q34 52 31 30Z" fill="{MASK}"/>'
        + eyes
        + f'<path d="M44 40L56 40L50 51Z" fill="{BEAK}"/>'
        '<path d="M47 41L49.5 47" stroke="#fff" stroke-opacity=".35" stroke-width="1" stroke-linecap="round"/>'
        f'<circle cx="30" cy="40" r="3.5" fill="{SUN_DEEP}" opacity=".45"/><circle cx="70" cy="40" r="3.5" fill="{SUN_DEEP}" opacity=".45"/>'
        + foulard(saison)
    )


def aile(x: float, y: float, angle: float, miroir: bool) -> str:
    left = x - 30 if miroir else x
    stripes = "".join(
        f'<path d="M{left + i * 6 if miroir else left + 30 - i * 6} {y - 5}v10" stroke="{MASK}" stroke-width="1.4"/>'
        for i in (1, 2, 3)
    )
    return (
        f'<g transform="rotate({angle} {x} {y})">'
        f'<ellipse cx="{left + 15}" cy="{y}" rx="16" ry="9" fill="{LOOM_DARK}"/>'
        f'<ellipse cx="{left + 15}" cy="{y}" rx="15" ry="8" fill="{FEATHER_DEEP}"/>{stripes}</g>'
    )


def tiko(saison: bool = False) -> str:
    """Tiko en entier, sur sa branche : queue en éventail, corps d'or, ailes rayées, puis la tête."""
    tail = "".join(
        f'<g transform="rotate({10 + i * 14} 62 80)"><ellipse cx="73" cy="80" rx="13" ry="4" fill="{LOOM_DARK}"/></g>' for i in range(3)
    )
    return (
        '<ellipse cx="50" cy="95" rx="30" ry="3" fill="#301808" opacity=".2"/>'
        f'<path d="M8 89L92 87" stroke="{LOOM_DARK}" stroke-width="4.5" stroke-linecap="round"/>'
        f'<path d="M10 88.5L90 86.5" stroke="{LOOM}" stroke-width="1.6" stroke-linecap="round"/>'
        f'<path d="M84 87Q96 78 98 70Q86 74 84 87Z" fill="{LEAF}"/>'
        + tail
        + f'<circle cx="50" cy="67" r="23" fill="{FEATHER_DEEP}"/><circle cx="50" cy="67" r="21.5" fill="{FEATHER}"/>'
        '<ellipse cx="50" cy="72" rx="13" ry="12" fill="#fff" opacity=".25"/>'
        f'<path d="M43 84v5M40 89h6M57 84v5M54 89h6" stroke="{BEAK}" stroke-width="2.2" stroke-linecap="round"/>'
        + aile(31, 57, -72, True)
        + aile(69, 57, 72, False)
        + tete(saison)
    )


def pagne(shape: str) -> str:
    """Fond de pagne indigo (adire) : des losanges plus clairs, comme une toile teinte à la réserve."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{INDIGO_MID}"/><stop offset="1" stop-color="{INDIGO}"/></radialGradient>'
        '<pattern id="l" width="20" height="20" patternUnits="userSpaceOnUse">'
        f'<path d="M10 2L18 10L10 18L2 10Z" fill="none" stroke="{INDIGO_LIGHT}" stroke-opacity=".45" stroke-width="1.6"/>'
        f'<circle cx="10" cy="10" r="1.8" fill="{INDIGO_LIGHT}" fill-opacity=".55"/></pattern></defs>'
        + shape
        + shape.replace('url(#g)', 'url(#l)')
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Tiko en entier, centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{tiko(saison)}</g>'


def visage(scale: float, saison: bool = False) -> str:
    """Gros plan sur la tête de Tiko (centre de la tête au centre du canevas)."""
    return f'<g transform="translate({50 - 50 * scale} {54 - 36 * scale}) scale({scale})">{tete(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(pagne('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + visage(1.5, saison))


def premier_plan() -> str:
    """Icône adaptative : la tête de Tiko dans la zone sûre (66 % du canevas), fond fourni à part."""
    return svg(visage(1.0))


def arriere_plan() -> str:
    return svg(pagne('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Tiko seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein() -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(pagne('<rect width="100" height="100" fill="url(#g)"/>') + visage(1.4))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, INDIGO)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")

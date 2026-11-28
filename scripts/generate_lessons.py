#!/usr/bin/env python3
"""Generates the bundled lesson catalogue (assets/lessons/*.json).

Why a generator instead of hand-written JSON: a lesson is a set of vector guides, and writing
20+ files of sampled coordinates by hand is where copy/paste errors creep in. The geometry helpers
below (circle, arc, ellipse, bezier, polyline) keep every lesson consistent, and the output is
plain JSON that the app parses at runtime -- the generator is a dev tool, not part of the APK.

Usage:
    python scripts/generate_lessons.py [output_dir]

Default output_dir is app/src/main/assets/lessons.
"""
from __future__ import annotations

import json
import math
import os
import sys

SCHEMA_VERSION = 1

Point = tuple[float, float]


# --------------------------------------------------------------------------------------
# geometry helpers (all coordinates normalised 0..1 of the canvas)
# --------------------------------------------------------------------------------------
def _round(value: float) -> float:
    return round(max(0.0, min(1.0, value)), 4)


def circle(cx: float, cy: float, r: float, start: float = 0.0, end: float = 360.0, samples: int = 24) -> list[Point]:
    step = (end - start) / samples
    return [
        (_round(cx + r * math.cos(math.radians(start + step * i))),
         _round(cy + r * math.sin(math.radians(start + step * i))))
        for i in range(samples + 1)
    ]


def ellipse(cx: float, cy: float, rx: float, ry: float, start: float = 0.0, end: float = 360.0, samples: int = 24) -> list[Point]:
    step = (end - start) / samples
    return [
        (_round(cx + rx * math.cos(math.radians(start + step * i))),
         _round(cy + ry * math.sin(math.radians(start + step * i))))
        for i in range(samples + 1)
    ]


def line(x1: float, y1: float, x2: float, y2: float, samples: int = 6) -> list[Point]:
    return [(_round(x1 + (x2 - x1) * i / samples), _round(y1 + (y2 - y1) * i / samples)) for i in range(samples + 1)]


def polyline(points: list[Point]) -> list[Point]:
    return [(_round(x), _round(y)) for x, y in points]


def bezier(p0: Point, p1: Point, p2: Point, p3: Point, samples: int = 18) -> list[Point]:
    result = []
    for i in range(samples + 1):
        t = i / samples
        u = 1 - t
        x = u**3 * p0[0] + 3 * u * u * t * p1[0] + 3 * u * t * t * p2[0] + t**3 * p3[0]
        y = u**3 * p0[1] + 3 * u * u * t * p1[1] + 3 * u * t * t * p2[1] + t**3 * p3[1]
        result.append((_round(x), _round(y)))
    return result


def guide(points: list[Point], closed: bool = False, width: float = 0.006, role: str = "main") -> dict:
    return {
        "points": [{"x": x, "y": y} for x, y in points],
        "closed": closed,
        "width": width,
        "role": role,
    }


def step(es: str, en: str, guides: list[dict], hint_es: str | None = None, hint_en: str | None = None) -> dict:
    data = {"title": {"es": es, "en": en}, "guides": guides}
    if hint_es:
        data["hint"] = {"es": hint_es, "en": hint_en or hint_es}
    return data


def lesson(
    lesson_id: str,
    title_es: str,
    title_en: str,
    description_es: str,
    description_en: str,
    level: str,
    minutes: int,
    tags: list[str],
    steps: list[dict],
) -> dict:
    return {
        "schemaVersion": SCHEMA_VERSION,
        "id": lesson_id,
        "title": {"es": title_es, "en": title_en},
        "description": {"es": description_es, "en": description_en},
        "level": level,
        "estimatedMinutes": minutes,
        "tags": tags,
        "steps": steps,
    }


# --------------------------------------------------------------------------------------
# lessons
# --------------------------------------------------------------------------------------
def build_lessons() -> list[dict]:
    lessons: list[dict] = []

    # ---------------- BEGINNER ----------------
    lessons.append(lesson(
        "manzana", "Manzana", "Apple",
        "Una manzana con hoja en cuatro trazos.", "An apple with a leaf in four strokes.",
        "beginner", 4, ["comida", "formas"],
        [
            step("Cuerpo", "Body",
                 [guide(circle(0.5, 0.58, 0.22, samples=28), closed=True, width=0.007)],
                 "Empieza por un círculo un poco ancho.", "Start with a slightly wide circle."),
            step("Hueco superior", "Top dimple",
                 [guide(bezier((0.39, 0.40), (0.45, 0.35), (0.55, 0.35), (0.61, 0.40)), width=0.005, role="accent")],
                 "Dos curvas suaves marcan el corazón de la manzana.", "Two soft curves mark the apple's core."),
            step("Tallo", "Stem",
                 [guide(bezier((0.50, 0.37), (0.50, 0.31), (0.51, 0.26), (0.53, 0.22)), width=0.006)],
                 "Un tallo corto y algo torcido.", "A short, slightly bent stem."),
            step("Hoja", "Leaf",
                 [guide(bezier((0.55, 0.25), (0.60, 0.19), (0.68, 0.21), (0.63, 0.27)), width=0.005, role="detail"),
                  guide(bezier((0.63, 0.27), (0.68, 0.21), (0.60, 0.19), (0.55, 0.25)), width=0.005, role="detail")],
                 "La hoja es una lente: dos curvas enfrentadas.", "The leaf is a lens: two facing curves."),
        ],
    ))

    lessons.append(lesson(
        "taza", "Taza", "Cup",
        "Una taza humeante para practicar curvas y elipses.", "A steaming cup to practise curves and ellipses.",
        "beginner", 5, ["objetos", "formas"],
        [
            step("Boca", "Rim",
                 [guide(ellipse(0.45, 0.34, 0.20, 0.07, samples=22), closed=True, width=0.006)],
                 "La boca de la taza es una elipse achatada.", "The rim is a flattened ellipse."),
            step("Cuerpo", "Body",
                 [guide(polyline([(0.25, 0.34), (0.29, 0.68)]), width=0.006),
                  guide(polyline([(0.65, 0.34), (0.61, 0.68)]), width=0.006),
                  guide(ellipse(0.45, 0.68, 0.16, 0.05, samples=20), width=0.006)],
                 "Baja los dos lados y cierra con otra elipse.", "Drop both sides and close with another ellipse."),
            step("Asa", "Handle",
                 [guide(bezier((0.66, 0.40), (0.80, 0.40), (0.80, 0.58), (0.63, 0.58)), width=0.006, role="accent")],
                 "El asa es una C generosa.", "The handle is a generous C."),
            step("Vapor", "Steam",
                 [guide(bezier((0.40, 0.26), (0.36, 0.19), (0.45, 0.15), (0.41, 0.08)), width=0.004, role="detail"),
                  guide(bezier((0.52, 0.26), (0.48, 0.18), (0.57, 0.14), (0.53, 0.07)), width=0.004, role="detail")],
                 "Dos ondas que suben.", "Two waves drifting up."),
        ],
    ))

    lessons.append(lesson(
        "casa", "Casa", "House",
        "Rectángulos, un triángulo y una puerta.", "Rectangles, a triangle and a door.",
        "beginner", 4, ["arquitectura", "formas"],
        [
            step("Muros", "Walls",
                 [guide(polyline([(0.28, 0.72), (0.28, 0.46), (0.72, 0.46), (0.72, 0.72), (0.28, 0.72)]), width=0.007)],
                 "Un rectángulo firme para la base.", "A firm rectangle for the base."),
            step("Tejado", "Roof",
                 [guide(polyline([(0.24, 0.46), (0.50, 0.26), (0.76, 0.46)]), width=0.007, role="accent")],
                 "El tejado es un triángulo abierto.", "The roof is an open triangle."),
            step("Puerta y ventana", "Door and window",
                 [guide(polyline([(0.44, 0.72), (0.44, 0.58), (0.54, 0.58), (0.54, 0.72)]), width=0.005, role="detail"),
                  guide(polyline([(0.60, 0.56), (0.68, 0.56), (0.68, 0.62), (0.60, 0.62), (0.60, 0.56)]), width=0.005, role="detail")],
                 "Una puerta baja y una ventana cuadrada.", "A low door and a square window."),
            step("Chimenea", "Chimney",
                 [guide(polyline([(0.60, 0.36), (0.60, 0.28), (0.66, 0.28), (0.66, 0.40)]), width=0.005, role="detail")],
                 "Añade la chimenea sobre el tejado.", "Add the chimney on the roof."),
        ],
    ))

    lessons.append(lesson(
        "sol-y-mar", "Sol y mar", "Sun and sea",
        "Un horizonte limpio y un sol redondo.", "A clean horizon and a round sun.",
        "beginner", 3, ["naturaleza", "paisaje"],
        [
            step("Horizonte", "Horizon",
                 [guide(line(0.10, 0.60, 0.90, 0.60), width=0.006)],
                 "Una línea recta y tranquila.", "A calm, straight line."),
            step("Sol", "Sun",
                 [guide(circle(0.72, 0.36, 0.12, samples=26), closed=True, width=0.007, role="accent")],
                 "El sol va por encima del horizonte.", "The sun sits above the horizon."),
            step("Olas", "Waves",
                 [guide(bezier((0.12, 0.72), (0.24, 0.67), (0.34, 0.77), (0.46, 0.72)), width=0.005, role="detail"),
                  guide(bezier((0.50, 0.80), (0.62, 0.75), (0.72, 0.85), (0.86, 0.80)), width=0.005, role="detail")],
                 "Ondas suaves bajo la línea.", "Soft waves under the line."),
        ],
    ))

    lessons.append(lesson(
        "hoja", "Hoja", "Leaf",
        "Dos curvas y una nervadura.", "Two curves and a vein.",
        "beginner", 3, ["naturaleza"],
        [
            step("Contorno", "Outline",
                 [guide(bezier((0.30, 0.70), (0.28, 0.36), (0.62, 0.18), (0.74, 0.30)), width=0.006),
                  guide(bezier((0.74, 0.30), (0.80, 0.52), (0.54, 0.76), (0.30, 0.70)), width=0.006)],
                 "Curva de ida y curva de vuelta.", "One curve out, one curve back."),
            step("Nervadura", "Vein",
                 [guide(bezier((0.31, 0.69), (0.45, 0.55), (0.58, 0.44), (0.73, 0.31)), width=0.005, role="accent")],
                 "La nervadura cruza la hoja.", "The vein crosses the leaf."),
            step("Tallo", "Stem",
                 [guide(line(0.30, 0.70, 0.22, 0.84), width=0.005, role="detail")],
                 "Un tallo corto hacia abajo.", "A short stem downwards."),
        ],
    ))

    lessons.append(lesson(
        "globo", "Globo", "Balloon",
        "Un círculo, un nudo y un hilo ondulado.", "A circle, a knot and a wavy string.",
        "beginner", 3, ["objetos", "fiesta"],
        [
            step("Globo", "Balloon",
                 [guide(ellipse(0.50, 0.40, 0.18, 0.21, samples=26), closed=True, width=0.007)],
                 "Un óvalo alto, no perfecto.", "A tall oval, not perfect."),
            step("Nudo", "Knot",
                 [guide(polyline([(0.47, 0.61), (0.53, 0.61), (0.51, 0.65), (0.49, 0.65), (0.47, 0.61)]), width=0.004, role="detail")],
                 "Un pequeño triángulo en la base.", "A tiny triangle at the base."),
            step("Hilo", "String",
                 [guide(bezier((0.50, 0.65), (0.44, 0.76), (0.58, 0.84), (0.50, 0.94)), width=0.004, role="detail")],
                 "El hilo cae con una curva.", "The string falls with a curve."),
        ],
    ))

    lessons.append(lesson(
        "pez", "Pez", "Fish",
        "Cuerpo ovalado, cola y ojo.", "Oval body, tail and eye.",
        "beginner", 4, ["animales", "mar"],
        [
            step("Cuerpo", "Body",
                 [guide(ellipse(0.46, 0.50, 0.24, 0.15, samples=26), closed=True, width=0.007)],
                 "El cuerpo es un óvalo horizontal.", "The body is a horizontal oval."),
            step("Cola", "Tail",
                 [guide(polyline([(0.70, 0.50), (0.86, 0.38), (0.82, 0.50), (0.86, 0.62), (0.70, 0.50)]), width=0.006, role="accent")],
                 "La cola es un abanico de tres lados.", "The tail is a three-sided fan."),
            step("Ojo", "Eye",
                 [guide(circle(0.32, 0.46, 0.03, samples=14), closed=True, width=0.004, role="detail")],
                 "Un ojo pequeño cerca de la boca.", "A small eye near the mouth."),
            step("Aleta", "Fin",
                 [guide(bezier((0.44, 0.36), (0.48, 0.30), (0.56, 0.30), (0.58, 0.37)), width=0.004, role="detail")],
                 "Una aleta sobre el lomo.", "A fin on the back."),
        ],
    ))

    # ---------------- INTERMEDIATE ----------------
    lessons.append(lesson(
        "gato", "Gato", "Cat",
        "Cabeza, orejas y hocico en cinco pasos.", "Head, ears and muzzle in five steps.",
        "intermediate", 7, ["animales"],
        [
            step("Cabeza", "Head",
                 [guide(circle(0.50, 0.46, 0.20, samples=28), closed=True, width=0.007)],
                 "Un círculo ligeramente ancho.", "A slightly wide circle."),
            step("Orejas", "Ears",
                 [guide(polyline([(0.36, 0.32), (0.34, 0.16), (0.48, 0.28)]), width=0.006, role="accent"),
                  guide(polyline([(0.64, 0.32), (0.66, 0.16), (0.52, 0.28)]), width=0.006, role="accent")],
                 "Dos triángulos apoyados en el círculo.", "Two triangles resting on the circle."),
            step("Ojos", "Eyes",
                 [guide(ellipse(0.42, 0.44, 0.045, 0.035, samples=16), closed=True, width=0.004, role="detail"),
                  guide(ellipse(0.58, 0.44, 0.045, 0.035, samples=16), closed=True, width=0.004, role="detail")],
                 "Ojos almendrados, separados.", "Almond eyes, spaced apart."),
            step("Hocico", "Muzzle",
                 [guide(polyline([(0.46, 0.56), (0.50, 0.53), (0.54, 0.56)]), width=0.004, role="detail"),
                  guide(bezier((0.50, 0.56), (0.47, 0.62), (0.45, 0.60), (0.47, 0.58)), width=0.003, role="detail"),
                  guide(bezier((0.50, 0.56), (0.53, 0.62), (0.55, 0.60), (0.53, 0.58)), width=0.003, role="detail")],
                 "Nariz y boca con dos curvas.", "Nose and mouth with two curves."),
            step("Bigotes", "Whiskers",
                 [guide(line(0.34, 0.54, 0.22, 0.52), width=0.003, role="detail"),
                  guide(line(0.34, 0.58, 0.22, 0.60), width=0.003, role="detail"),
                  guide(line(0.66, 0.54, 0.78, 0.52), width=0.003, role="detail"),
                  guide(line(0.66, 0.58, 0.78, 0.60), width=0.003, role="detail")],
                 "Cuatro bigotes cortos.", "Four short whiskers."),
        ],
    ))

    lessons.append(lesson(
        "perro", "Perro", "Dog",
        "Cabeza con orejas caídas y hocico.", "Head with floppy ears and a muzzle.",
        "intermediate", 7, ["animales"],
        [
            step("Cabeza", "Head",
                 [guide(ellipse(0.50, 0.45, 0.19, 0.20, samples=26), closed=True, width=0.007)],
                 "Un óvalo algo más alto que ancho.", "An oval a little taller than wide."),
            step("Orejas", "Ears",
                 [guide(bezier((0.32, 0.34), (0.22, 0.42), (0.22, 0.58), (0.33, 0.60)), width=0.006, role="accent"),
                  guide(bezier((0.68, 0.34), (0.78, 0.42), (0.78, 0.58), (0.67, 0.60)), width=0.006, role="accent")],
                 "Orejas caídas pegadas a la cabeza.", "Floppy ears against the head."),
            step("Hocico", "Muzzle",
                 [guide(ellipse(0.50, 0.56, 0.09, 0.07, samples=18), closed=True, width=0.005, role="detail")],
                 "Un hocico redondo en el centro.", "A round muzzle in the centre."),
            step("Ojos y nariz", "Eyes and nose",
                 [guide(circle(0.43, 0.42, 0.022, samples=12), closed=True, width=0.003, role="detail"),
                  guide(circle(0.57, 0.42, 0.022, samples=12), closed=True, width=0.003, role="detail"),
                  guide(ellipse(0.50, 0.53, 0.025, 0.018, samples=12), closed=True, width=0.003, role="detail")],
                 "Dos ojos y una nariz pequeña.", "Two eyes and a small nose."),
            step("Lengua", "Tongue",
                 [guide(bezier((0.47, 0.62), (0.48, 0.68), (0.54, 0.68), (0.53, 0.62)), width=0.003, role="detail")],
                 "Un detalle simpático.", "A friendly detail."),
        ],
    ))

    lessons.append(lesson(
        "arbol", "Árbol", "Tree",
        "Tronco firme y copa de nubes.", "A firm trunk and a cloud-like canopy.",
        "intermediate", 6, ["naturaleza"],
        [
            step("Tronco", "Trunk",
                 [guide(polyline([(0.45, 0.82), (0.47, 0.52)]), width=0.006),
                  guide(polyline([(0.55, 0.82), (0.53, 0.52)]), width=0.006)],
                 "Dos líneas casi paralelas.", "Two nearly parallel lines."),
            step("Copa", "Canopy",
                 [guide(bezier((0.30, 0.52), (0.24, 0.30), (0.50, 0.16), (0.62, 0.28)), width=0.006),
                  guide(bezier((0.62, 0.28), (0.80, 0.26), (0.82, 0.50), (0.70, 0.54)), width=0.006),
                  guide(bezier((0.70, 0.54), (0.60, 0.62), (0.38, 0.62), (0.30, 0.52)), width=0.006)],
                 "Tres curvas hacen la copa.", "Three curves make the canopy."),
            step("Ramas", "Branches",
                 [guide(line(0.48, 0.58, 0.38, 0.44), width=0.004, role="accent"),
                  guide(line(0.52, 0.56, 0.62, 0.42), width=0.004, role="accent")],
                 "Dos ramas dentro de la copa.", "Two branches inside the canopy."),
            step("Suelo", "Ground",
                 [guide(bezier((0.18, 0.84), (0.38, 0.80), (0.62, 0.88), (0.84, 0.84)), width=0.004, role="detail")],
                 "Una línea de tierra suave.", "A soft ground line."),
        ],
    ))

    lessons.append(lesson(
        "seta", "Seta", "Mushroom",
        "Sombrero curvo y pie recto.", "A curved cap and a straight stem.",
        "intermediate", 5, ["naturaleza"],
        [
            step("Sombrero", "Cap",
                 [guide(bezier((0.26, 0.48), (0.28, 0.22), (0.72, 0.22), (0.74, 0.48)), width=0.007),
                  guide(bezier((0.26, 0.48), (0.42, 0.54), (0.58, 0.54), (0.74, 0.48)), width=0.006)],
                 "Una cúpula y su borde inferior.", "A dome and its lower edge."),
            step("Pie", "Stem",
                 [guide(polyline([(0.42, 0.50), (0.44, 0.78)]), width=0.006),
                  guide(polyline([(0.58, 0.50), (0.56, 0.78)]), width=0.006)],
                 "El pie baja recto.", "The stem goes straight down."),
            step("Lunares", "Spots",
                 [guide(circle(0.40, 0.36, 0.035, samples=12), closed=True, width=0.003, role="detail"),
                  guide(circle(0.56, 0.32, 0.028, samples=12), closed=True, width=0.003, role="detail"),
                  guide(circle(0.62, 0.42, 0.022, samples=12), closed=True, width=0.003, role="detail")],
                 "Tres lunares de tamaños distintos.", "Three spots of different sizes."),
        ],
    ))

    lessons.append(lesson(
        "mariposa", "Mariposa", "Butterfly",
        "Simetría con cuatro alas.", "Symmetry with four wings.",
        "intermediate", 8, ["animales", "simetria"],
        [
            step("Cuerpo", "Body",
                 [guide(ellipse(0.50, 0.52, 0.035, 0.20, samples=18), closed=True, width=0.006)],
                 "Un cuerpo alargado y estrecho.", "A long, narrow body."),
            step("Alas superiores", "Upper wings",
                 [guide(bezier((0.47, 0.40), (0.24, 0.24), (0.14, 0.44), (0.44, 0.50)), width=0.006, role="accent"),
                  guide(bezier((0.53, 0.40), (0.76, 0.24), (0.86, 0.44), (0.56, 0.50)), width=0.006, role="accent")],
                 "Dos alas grandes hacia arriba.", "Two large wings upwards."),
            step("Alas inferiores", "Lower wings",
                 [guide(bezier((0.45, 0.56), (0.26, 0.62), (0.26, 0.80), (0.47, 0.72)), width=0.006, role="accent"),
                  guide(bezier((0.55, 0.56), (0.74, 0.62), (0.74, 0.80), (0.53, 0.72)), width=0.006, role="accent")],
                 "Las alas de abajo son más redondas.", "The lower wings are rounder."),
            step("Antenas", "Antennae",
                 [guide(bezier((0.47, 0.32), (0.43, 0.22), (0.40, 0.18), (0.36, 0.14)), width=0.003, role="detail"),
                  guide(bezier((0.53, 0.32), (0.57, 0.22), (0.60, 0.18), (0.64, 0.14)), width=0.003, role="detail")],
                 "Dos antenas finas y curvas.", "Two fine curved antennae."),
            step("Detalles", "Details",
                 [guide(circle(0.30, 0.42, 0.018, samples=10), closed=True, width=0.003, role="detail"),
                  guide(circle(0.70, 0.42, 0.018, samples=10), closed=True, width=0.003, role="detail")],
                 "Manchas en las alas superiores.", "Spots on the upper wings."),
        ],
    ))

    lessons.append(lesson(
        "barco", "Barco", "Boat",
        "Casco, mástil y vela.", "Hull, mast and sail.",
        "intermediate", 6, ["objetos", "mar"],
        [
            step("Casco", "Hull",
                 [guide(polyline([(0.22, 0.64), (0.30, 0.78), (0.70, 0.78), (0.78, 0.64), (0.22, 0.64)]), width=0.007)],
                 "El casco es un trapecio.", "The hull is a trapezoid."),
            step("Mástil", "Mast",
                 [guide(line(0.50, 0.64, 0.50, 0.20), width=0.006)],
                 "Un mástil vertical en el centro.", "A vertical mast in the centre."),
            step("Vela", "Sail",
                 [guide(polyline([(0.52, 0.24), (0.74, 0.60), (0.52, 0.60), (0.52, 0.24)]), width=0.006, role="accent")],
                 "La vela se apoya en el mástil.", "The sail leans on the mast."),
            step("Agua", "Water",
                 [guide(bezier((0.14, 0.84), (0.32, 0.80), (0.48, 0.88), (0.66, 0.83)), width=0.004, role="detail"),
                  guide(bezier((0.58, 0.90), (0.72, 0.86), (0.82, 0.92), (0.90, 0.88)), width=0.004, role="detail")],
                 "Dos ondas bajo el casco.", "Two waves under the hull."),
        ],
    ))

    lessons.append(lesson(
        "pajarito", "Pajarito", "Little bird",
        "Cuerpo redondo, ala y pico.", "Round body, wing and beak.",
        "intermediate", 6, ["animales"],
        [
            step("Cuerpo", "Body",
                 [guide(ellipse(0.48, 0.52, 0.20, 0.16, samples=26), closed=True, width=0.007)],
                 "Un óvalo inclinado.", "A tilted oval."),
            step("Cabeza", "Head",
                 [guide(circle(0.66, 0.36, 0.11, samples=20), closed=True, width=0.006)],
                 "La cabeza se apoya en el cuerpo.", "The head rests on the body."),
            step("Pico", "Beak",
                 [guide(polyline([(0.76, 0.34), (0.86, 0.37), (0.76, 0.41)]), width=0.004, role="accent")],
                 "Un pico triangular.", "A triangular beak."),
            step("Ala", "Wing",
                 [guide(bezier((0.36, 0.46), (0.44, 0.40), (0.54, 0.46), (0.50, 0.58)), width=0.005, role="accent")],
                 "El ala es una curva cerrada.", "The wing is a closed curve."),
            step("Cola y ojo", "Tail and eye",
                 [guide(polyline([(0.30, 0.52), (0.16, 0.44), (0.20, 0.58), (0.30, 0.56)]), width=0.004, role="detail"),
                  guide(circle(0.68, 0.33, 0.018, samples=10), closed=True, width=0.003, role="detail")],
                 "La cola apunta hacia atrás.", "The tail points backwards."),
        ],
    ))

    # ---------------- ADVANCED ----------------
    lessons.append(lesson(
        "rostro", "Rostro", "Face",
        "Proporciones básicas de un rostro frontal.", "Basic proportions of a frontal face.",
        "advanced", 12, ["figura", "retrato"],
        [
            step("Óvalo", "Oval",
                 [guide(ellipse(0.50, 0.48, 0.17, 0.24, samples=30), closed=True, width=0.007)],
                 "El rostro es un óvalo vertical.", "The face is a vertical oval."),
            step("Eje de ojos", "Eye line",
                 [guide(line(0.34, 0.45, 0.66, 0.45), width=0.003, role="detail")],
                 "Los ojos van a media altura.", "Eyes sit halfway down."),
            step("Ojos", "Eyes",
                 [guide(bezier((0.36, 0.45), (0.40, 0.41), (0.46, 0.41), (0.48, 0.45)), width=0.004),
                  guide(bezier((0.52, 0.45), (0.54, 0.41), (0.60, 0.41), (0.64, 0.45)), width=0.004),
                  guide(bezier((0.36, 0.45), (0.40, 0.49), (0.46, 0.49), (0.48, 0.45)), width=0.004),
                  guide(bezier((0.52, 0.45), (0.54, 0.49), (0.60, 0.49), (0.64, 0.45)), width=0.004)],
                 "Cada ojo son dos arcos.", "Each eye is two arcs."),
            step("Nariz", "Nose",
                 [guide(bezier((0.50, 0.47), (0.47, 0.54), (0.48, 0.57), (0.50, 0.57)), width=0.004),
                  guide(bezier((0.50, 0.57), (0.52, 0.57), (0.53, 0.54), (0.50, 0.47)), width=0.003, role="detail")],
                 "La nariz se insinúa, no se dibuja entera.", "Suggest the nose instead of outlining it."),
            step("Boca", "Mouth",
                 [guide(bezier((0.42, 0.66), (0.48, 0.63), (0.52, 0.63), (0.58, 0.66)), width=0.004, role="accent"),
                  guide(bezier((0.42, 0.66), (0.48, 0.70), (0.52, 0.70), (0.58, 0.66)), width=0.003, role="detail")],
                 "Dos curvas: labio superior e inferior.", "Two curves: upper and lower lip."),
        ],
    ))

    lessons.append(lesson(
        "mano", "Mano", "Hand",
        "Palma y cinco dedos simplificados.", "Palm and five simplified fingers.",
        "advanced", 12, ["figura", "anatomia"],
        [
            step("Palma", "Palm",
                 [guide(polyline([(0.36, 0.84), (0.32, 0.56), (0.66, 0.52), (0.70, 0.80), (0.36, 0.84)]), width=0.007)],
                 "La palma es un trapecio redondeado.", "The palm is a rounded trapezoid."),
            step("Dedos", "Fingers",
                 [guide(polyline([(0.36, 0.56), (0.34, 0.30), (0.42, 0.28), (0.44, 0.54)]), width=0.006),
                  guide(polyline([(0.47, 0.53), (0.47, 0.24), (0.55, 0.24), (0.55, 0.52)]), width=0.006),
                  guide(polyline([(0.58, 0.52), (0.61, 0.28), (0.69, 0.30), (0.66, 0.54)]), width=0.006)],
                 "Tres dedos hacia arriba.", "Three fingers upwards."),
            step("Meñique", "Little finger",
                 [guide(polyline([(0.68, 0.54), (0.76, 0.40), (0.82, 0.44), (0.72, 0.60)]), width=0.005, role="accent")],
                 "El meñique es más corto y curvo.", "The little finger is shorter and curved."),
            step("Pulgar", "Thumb",
                 [guide(bezier((0.34, 0.70), (0.22, 0.66), (0.18, 0.76), (0.30, 0.80)), width=0.006, role="accent")],
                 "El pulgar sale hacia un lado.", "The thumb comes out sideways."),
            step("Pliegues", "Creases",
                 [guide(line(0.40, 0.66, 0.62, 0.64), width=0.003, role="detail"),
                  guide(line(0.42, 0.74, 0.64, 0.72), width=0.003, role="detail")],
                 "Dos pliegues dan volumen.", "Two creases add volume."),
        ],
    ))

    lessons.append(lesson(
        "caballo", "Caballo", "Horse",
        "Silueta con cuello, crin y patas.", "Silhouette with neck, mane and legs.",
        "advanced", 15, ["animales"],
        [
            step("Cuerpo", "Body",
                 [guide(bezier((0.28, 0.50), (0.32, 0.36), (0.62, 0.34), (0.66, 0.48)), width=0.007),
                  guide(bezier((0.66, 0.48), (0.68, 0.60), (0.34, 0.62), (0.28, 0.50)), width=0.007)],
                 "El cuerpo es un óvalo grande.", "The body is a large oval."),
            step("Cuello", "Neck",
                 [guide(bezier((0.60, 0.38), (0.70, 0.30), (0.76, 0.26), (0.80, 0.22)), width=0.006),
                  guide(bezier((0.66, 0.48), (0.74, 0.40), (0.78, 0.34), (0.82, 0.28)), width=0.006)],
                 "El cuello sube en diagonal.", "The neck rises diagonally."),
            step("Cabeza", "Head",
                 [guide(polyline([(0.80, 0.22), (0.90, 0.20), (0.92, 0.26), (0.82, 0.28), (0.80, 0.22)]), width=0.005, role="accent")],
                 "Una cabeza alargada y estrecha.", "A long, narrow head."),
            step("Patas", "Legs",
                 [guide(polyline([(0.34, 0.60), (0.32, 0.84)]), width=0.005),
                  guide(polyline([(0.42, 0.61), (0.42, 0.86)]), width=0.005),
                  guide(polyline([(0.56, 0.61), (0.56, 0.86)]), width=0.005),
                  guide(polyline([(0.64, 0.60), (0.66, 0.84)]), width=0.005)],
                 "Cuatro patas rectas.", "Four straight legs."),
            step("Crin y cola", "Mane and tail",
                 [guide(bezier((0.62, 0.34), (0.68, 0.26), (0.74, 0.22), (0.78, 0.18)), width=0.004, role="detail"),
                  guide(bezier((0.28, 0.48), (0.18, 0.52), (0.16, 0.66), (0.20, 0.74)), width=0.004, role="detail")],
                 "La crin sigue el cuello; la cola cae.", "The mane follows the neck; the tail falls."),
        ],
    ))

    lessons.append(lesson(
        "rosa", "Rosa", "Rose",
        "Espiral de pétalos y tallo con hojas.", "A petal spiral with a stem and leaves.",
        "advanced", 14, ["naturaleza", "flores"],
        [
            step("Centro", "Centre",
                 [guide(circle(0.50, 0.42, 0.04, samples=14), closed=True, width=0.004)],
                 "Empieza por el centro apretado.", "Start with the tight centre."),
            step("Espiral", "Spiral",
                 [guide(bezier((0.50, 0.46), (0.42, 0.46), (0.42, 0.36), (0.50, 0.36)), width=0.004),
                  guide(bezier((0.50, 0.36), (0.60, 0.36), (0.60, 0.48), (0.48, 0.48)), width=0.004),
                  guide(bezier((0.48, 0.48), (0.34, 0.48), (0.34, 0.32), (0.50, 0.30)), width=0.004),
                  guide(bezier((0.50, 0.30), (0.68, 0.30), (0.68, 0.52), (0.46, 0.52)), width=0.004)],
                 "Cuatro vueltas cada vez más grandes.", "Four loops, each larger than the last."),
            step("Pétalos", "Petals",
                 [guide(bezier((0.46, 0.52), (0.30, 0.56), (0.30, 0.70), (0.50, 0.70)), width=0.005, role="accent"),
                  guide(bezier((0.50, 0.70), (0.70, 0.70), (0.70, 0.56), (0.54, 0.52)), width=0.005, role="accent")],
                 "Dos pétalos exteriores.", "Two outer petals."),
            step("Tallo", "Stem",
                 [guide(bezier((0.50, 0.70), (0.50, 0.80), (0.48, 0.86), (0.50, 0.94)), width=0.006)],
                 "Un tallo con una curva leve.", "A stem with a slight curve."),
            step("Hojas", "Leaves",
                 [guide(bezier((0.50, 0.80), (0.40, 0.76), (0.34, 0.82), (0.46, 0.84)), width=0.004, role="detail"),
                  guide(bezier((0.50, 0.86), (0.60, 0.82), (0.66, 0.88), (0.54, 0.90)), width=0.004, role="detail")],
                 "Dos hojas alternas.", "Two alternating leaves."),
        ],
    ))

    lessons.append(lesson(
        "dragon", "Dragón", "Dragon",
        "Cabeza, alas y cola en cinco pasos.", "Head, wings and tail in five steps.",
        "advanced", 16, ["fantasia", "animales"],
        [
            step("Cabeza", "Head",
                 [guide(ellipse(0.30, 0.36, 0.11, 0.08, samples=22), closed=True, width=0.006)],
                 "La cabeza es un óvalo inclinado.", "The head is a tilted oval."),
            step("Hocico y cuernos", "Snout and horns",
                 [guide(polyline([(0.37, 0.32), (0.44, 0.33), (0.43, 0.40), (0.37, 0.40)]), width=0.004, role="accent"),
                  guide(polyline([(0.26, 0.30), (0.22, 0.20), (0.28, 0.24)]), width=0.004, role="detail"),
                  guide(polyline([(0.32, 0.29), (0.31, 0.18), (0.36, 0.24)]), width=0.004, role="detail")],
                 "Dos cuernos y un hocico cuadrado.", "Two horns and a boxy snout."),
            step("Cuerpo", "Body",
                 [guide(bezier((0.26, 0.44), (0.22, 0.56), (0.36, 0.64), (0.52, 0.60)), width=0.006),
                  guide(bezier((0.52, 0.60), (0.66, 0.56), (0.70, 0.46), (0.64, 0.40)), width=0.006)],
                 "El cuerpo serpentea hacia la derecha.", "The body snakes to the right."),
            step("Alas", "Wings",
                 [guide(polyline([(0.40, 0.44), (0.46, 0.22), (0.56, 0.30), (0.62, 0.18), (0.64, 0.40)]), width=0.005, role="accent")],
                 "Un ala de murciélago con dos picos.", "A bat wing with two peaks."),
            step("Cola y patas", "Tail and legs",
                 [guide(bezier((0.64, 0.40), (0.78, 0.46), (0.84, 0.60), (0.74, 0.70)), width=0.005, role="detail"),
                  guide(line(0.34, 0.62, 0.32, 0.76), width=0.004, role="detail"),
                  guide(line(0.50, 0.62, 0.52, 0.76), width=0.004, role="detail")],
                 "La cola se enrosca al final.", "The tail curls at the end."),
        ],
    ))

    lessons.append(lesson(
        "ciudad", "Ciudad", "City",
        "Edificios, ventanas y cielo.", "Buildings, windows and sky.",
        "advanced", 14, ["arquitectura", "paisaje"],
        [
            step("Suelo", "Ground",
                 [guide(line(0.08, 0.80, 0.92, 0.80), width=0.005)],
                 "Una línea base para toda la ciudad.", "A baseline for the whole city."),
            step("Edificios", "Buildings",
                 [guide(polyline([(0.12, 0.80), (0.12, 0.46), (0.28, 0.46), (0.28, 0.80)]), width=0.006),
                  guide(polyline([(0.30, 0.80), (0.30, 0.32), (0.48, 0.32), (0.48, 0.80)]), width=0.006),
                  guide(polyline([(0.50, 0.80), (0.50, 0.52), (0.66, 0.52), (0.66, 0.80)]), width=0.006),
                  guide(polyline([(0.68, 0.80), (0.68, 0.40), (0.88, 0.40), (0.88, 0.80)]), width=0.006)],
                 "Cuatro alturas distintas.", "Four different heights."),
            step("Ventanas", "Windows",
                 [guide(polyline([(0.34, 0.38), (0.38, 0.38), (0.38, 0.42), (0.34, 0.42), (0.34, 0.38)]), width=0.003, role="detail"),
                  guide(polyline([(0.40, 0.38), (0.44, 0.38), (0.44, 0.42), (0.40, 0.42), (0.40, 0.38)]), width=0.003, role="detail"),
                  guide(polyline([(0.16, 0.54), (0.20, 0.54), (0.20, 0.58), (0.16, 0.58), (0.16, 0.54)]), width=0.003, role="detail"),
                  guide(polyline([(0.72, 0.48), (0.76, 0.48), (0.76, 0.52), (0.72, 0.52), (0.72, 0.48)]), width=0.003, role="detail")],
                 "Ventanas cuadradas, algunas encendidas.", "Square windows, a few lit."),
            step("Cielo", "Sky",
                 [guide(bezier((0.12, 0.22), (0.30, 0.14), (0.44, 0.24), (0.60, 0.18)), width=0.003, role="detail"),
                  guide(circle(0.82, 0.18, 0.05, samples=14), closed=True, width=0.004, role="detail")],
                 "Nubes y luna llena.", "Clouds and a full moon."),
        ],
    ))

    lessons.append(lesson(
        "ojo", "Ojo detallado", "Detailed eye",
        "Forma, iris, pupila y pestañas.", "Shape, iris, pupil and lashes.",
        "advanced", 13, ["figura", "retrato"],
        [
            step("Contorno", "Outline",
                 [guide(bezier((0.14, 0.50), (0.30, 0.30), (0.70, 0.30), (0.86, 0.50)), width=0.006),
                  guide(bezier((0.14, 0.50), (0.30, 0.70), (0.70, 0.70), (0.86, 0.50)), width=0.006)],
                 "Dos arcos forman la almendra.", "Two arcs form the almond."),
            step("Iris", "Iris",
                 [guide(circle(0.50, 0.50, 0.13, samples=24), closed=True, width=0.005, role="accent")],
                 "El iris es un círculo dentro.", "The iris is a circle inside."),
            step("Pupila", "Pupil",
                 [guide(circle(0.50, 0.50, 0.055, samples=18), closed=True, width=0.004)],
                 "La pupila ocupa el centro.", "The pupil fills the centre."),
            step("Brillo", "Highlight",
                 [guide(circle(0.46, 0.45, 0.022, samples=10), closed=True, width=0.003, role="detail")],
                 "Un punto de luz da vida.", "A dot of light brings it alive."),
            step("Pestañas", "Lashes",
                 [guide(line(0.26, 0.38, 0.22, 0.28), width=0.003, role="detail"),
                  guide(line(0.36, 0.33, 0.34, 0.23), width=0.003, role="detail"),
                  guide(line(0.50, 0.31, 0.50, 0.21), width=0.003, role="detail"),
                  guide(line(0.64, 0.33, 0.66, 0.23), width=0.003, role="detail"),
                  guide(line(0.74, 0.38, 0.78, 0.28), width=0.003, role="detail")],
                 "Cinco pestañas hacia arriba.", "Five lashes upwards."),
        ],
    ))

    return lessons


def validate(items: list[dict]) -> None:
    ids = set()
    for item in items:
        assert item["id"] not in ids, f"duplicate id {item['id']}"
        ids.add(item["id"])
        assert item["steps"], f"{item['id']} has no steps"
        for step_data in item["steps"]:
            assert step_data["title"]["es"], f"{item['id']} step without title"
            assert step_data["guides"], f"{item['id']} step without guides"
            for guide_data in step_data["guides"]:
                assert len(guide_data["points"]) >= 2, f"{item['id']} guide with <2 points"
                for point in guide_data["points"]:
                    assert 0.0 <= point["x"] <= 1.0, f"{item['id']} x out of range"
                    assert 0.0 <= point["y"] <= 1.0, f"{item['id']} y out of range"


def main() -> int:
    here = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    output = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, "app", "src", "main", "assets", "lessons")
    lessons = build_lessons()
    validate(lessons)
    os.makedirs(output, exist_ok=True)
    for item in lessons:
        path = os.path.join(output, f"{item['id']}.json")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(item, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
    levels = {}
    for item in lessons:
        levels[item["level"]] = levels.get(item["level"], 0) + 1
    print(f"wrote {len(lessons)} lessons to {output}")
    print("levels:", levels)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

"""
把字体里的「31」转成 SVG path，供 App icon 使用。

Android 的 VectorDrawable 不支持 <text>，所以图标里的数字必须是轮廓路径。
这个脚本用 fontTools 取字形轮廓，按 108 画布的坐标缩放、摆放，输出可直接放进
VectorDrawable 的 pathData。

用法：
  py tools/icon/make_31.py build/icon-assets/Roboto-Medium.ttf

字体用 Roboto Medium（Apache 2.0），可从 Google Fonts 仓库取：
  https://raw.githubusercontent.com/googlefonts/roboto/main/src/hinted/Roboto-Medium.ttf
字体文件本身不进仓库，只保留生成的 path。
"""

import sys
from pathlib import Path

from fontTools.ttLib import TTFont
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.misc.transform import Transform

# 108 x 108 画布里的排版参数（与 docs/icon/icon-31.html 的 E 方案一致）
TEXT = "31"
BASELINE = 64.0
TARGET_HEIGHT = 30.0
CENTER_X = 54.0
INK = "#2E2A26"
DOTS = [
    (41.2, 78.0, 4.6, "#E689B0"),
    (54.0, 78.0, 4.6, "#CFA63C"),
    (66.8, 78.0, 4.6, "#53B2C7"),
]


def glyph_paths(font_path: Path) -> list[str]:
    font = TTFont(str(font_path))
    cmap = font.getBestCmap()
    glyph_set = font.getGlyphSet()
    hmtx = font["hmtx"]

    names = [cmap[ord(ch)] for ch in TEXT]
    advances = [hmtx[name][0] for name in names]

    min_x = min_y = 1e9
    max_x = max_y = -1e9
    for name in names:
        pen = BoundsPen(glyph_set)
        glyph_set[name].draw(pen)
        if pen.bounds is None:
            continue
        x0, y0, x1, y1 = pen.bounds
        min_x, min_y = min(min_x, x0), min(min_y, y0)
        max_x, max_y = max(max_x, x1), max(max_y, y1)

    if min_x > max_x:
        raise SystemExit("字体里没有可用的 31 轮廓")

    scale = TARGET_HEIGHT / (max_y - min_y)
    total_width = sum(advances) * scale
    cursor = CENTER_X - total_width / 2.0

    paths = []
    for name, advance in zip(names, advances):
        pen = SVGPathPen(glyph_set)
        # x' = scale * x + cursor；y' = -scale * y + baseline（字体 y 向上，SVG y 向下）
        transform = Transform(scale, 0, 0, -scale, cursor, BASELINE)
        glyph_set[name].draw(TransformPen(pen, transform))
        paths.append(pen.getCommands())
        cursor += advance * scale

    return paths


def main() -> None:
    font_path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("build/icon-assets/Roboto-Medium.ttf")
    if not font_path.exists():
        raise SystemExit(f"找不到字体：{font_path}")

    paths = glyph_paths(font_path)
    out_dir = Path("build/icon-assets")
    out_dir.mkdir(parents=True, exist_ok=True)

    (out_dir / "31-paths.txt").write_text("\n".join(paths), encoding="utf-8")

    dot_svg = "".join(
        f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{color}"/>' for cx, cy, r, color in DOTS
    )
    svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108">\n'
        '  <rect width="108" height="108" fill="#FFFFFF"/>\n'
        + "".join(f'  <path d="{d}" fill="{INK}"/>\n' for d in paths)
        + f"  {dot_svg}\n"
        "</svg>\n"
    )
    (out_dir / "31.svg").write_text(svg, encoding="utf-8")
    print(f"paths: {len(paths)}")
    for i, d in enumerate(paths):
        print(f"  path[{i}] length={len(d)}")
    print(f"wrote {out_dir / '31.svg'}")


if __name__ == "__main__":
    main()

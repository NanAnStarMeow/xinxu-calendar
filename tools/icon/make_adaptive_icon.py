"""
把 make_31.py 生成的 31 轮廓 + 三色点拼成两个 VectorDrawable：
  - ic_launcher_foreground.xml（自适应图标前景，带颜色）
  - ic_launcher_monochrome.xml（Android 13 主题图标的单色剪影）

输出到 build/icon-assets/，确认后再复制进 app/src/main/res/drawable/。
"""

from pathlib import Path

OUT = Path("build/icon-assets")
PATHS = OUT / "31-paths.txt"

INK = "#2E2A26"
DOTS = [
    (41.2, 78.0, 4.6, "#E689B0"),
    (54.0, 78.0, 4.6, "#CFA63C"),
    (66.8, 78.0, 4.6, "#53B2C7"),
]


def circle_path(cx: float, cy: float, r: float) -> str:
    return f"M{cx - r},{cy} a{r},{r} 0 1,0 {2 * r},0 a{r},{r} 0 1,0 {-2 * r},0 Z"


def vector(paths: list[str], dots: list[tuple[float, float, float, str]], header: str) -> str:
    body = "".join(f'\n    <path android:fillColor="{INK}" android:pathData="{d}"/>' for d in paths)
    body += "".join(
        f'\n    <path android:fillColor="{color}" android:pathData="{circle_path(cx, cy, r)}"/>'
        for cx, cy, r, color in dots
    )
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!--
  {header}
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">{body}
</vector>
"""


def main() -> None:
    paths = [line.strip() for line in PATHS.read_text(encoding="utf-8").splitlines() if line.strip()]
    if len(paths) != 2:
        raise SystemExit(f"期望 2 条路径（3 和 1），实际 {len(paths)}")

    foreground = vector(
        paths,
        DOTS,
        "前景：白底上的 31 + 底部三色点。31 是 Roboto Medium 轮廓，见 tools/icon/make_31.py。",
    )
    mono_dots = [(cx, cy, r, "#000000") for cx, cy, r, _ in DOTS]
    mono = vector(
        paths,
        mono_dots,
        "monochrome：只留 31 和三色点的剪影，系统会按主题取色。",
    )

    (OUT / "ic_launcher_foreground.xml").write_text(foreground, encoding="utf-8")
    (OUT / "ic_launcher_monochrome.xml").write_text(mono, encoding="utf-8")
    print("wrote ic_launcher_foreground.xml / ic_launcher_monochrome.xml")


if __name__ == "__main__":
    main()

from __future__ import annotations

import base64
import html
import re
from pathlib import Path

import markdown
from playwright.sync_api import sync_playwright


ROOT = Path(__file__).resolve().parents[2]
SRS_MD = ROOT / "需求说明书" / "需求规格说明书-SRS.md"
SRS_PDF = ROOT / "需求说明书" / "第1组需求规格说明书.pdf"
IMAGE_DIR = ROOT / "界面图"
EDGE = Path(r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe")


def strip_front_matter(text: str) -> str:
    if not text.startswith("---"):
        return text
    parts = text.split("---", 2)
    return parts[2].lstrip() if len(parts) == 3 else text


def replace_obsidian_images(text: str) -> str:
    pattern = re.compile(r"!\[\[([^]]+\.(?:png|jpg|jpeg))\]\]", re.IGNORECASE)

    def repl(match: re.Match[str]) -> str:
        name = match.group(1).strip()
        image = (IMAGE_DIR / name).resolve()
        encoded = base64.b64encode(image.read_bytes()).decode("ascii")
        return f'<img src="data:image/png;base64,{encoded}" alt="{html.escape(name)}">'

    return pattern.sub(repl, text)


def build_html(markdown_text: str) -> str:
    source = replace_obsidian_images(strip_front_matter(markdown_text))
    body = markdown.markdown(
        source,
        extensions=["tables", "fenced_code", "sane_lists", "nl2br"],
        output_format="html5",
    )
    return f"""<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<title>第1组需求规格说明书</title>
<style>
  @page {{ size: A4; margin: 17mm 15mm 18mm; }}
  * {{ box-sizing: border-box; }}
  body {{
    margin: 0; color: #1f2937; background: white;
    font-family: "Microsoft YaHei", "Noto Sans SC", sans-serif;
    font-size: 10pt; line-height: 1.65;
  }}
  h1 {{ font-size: 22pt; color: #7c3f58; margin: 0 0 18mm; text-align: center; }}
  h2 {{ font-size: 16pt; color: #7c3f58; border-bottom: 1px solid #e7c8c0;
        padding-bottom: 3mm; margin-top: 10mm; page-break-after: avoid; }}
  h3 {{ font-size: 13pt; color: #5f493d; margin-top: 7mm; page-break-after: avoid; }}
  h4 {{ font-size: 11pt; color: #5f493d; page-break-after: avoid; }}
  p {{ margin: 2.5mm 0; orphans: 3; widows: 3; }}
  ul, ol {{ margin: 2mm 0 3mm 6mm; padding-left: 5mm; }}
  blockquote {{
    margin: 3mm 0; padding: 2.5mm 4mm; color: #5b5560;
    background: #fbf7f2; border-left: 3px solid #cda47b;
  }}
  table {{
    width: 100%; border-collapse: collapse; margin: 3mm 0 5mm;
    font-size: 8.3pt; page-break-inside: auto;
  }}
  tr {{ page-break-inside: avoid; page-break-after: auto; }}
  th, td {{ border: 1px solid #d8d0c7; padding: 1.5mm 2mm; vertical-align: top; }}
  th {{ background: #f4ebe4; color: #4b3d35; font-weight: 700; }}
  code {{ font-family: Consolas, monospace; background: #f6f3ef; padding: 0.3mm 1mm; }}
  pre {{ background: #f6f3ef; padding: 3mm; white-space: pre-wrap; font-size: 8pt; }}
  img {{ display: block; max-width: 100%; max-height: 205mm; margin: 5mm auto;
         object-fit: contain; page-break-inside: avoid; }}
</style>
</head>
<body>{body}</body>
</html>"""


def main() -> None:
    markdown_text = SRS_MD.read_text(encoding="utf-8")
    pdf_html = build_html(markdown_text)
    if not EDGE.exists():
        raise FileNotFoundError(f"Microsoft Edge not found: {EDGE}")

    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(
            executable_path=str(EDGE),
            headless=True,
            args=["--allow-file-access-from-files"],
        )
        page = browser.new_page()
        page.set_content(pdf_html, wait_until="load")
        page.wait_for_function(
            "() => [...document.images].every(img => img.complete && img.naturalWidth > 0)",
            timeout=30_000,
        )
        page.pdf(
            path=str(SRS_PDF),
            format="A4",
            print_background=True,
            display_header_footer=True,
            header_template="<span></span>",
            footer_template=(
                '<div style="width:100%;font-size:8px;color:#6b7280;'
                'text-align:center;">第 <span class="pageNumber"></span> / '
                '<span class="totalPages"></span> 页</div>'
            ),
            margin={"top": "17mm", "right": "15mm", "bottom": "18mm", "left": "15mm"},
        )
        browser.close()

    print(SRS_PDF)


if __name__ == "__main__":
    main()

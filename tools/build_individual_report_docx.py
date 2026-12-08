from __future__ import annotations

import re
from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor
from clean_report_metadata import clean_docx


ROOT = Path(r"E:\pm-knowledge-base-git")
SOURCE = ROOT / "成员甲-个人任务执行报告.md"
OUTPUT = ROOT / "成员甲-个人任务执行报告-排版稿.docx"


def set_run_font(run, name: str, size: float, bold: bool = False) -> None:
    run.font.name = name
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), name)
    run.font.size = Pt(size)
    run.bold = bold
    run.font.color.rgb = RGBColor(0, 0, 0)


def polish_text(text: str) -> str:
    text = text.strip()
    text = text.replace("vibecodeing", "Vibecoding").replace("vibecoding", "Vibecoding")
    text = re.sub(r"(?<![A-Za-z])ai(?![A-Za-z])", "AI", text, flags=re.IGNORECASE)
    text = text.replace("教研人员", "检验人员")
    text = text.replace("n多次", "很多次")
    text = text.replace("看，要求人工填写", "看，仍要求人工填写")
    text = text.replace("26条", "26 条").replace("6条", "6 条").replace("12条", "12 条")
    text = text.replace("62人时", "62 人时").replace("6人时", "6 人时")
    text = text.replace("12人时", "12 人时").replace("2人时", "2 人时")
    text = text.replace("20人时", "20 人时")
    text = text.replace("PDF|", "PDF |")
    text = text.replace("  ", " ")
    text = re.sub(r'"([^"\n]+)"', r"“\1”", text)
    return text


def add_page_number(paragraph) -> None:
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = paragraph.add_run("第 ")
    set_run_font(run, "宋体", 9)
    field_run = paragraph.add_run()
    set_run_font(field_run, "宋体", 9)
    begin = OxmlElement("w:fldChar")
    begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = " PAGE "
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    field_run._r.extend([begin, instr, end])
    suffix = paragraph.add_run(" 页")
    set_run_font(suffix, "宋体", 9)


def set_table_borders(table) -> None:
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.first_child_found_in("w:tblBorders")
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for name in ("top", "left", "bottom", "right", "insideH", "insideV"):
        node = OxmlElement(f"w:{name}")
        node.set(qn("w:val"), "single")
        node.set(qn("w:sz"), "4")
        node.set(qn("w:space"), "0")
        node.set(qn("w:color"), "808080")
        borders.append(node)


def set_row_options(row, *, repeat_header: bool = False) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    cant_split = OxmlElement("w:cantSplit")
    tr_pr.append(cant_split)
    if repeat_header:
        repeat = OxmlElement("w:tblHeader")
        repeat.set(qn("w:val"), "true")
        tr_pr.append(repeat)


def set_cell_text(cell, text: str, *, header: bool = False) -> None:
    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.paragraph_format.space_after = Pt(0)
    paragraph.paragraph_format.line_spacing = 1.15
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER if header else WD_ALIGN_PARAGRAPH.LEFT
    run = paragraph.add_run(polish_text(text))
    set_run_font(run, "宋体", 9.5, bold=header)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def add_table(doc: Document, rows: list[list[str]]) -> None:
    if not rows:
        return
    columns = max(len(row) for row in rows)
    rows = [row + [""] * (columns - len(row)) for row in rows]
    table = doc.add_table(rows=len(rows), cols=columns)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = True
    set_table_borders(table)
    for row_index, row in enumerate(rows):
        set_row_options(table.rows[row_index], repeat_header=row_index == 0)
        for col_index, value in enumerate(row):
            set_cell_text(table.cell(row_index, col_index), value, header=row_index == 0)
    doc.add_paragraph().paragraph_format.space_after = Pt(0)


def parse_table(lines: list[str]) -> list[list[str]]:
    result = []
    for line in lines:
        cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
        if all(re.fullmatch(r":?-{3,}:?", cell) for cell in cells):
            continue
        result.append(cells)
    return result


def read_content() -> list[str]:
    lines = SOURCE.read_text(encoding="utf-8-sig").splitlines()
    if lines and lines[0].strip() == "---":
        end = 1
        while end < len(lines) and lines[end].strip() != "---":
            end += 1
        lines = lines[end + 1:]
    while lines and not lines[0].strip():
        lines.pop(0)
    if lines and lines[0].startswith("# "):
        lines.pop(0)
    while lines and (not lines[0].strip() or lines[0].lstrip().startswith(">")):
        lines.pop(0)
    return lines


def build() -> Path:
    doc = Document()
    section = doc.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.5)
    section.bottom_margin = Cm(2.3)
    section.left_margin = Cm(2.8)
    section.right_margin = Cm(2.4)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "宋体"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    normal.font.size = Pt(12)
    normal.paragraph_format.line_spacing = 1.5
    normal.paragraph_format.space_after = Pt(0)

    heading1 = styles["Heading 1"]
    heading1.font.name = "黑体"
    heading1._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
    heading1.font.size = Pt(16)
    heading1.font.bold = True
    heading1.font.color.rgb = RGBColor(0, 0, 0)
    heading1.paragraph_format.space_before = Pt(12)
    heading1.paragraph_format.space_after = Pt(6)
    heading1.paragraph_format.keep_with_next = True

    heading2 = styles["Heading 2"]
    heading2.font.name = "黑体"
    heading2._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
    heading2.font.size = Pt(13)
    heading2.font.bold = True
    heading2.font.color.rgb = RGBColor(0, 0, 0)
    heading2.paragraph_format.space_before = Pt(9)
    heading2.paragraph_format.space_after = Pt(4)
    heading2.paragraph_format.keep_with_next = True

    footer = section.footer.paragraphs[0]
    add_page_number(footer)

    doc.core_properties.title = "个人任务执行报告"
    doc.core_properties.author = "朱杰"
    doc.core_properties.subject = "天平校验视频分析系统"

    project = doc.add_paragraph()
    project.alignment = WD_ALIGN_PARAGRAPH.CENTER
    project.paragraph_format.space_before = Pt(12)
    project.paragraph_format.space_after = Pt(10)
    run = project.add_run("天平校验视频分析系统")
    set_run_font(run, "宋体", 14, bold=False)

    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title.paragraph_format.space_after = Pt(16)
    run = title.add_run("个人任务执行报告")
    set_run_font(run, "黑体", 22, bold=True)

    metadata = [
        "姓名：朱杰　　学号：924106840245",
        "组别：第 1 组　　项目角色：项目经理",
        "协作方式：Vibecoding　　日期：2026 年 12 月",
    ]
    for value in metadata:
        paragraph = doc.add_paragraph()
        paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        paragraph.paragraph_format.line_spacing = 1.3
        run = paragraph.add_run(value)
        set_run_font(run, "宋体", 10.5)

    doc.add_paragraph()

    lines = read_content()
    index = 0
    while index < len(lines):
        stripped = lines[index].strip()
        if not stripped:
            index += 1
            continue

        if stripped.startswith("## "):
            title_text = stripped[3:].strip()
            paragraph = doc.add_paragraph(style="Heading 1")
            run = paragraph.add_run(title_text)
            set_run_font(run, "黑体", 16, bold=True)
            index += 1
            continue

        if stripped.startswith("### "):
            paragraph = doc.add_paragraph(style="Heading 2")
            run = paragraph.add_run(stripped[4:].strip())
            set_run_font(run, "黑体", 13, bold=True)
            index += 1
            continue

        if stripped.startswith("|"):
            table_lines = []
            while index < len(lines) and lines[index].strip().startswith("|"):
                table_lines.append(lines[index])
                index += 1
            add_table(doc, parse_table(table_lines))
            continue

        if re.match(r"^\d+\.\s+", stripped):
            while index < len(lines) and re.match(r"^\d+\.\s+", lines[index].strip()):
                item = re.sub(r"^\d+\.\s+", "", lines[index].strip())
                paragraph = doc.add_paragraph(style="List Number")
                paragraph.paragraph_format.left_indent = Cm(0.74)
                paragraph.paragraph_format.first_line_indent = Cm(-0.37)
                paragraph.paragraph_format.line_spacing = 1.5
                run = paragraph.add_run(polish_text(item))
                set_run_font(run, "宋体", 12)
                index += 1
            continue

        if stripped.startswith(">"):
            index += 1
            continue

        paragraph = doc.add_paragraph()
        paragraph.paragraph_format.first_line_indent = Cm(0.74)
        paragraph.paragraph_format.line_spacing = 1.5
        paragraph.paragraph_format.space_after = Pt(0)
        paragraph.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        run = paragraph.add_run(polish_text(stripped))
        set_run_font(run, "宋体", 12)
        index += 1

    doc.save(OUTPUT)
    clean_docx()
    return OUTPUT


if __name__ == "__main__":
    print(build())

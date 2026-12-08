from __future__ import annotations

import os
import tempfile
import zipfile
from pathlib import Path

from lxml import etree
import re


DOCX = Path(r"E:\pm-knowledge-base-git\成员甲-个人任务执行报告.docx")
W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
NS = {"w": W}
HEADING_STYLE_IDS = {"1", "21"}


def qn(name: str) -> str:
    return f"{{{W}}}{name}"


def get_or_add(parent, tag: str):
    element = parent.find(f"w:{tag}", NS)
    if element is None:
        element = etree.SubElement(parent, qn(tag))
    return element


def set_indent(paragraph, desired_chars: int) -> None:
    p_pr = paragraph.find("w:pPr", NS)
    if p_pr is None:
        p_pr = etree.Element(qn("pPr"))
        paragraph.insert(0, p_pr)
    ind = p_pr.find("w:ind", NS)
    if ind is None:
        ind = etree.SubElement(p_pr, qn("ind"))
    ind.attrib.pop(qn("firstLine"), None)
    ind.set(qn("firstLineChars"), str(desired_chars))


def set_style_no_bold(style) -> None:
    r_pr = style.find("w:rPr", NS)
    if r_pr is None:
        r_pr = etree.SubElement(style, qn("rPr"))
    bold = r_pr.find("w:b", NS)
    if bold is None:
        bold = etree.SubElement(r_pr, qn("b"))
    bold.set(qn("val"), "0")


def fix_styles(root) -> None:
    for style in root.xpath("./w:style", namespaces=NS):
        style_id = style.get(qn("styleId"))
        name_node = style.find("w:name", NS)
        style_name = name_node.get(qn("val"), "") if name_node is not None else ""
        normalized_name = re.sub(r"\s+", " ", style_name.strip().lower())
        if style_id == "Normal":
            p_pr = style.find("w:pPr", NS)
            if p_pr is None:
                p_pr = etree.SubElement(style, qn("pPr"))
            ind = p_pr.find("w:ind", NS)
            if ind is None:
                ind = etree.SubElement(p_pr, qn("ind"))
            ind.attrib.pop(qn("firstLine"), None)
            ind.set(qn("firstLineChars"), "200")
        elif normalized_name in {"heading 1", "heading 2"} or style_id in HEADING_STYLE_IDS:
            set_style_no_bold(style)
            p_pr = style.find("w:pPr", NS)
            if p_pr is None:
                p_pr = etree.SubElement(style, qn("pPr"))
            ind = p_pr.find("w:ind", NS)
            if ind is None:
                ind = etree.SubElement(p_pr, qn("ind"))
            ind.attrib.pop(qn("firstLine"), None)
            ind.set(qn("firstLineChars"), "0")


def fix_document(root) -> None:
    body = root.find("w:body", NS)
    if body is None:
        raise RuntimeError("未找到正文节点")
    for paragraph in body.findall("w:p", NS):
        p_pr = paragraph.find("w:pPr", NS)
        style_id = None
        has_numbering = False
        current_chars = None
        if p_pr is not None:
            style = p_pr.find("w:pStyle", NS)
            if style is not None:
                style_id = style.get(qn("val"))
            has_numbering = p_pr.find("w:numPr", NS) is not None
            ind = p_pr.find("w:ind", NS)
            if ind is not None:
                current_chars = ind.get(qn("firstLineChars"))

        text = "".join(paragraph.xpath(".//w:t/text()", namespaces=NS)).strip()
        if (
            not text
            or style_id in HEADING_STYLE_IDS
            or has_numbering
            or current_chars == "0"
        ):
            set_indent(paragraph, 0)
        else:
            set_indent(paragraph, 200)

        if style_id in HEADING_STYLE_IDS:
            for run in paragraph.xpath(".//w:r", namespaces=NS):
                r_pr = run.find("w:rPr", NS)
                if r_pr is None:
                    r_pr = etree.SubElement(run, qn("rPr"))
                bold = r_pr.find("w:b", NS)
                if bold is None:
                    bold = etree.SubElement(r_pr, qn("b"))
                bold.set(qn("val"), "0")


def rewrite_part(entries, name: str, transform) -> list:
    result = []
    for info, data in entries:
        if info.filename == name:
            root = etree.fromstring(data)
            transform(root)
            data = etree.tostring(
                root,
                encoding="UTF-8",
                xml_declaration=True,
                standalone=True,
            )
        result.append((info, data))
    return result


def main() -> None:
    with zipfile.ZipFile(DOCX, "r") as source:
        entries = [(info, source.read(info.filename)) for info in source.infolist()]

    entries = rewrite_part(entries, "word/styles.xml", fix_styles)
    entries = rewrite_part(entries, "word/document.xml", fix_document)

    fd, temp_name = tempfile.mkstemp(suffix=".docx", dir=DOCX.parent)
    os.close(fd)
    temp_path = Path(temp_name)
    try:
        with zipfile.ZipFile(temp_path, "w") as target:
            for info, data in entries:
                new_info = zipfile.ZipInfo(info.filename, info.date_time)
                new_info.compress_type = info.compress_type
                new_info.external_attr = info.external_attr
                new_info.internal_attr = info.internal_attr
                new_info.create_system = info.create_system
                target.writestr(new_info, data)
        os.replace(temp_path, DOCX)
    finally:
        if temp_path.exists():
            temp_path.unlink()

    print(f"OOXML_FIXED={DOCX}")


if __name__ == "__main__":
    main()

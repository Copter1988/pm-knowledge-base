from __future__ import annotations

import os
import shutil
import tempfile
import zipfile
from datetime import datetime, timezone
from pathlib import Path
from xml.etree import ElementTree as ET

import pymupdf


ROOT = Path(r"E:\pm-knowledge-base-git")
DOCX = ROOT / "成员甲-个人任务执行报告.docx"
PDF = ROOT / "成员甲-个人任务执行报告.pdf"
AUTHOR = "朱杰"
TITLE = "个人任务执行报告"
SUBJECT = "天平校验视频分析系统"

NS = {
    "cp": "http://schemas.openxmlformats.org/package/2006/metadata/core-properties",
    "dc": "http://purl.org/dc/elements/1.1/",
    "dcterms": "http://purl.org/dc/terms/",
    "xsi": "http://www.w3.org/2001/XMLSchema-instance",
}
APP_NS = "http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"

for prefix in ("cp", "dc", "dcterms", "xsi"):
    ET.register_namespace(prefix, NS[prefix])
ET.register_namespace("", APP_NS)


def utc_w3c(timestamp: float) -> str:
    return datetime.fromtimestamp(timestamp, timezone.utc).replace(
        microsecond=0
    ).strftime("%Y-%m-%dT%H:%M:%SZ")


def ensure_element(parent, tag: str, text: str | None = None):
    element = parent.find(tag, NS)
    if element is None:
        element = ET.SubElement(parent, tag)
    if text is not None:
        element.text = text
    return element


def clean_docx() -> None:
    stat = DOCX.stat()
    created = utc_w3c(stat.st_ctime)
    modified = utc_w3c(stat.st_mtime)

    with zipfile.ZipFile(DOCX, "r") as source:
        entries = [(info, source.read(info.filename)) for info in source.infolist()]

    rewritten = []
    for info, data in entries:
        if info.filename == "docProps/core.xml":
            root = ET.fromstring(data)
            ensure_element(root, "dc:title", TITLE)
            ensure_element(root, "dc:subject", SUBJECT)
            ensure_element(root, "dc:creator", AUTHOR)
            ensure_element(root, "cp:keywords", "")
            ensure_element(root, "cp:lastModifiedBy", AUTHOR)
            ensure_element(root, "cp:revision", "1")

            description = root.find("dc:description", NS)
            if description is not None:
                root.remove(description)

            created_element = ensure_element(root, "dcterms:created", created)
            created_element.set(f"{{{NS['xsi']}}}type", "dcterms:W3CDTF")
            modified_element = ensure_element(root, "dcterms:modified", modified)
            modified_element.set(f"{{{NS['xsi']}}}type", "dcterms:W3CDTF")
            ensure_element(root, "cp:category", "")
            data = ET.tostring(root, encoding="utf-8", xml_declaration=True)

        elif info.filename == "docProps/app.xml":
            root = ET.fromstring(data)
            total_time = root.find(f"{{{APP_NS}}}TotalTime")
            if total_time is None:
                total_time = ET.SubElement(root, f"{{{APP_NS}}}TotalTime")
            total_time.text = "0"

            application = root.find(f"{{{APP_NS}}}Application")
            if application is not None:
                application.text = "Microsoft Office Word"
            manager = root.find(f"{{{APP_NS}}}Manager")
            if manager is not None:
                manager.text = ""
            company = root.find(f"{{{APP_NS}}}Company")
            if company is not None:
                company.text = ""
            data = ET.tostring(root, encoding="utf-8", xml_declaration=True)

        rewritten.append((info, data))

    fd, temp_name = tempfile.mkstemp(suffix=".docx", dir=DOCX.parent)
    os.close(fd)
    temp_path = Path(temp_name)
    try:
        with zipfile.ZipFile(temp_path, "w") as target:
            for info, data in rewritten:
                new_info = zipfile.ZipInfo(info.filename, info.date_time)
                new_info.compress_type = info.compress_type
                new_info.external_attr = info.external_attr
                new_info.internal_attr = info.internal_attr
                new_info.create_system = info.create_system
                target.writestr(new_info, data)
        os.replace(temp_path, DOCX)
        os.utime(DOCX, (stat.st_atime, stat.st_mtime))
    finally:
        if temp_path.exists():
            temp_path.unlink()


def clean_pdf() -> None:
    stat = PDF.stat()
    created = datetime.fromtimestamp(stat.st_ctime).astimezone()
    modified = datetime.fromtimestamp(stat.st_mtime).astimezone()
    document = pymupdf.open(PDF)
    metadata = document.metadata or {}
    metadata.update(
        {
            "title": TITLE,
            "author": AUTHOR,
            "subject": SUBJECT,
            "keywords": "",
            "creator": "Microsoft® Word 2019",
            "producer": "Microsoft® Word 2019",
            "creationDate": created.strftime("D:%Y%m%d%H%M%S%z"),
            "modDate": modified.strftime("D:%Y%m%d%H%M%S%z"),
        }
    )
    document.set_metadata(metadata)

    fd, temp_name = tempfile.mkstemp(suffix=".pdf", dir=PDF.parent)
    os.close(fd)
    temp_path = Path(temp_name)
    try:
        document.save(
            temp_path,
            garbage=4,
            deflate=True,
            clean=True,
        )
        document.close()
        os.replace(temp_path, PDF)
        os.utime(PDF, (stat.st_atime, stat.st_mtime))
    finally:
        if temp_path.exists():
            temp_path.unlink()


def main() -> None:
    backup_dir = Path(tempfile.gettempdir()) / "tpjy-report-metadata-backup"
    if backup_dir.exists():
        shutil.rmtree(backup_dir)
    backup_dir.mkdir(parents=True)
    shutil.copy2(DOCX, backup_dir / DOCX.name)
    shutil.copy2(PDF, backup_dir / PDF.name)

    clean_docx()
    clean_pdf()
    print(f"DOCX: {DOCX}")
    print(f"PDF:  {PDF}")
    print(f"BACKUP: {backup_dir}")


if __name__ == "__main__":
    main()

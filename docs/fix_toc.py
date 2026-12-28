# -*- coding: utf-8 -*-
"""Word 生成目录后，清除目录条目上的超链接字符样式与下划线，统一为宋体/Times New Roman 五号、黑色。"""
import sys

import docx
from docx.oxml.ns import qn
from docx.shared import Pt, RGBColor

DOCX = r"C:\Users\Lenovo\WorkBuddy\2026-12-28-23-28-32\校园场地预约系统-期末报告-郑栋泽.docx"
RPR_DROP = ["rStyle", "u", "color", "sz", "szCs"]


def strip_and_format(p_el):
    for r in p_el.iter(qn("w:r")):
        rPr = r.find(qn("w:rPr"))
        if rPr is None:
            rPr = docx.oxml.parse_xml('<w:rPr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"/>')
            r.insert(0, rPr)
        for tag in RPR_DROP:
            for el in rPr.findall(qn("w:" + tag)):
                rPr.remove(el)
        color = docx.oxml.OxmlElement("w:color")
        color.set(qn("w:val"), "000000")
        sz = docx.oxml.OxmlElement("w:sz")
        sz.set(qn("w:val"), "21")
        rPr.append(color)
        rPr.append(sz)


def main():
    d = docx.Document(DOCX)
    count = 0
    for p in d.paragraphs:
        style_name = (p.style.name or "")
        if style_name.lower().startswith("toc") or style_name.startswith("目录"):
            strip_and_format(p._p)
            count += 1
    d.save(DOCX)
    print("toc paragraphs fixed:", count)


if __name__ == "__main__":
    main()

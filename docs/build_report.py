# -*- coding: utf-8 -*-
"""
生成期末报告 docx：以桌面《期末报告模板.docx》为底板，保留封面、样式与分节，
替换封面信息，写入摘要、Abstract、目录（TOC 域）与正文 1~5 章、参考文献、致谢。
运行： python docs/build_report.py
"""
import copy
import os
import re
import sys

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import report_content as C  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
TPL = r"C:/Users/Lenovo/Desktop/期末报告模板.docx"
OUT = r"C:/Users/Lenovo/WorkBuddy/2026-12-28-23-28-32/校园场地预约系统-期末报告-郑栋泽.docx"
DIAGRAM_DIR = os.path.join(HERE, "diagrams")

CITE_RE = re.compile(r"\{(\d+(?:,\d+)*)\}")


# --------------------------------------------------------------------- 字体工具
def set_run_font(run, cn="宋体", en="Times New Roman", size=12, bold=False, superscript=False):
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.italic = False
    if superscript:
        run.font.superscript = True
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts")
        rpr.insert(0, rfonts)
    rfonts.set(qn("w:ascii"), en)
    rfonts.set(qn("w:hAnsi"), en)
    rfonts.set(qn("w:eastAsia"), cn)
    rfonts.set(qn("w:cs"), en)
    rfonts.set(qn("w:hint"), "eastAsia")


def add_runs(p, text, cn="宋体", en="Times New Roman", size=12, bold=False):
    """写入段落文本，{1} 或 {3,4} 形式渲染为上标引用标注。"""
    pos = 0
    for m in CITE_RE.finditer(text):
        if m.start() > pos:
            r = p.add_run(text[pos:m.start()])
            set_run_font(r, cn, en, size, bold)
        label = "[" + m.group(1) + "]"
        r = p.add_run(label)
        set_run_font(r, cn, en, size, bold, superscript=True)
        pos = m.end()
    if pos < len(text):
        r = p.add_run(text[pos:])
        set_run_font(r, cn, en, size, bold)


# --------------------------------------------------------------------- 表格工具
TBLPR_ORDER = ["tblStyle", "tblpPr", "tblOverlap", "bidiVisual", "tblStyleRowBandSize",
               "tblStyleColBandSize", "tblW", "jc", "tblCellSpacing", "tblInd", "tblBorders",
               "shd", "tblLayout", "tblCellMar", "tblLook", "tblCaption", "tblDescription",
               "tblPrChange"]


def reorder_tblPr(table):
    """Word 对 tblPr 子元素顺序敏感，按其 schema 顺序重排并去重。"""
    tblPr = table._tbl.tblPr
    seen = {}
    for child in list(tblPr):
        name = child.tag.split("}")[1]
        if name in seen:
            tblPr.remove(seen[name])
        seen[name] = child
    for child in list(tblPr):
        tblPr.remove(child)
    for name in TBLPR_ORDER:
        if name in seen:
            tblPr.append(seen[name])


def set_table_borders(table, sz=4):
    tblPr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement("w:" + edge)
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), str(sz))
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "000000")
        borders.append(el)
    tblPr.append(borders)


def set_table_fixed_width(table, total_cm, widths):
    tblPr = table._tbl.tblPr
    layout = OxmlElement("w:tblLayout")
    layout.set(qn("w:type"), "fixed")
    tblPr.append(layout)
    tblW = OxmlElement("w:tblW")
    tblW.set(qn("w:w"), str(int(total_cm * 567)))
    tblW.set(qn("w:type"), "dxa")
    tblPr.append(tblW)
    cell_mar = OxmlElement("w:tblCellMar")
    for side in ("top", "left", "bottom", "right"):
        el = OxmlElement("w:" + side)
        el.set(qn("w:w"), "60" if side in ("left", "right") else "0")
        el.set(qn("w:type"), "dxa")
        cell_mar.append(el)
    tblPr.append(cell_mar)
    reorder_tblPr(table)
    for j, frac in enumerate(widths):
        w = Cm(total_cm * frac)
        table.columns[j].width = w
        for cell in table.columns[j].cells:
            cell.width = w


def fill_cell(cell, text, bold=False, size=10.5, align="center", keep=False):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(1.2)
    p.paragraph_format.space_after = Pt(1.2)
    p.paragraph_format.line_spacing = 1.0
    p.paragraph_format.first_line_indent = Pt(0)
    ind = p._p.pPr.find(qn("w:ind")) if p._p.pPr is not None else None
    if ind is not None:
        # 模板 Normal 样式带有“首行缩进 2 字符”，需同时把字符单位归零，否则表格内文字会整体缩进
        ind.set(qn("w:firstLineChars"), "0")
        ind.set(qn("w:leftChars"), "0")
        ind.set(qn("w:left"), "0")
    if keep:
        p.paragraph_format.keep_with_next = True
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER if align == "center" else WD_ALIGN_PARAGRAPH.LEFT
    r = p.add_run(str(text))
    set_run_font(r, "宋体", "Times New Roman", size, bold)
    cell.vertical_alignment = 1  # center


# --------------------------------------------------------------------- 封面
def replace_textbox(p_el, new_text):
    for txbx in p_el.iter(qn("w:txbxContent")):
        first = True
        for r in txbx.iter(qn("w:r")):
            for t in r.iter(qn("w:t")):
                t.text = new_text if first else ""
                t.set(qn("xml:space"), "preserve")
                first = False



def remove_shape_runs(p):
    """删除段落中承载 WPS 文本框（DrawingML/VML 备用内容）的 run。"""
    for r in list(p._p.findall(qn("w:r"))):
        if r.find(".//{http://schemas.openxmlformats.org/markup-compatibility/2006}AlternateContent") is not None:
            p._p.remove(r)

def fill_cover(doc):
    paras = doc.paragraphs
    for p in paras:
        texts = "".join(t.text or "" for t in p._p.iter(qn("w:t")))
        if "填写课程名称" in texts:
            remove_shape_runs(p)
            r = p.add_run(C.COVER["课程名称"])
            set_run_font(r, "黑体", "Times New Roman", 26)
        elif "填写考试形式" in texts:
            remove_shape_runs(p)
        elif "《****》***" in texts:
            runs = p.runs
            if len(runs) >= 3:
                runs[0].text = "《"
                runs[1].text = "校园场地预约系统"
                runs[2].text = "》课程设计报告"
            else:  # 兜底
                p.text = ""
                r = p.add_run(C.COVER["题目行"])
                set_run_font(r, "黑体", "Times New Roman", 26, False)

    # 压缩封面空行高度，避免封面内容溢出到第二页
    for idx, pt in ((4, 10), (5, 10), (6, 10), (9, 12), (10, 12)):
        if idx < len(doc.paragraphs):
            doc.paragraphs[idx].paragraph_format.line_spacing = Pt(pt)

    table = doc.tables[0]
    keys = ["题目", "任课教师", "二级学院", "班级", "姓名", "学号", "完成日期"]
    for i, key in enumerate(keys):
        cell = table.rows[i].cells[1]
        cell.text = ""
        para = cell.paragraphs[0]
        para.alignment = WD_ALIGN_PARAGRAPH.LEFT
        r = para.add_run(C.COVER[key])
        set_run_font(r, "宋体", "Times New Roman", 15)


# --------------------------------------------------------------------- 正文构造
class Builder:
    def __init__(self, doc):
        self.doc = doc

    def heading(self, text, level, page_break=False):
        style = {1: "论文一级标题", 2: "论文二级标题", 3: "论文三级标题"}[level]
        size = {1: 15, 2: 14, 3: 12}[level]
        p = self.doc.add_paragraph(style=style)
        if page_break:
            p.paragraph_format.page_break_before = True
        add_runs(p, text, cn="黑体", size=size, bold=True)
        return p

    def paragraph(self, text):
        p = self.doc.add_paragraph(style="论文正文")
        add_runs(p, text, cn="宋体", size=12)
        return p

    def figure(self, filename, caption, width_cm):
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        pf = p.paragraph_format
        pf.first_line_indent = Pt(0)
        pf.space_before = Pt(6)
        pf.space_after = Pt(2)
        pf.keep_with_next = True
        run = p.add_run()
        run.add_picture(os.path.join(DIAGRAM_DIR, filename), width=Cm(width_cm))
        cap = self.doc.add_paragraph(style="图标题")
        add_runs(cap, caption, cn="宋体", size=10.5)
        return cap

    def table(self, caption, rows, note=None, widths=None, font_size=10, keep_together=True):
        cap = self.doc.add_paragraph(style="表标题")
        cap.paragraph_format.keep_with_next = True
        add_runs(cap, caption, cn="宋体", size=10.5)

        n_rows, n_cols = len(rows), len(rows[0])
        tbl = self.doc.add_table(rows=n_rows, cols=n_cols)
        tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
        tbl.autofit = False
        set_table_borders(tbl)
        if widths is None:
            widths = [1.0 / n_cols] * n_cols
        set_table_fixed_width(tbl, 14.8, widths)
        for i, row in enumerate(rows):
            keep = keep_together and i < n_rows - 1
            for j, val in enumerate(row):
                align = "center" if (i == 0 or j > 0 or n_cols >= 3) else "left"
                fill_cell(tbl.cell(i, j), val, bold=(i == 0), size=font_size, align=align, keep=keep)

        if note:
            np_ = self.doc.add_paragraph(style="表注")
            add_runs(np_, note, cn="宋体", size=10.5)
        else:
            # 表后补一个空段，避免与后续正文过近
            p = self.doc.add_paragraph()
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.first_line_indent = Pt(0)
            r = p.add_run("")
            set_run_font(r, size=6)
        return tbl


def add_toc_field(doc):
    p = doc.add_paragraph()
    p.paragraph_format.first_line_indent = Pt(0)
    p.paragraph_format.line_spacing = 1.25
    run = p.add_run()
    set_run_font(run, "宋体", "Times New Roman", 12)
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    run._r.append(fld_begin)

    run2 = p.add_run()
    set_run_font(run2, "宋体", "Times New Roman", 12)
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = 'TOC \\h \\z \\t "论文一级标题,1,论文二级标题,2,论文三级标题,3"'
    run2._r.append(instr)

    run3 = p.add_run()
    set_run_font(run3, "宋体", "Times New Roman", 12)
    fld_sep = OxmlElement("w:fldChar")
    fld_sep.set(qn("w:fldCharType"), "separate")
    run3._r.append(fld_sep)

    run4 = p.add_run("目录将在打开文档后自动更新；如未更新，请全选后按 F9。")
    set_run_font(run4, "宋体", "Times New Roman", 12)

    run5 = p.add_run()
    set_run_font(run5, "宋体", "Times New Roman", 12)
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run5._r.append(fld_end)


def build():
    doc = Document(TPL)
    fill_cover(doc)

    body = doc.element.body
    children = list(body)

    start_el = None
    for el in children:
        if el.tag == qn("w:p"):
            txt = "".join(t.text or "" for t in el.iter(qn("w:t"))).strip()
            if txt == "1 绪论":
                start_el = el
                break
    if start_el is None:
        raise RuntimeError("未在模板中找到“1 绪论”段落")

    # 紧邻其前的、带 sectPr 的段落 = 前置部分（摘要/目录）分节的结束段落
    front_p = None
    idx = children.index(start_el)
    for el in reversed(children[:idx]):
        if el.tag == qn("w:p") and el.find(qn("w:pPr") + "/" + qn("w:sectPr")) is not None:
            front_p = el
            break
    if front_p is None:
        raise RuntimeError("未找到前置部分的分节符段落")

    # 正文分节的 sectPr 模板（原第 2 节的属性：十进制页码从 1 开始，页脚 rId10）
    body_sect_props = None
    for el in children[idx:]:
        if el.tag == qn("w:p"):
            sect = el.find(qn("w:pPr") + "/" + qn("w:sectPr"))
            if sect is not None:
                body_sect_props = copy.deepcopy(sect)
                break
    if body_sect_props is None:
        raise RuntimeError("未找到正文分节的 sectPr 模板")

    final_sect = body.find(qn("w:sectPr"))

    # 移除从“1 绪论”起到文末旧内容（保留文档级 sectPr 与封面、前置分节符段落）
    for el in children[idx:]:
        if el is final_sect:
            continue
        body.remove(el)
    idx_now = list(body).index(front_p)
    body.remove(front_p)

    # 删除封面分节段落与 front_p 之间的模板残留空段落（其中含模板自带的旧目录域与装饰图片）
    cover_sect_idx = None
    for i in range(idx_now - 1, -1, -1):
        el = list(body)[i]
        if el.tag == qn("w:p") and el.find(qn("w:pPr") + "/" + qn("w:sectPr")) is not None:
            cover_sect_idx = i
            break
    if cover_sect_idx is not None:
        for el in list(body)[cover_sect_idx + 1:idx_now]:
            if el.tag in (qn("w:p"), qn("w:sdt")):
                body.remove(el)

    # 把封面分节之外的前置分节页码起点设为 1（摘要页显示 I）
    fp_sect = front_p.find(qn("w:pPr") + "/" + qn("w:sectPr"))
    pg = fp_sect.find(qn("w:pgNumType"))
    if pg is None:
        pg = OxmlElement("w:pgNumType")
        fp_sect.append(pg)
    pg.set(qn("w:fmt"), "upperRoman")
    pg.set(qn("w:start"), "1")

    b = Builder(doc)

    # ---------------- 摘要 ----------------
    h = b.heading("摘  要", 1)
    b.paragraph(C.ABSTRACT_CN)
    kw = doc.add_paragraph(style="论文正文")
    kw.paragraph_format.first_line_indent = Pt(0)
    r = kw.add_run("关键词：")
    set_run_font(r, "宋体", "Times New Roman", 12, bold=True)
    r2 = kw.add_run(C.KEYWORDS_CN)
    set_run_font(r2, "宋体", "Times New Roman", 12)

    # ---------------- Abstract ----------------
    h = b.heading("Abstract", 1, page_break=True)
    for r_ in h.runs:
        set_run_font(r_, "黑体", "Times New Roman", 15, bold=True)
    p = doc.add_paragraph(style="论文正文")
    add_runs(p, C.ABSTRACT_EN, cn="宋体", size=12)
    for r_ in p.runs:
        set_run_font(r_, "宋体", "Times New Roman", 12)
    kw2 = doc.add_paragraph(style="论文正文")
    kw2.paragraph_format.first_line_indent = Pt(0)
    r = kw2.add_run("Keywords: ")
    set_run_font(r, "宋体", "Times New Roman", 12, bold=True)
    r2 = kw2.add_run(C.KEYWORDS_EN)
    set_run_font(r2, "宋体", "Times New Roman", 12)

    # ---------------- 目录 ----------------
    t = doc.add_paragraph()
    t.paragraph_format.page_break_before = True
    t.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    t.paragraph_format.space_before = Pt(12)
    t.paragraph_format.space_after = Pt(12)
    t.paragraph_format.first_line_indent = Pt(0)
    t.paragraph_format.line_spacing = 1.25
    r = t.add_run("目  录")
    set_run_font(r, "黑体", "Times New Roman", 15, bold=True)
    add_toc_field(doc)

    # 前置分节符段落移到摘要/Abstract/目录之后
    final_sect.addprevious(front_p)

    # 替换文档级 sectPr 为正文分节属性（十进制页码从 1 开始）
    final_sect.getparent().replace(final_sect, copy.deepcopy(body_sect_props))

    # ---------------- 正文 ----------------
    for block in C.BODY:
        kind = block[0]
        if kind == "h1":
            b.heading(block[1], 1, page_break=True)
        elif kind == "h2":
            b.heading(block[1], 2)
        elif kind == "h3":
            b.heading(block[1], 3)
        elif kind == "p":
            b.paragraph(block[1])
        elif kind == "fig":
            b.figure(block[1], block[2], block[3])
        elif kind == "tbl":
            b.table(block[1], block[2], block[3],
                    block[4] if len(block) > 4 else None,
                    block[5] if len(block) > 5 else 10)
        else:
            raise RuntimeError("unknown block: %s" % kind)

    # ---------------- 参考文献 ----------------
    b.heading("参考文献", 1, page_break=True)
    for ref in C.REFERENCES:
        p = doc.add_paragraph(style="参考文献样式")
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        pf = p.paragraph_format
        pf.left_indent = Cm(0.85)
        pf.first_line_indent = Cm(-0.85)
        pf.line_spacing = 1.25
        pf.space_before = Pt(0)
        pf.space_after = Pt(0)
        add_runs(p, ref, cn="宋体", size=12)

    # ---------------- 致谢 ----------------
    b.heading("致  谢", 1, page_break=True)
    b.paragraph(C.ACK)

    doc.save(OUT)
    print("saved", OUT)


if __name__ == "__main__":
    build()

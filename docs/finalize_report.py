# -*- coding: utf-8 -*-
"""
用本机 Word 打开生成的报告：接受修订、删除模板批注、更新目录与域，保存 docx 并导出 PDF 供检查。
运行： python docs/finalize_report.py
"""
import os
import sys

import win32com.client

OUT = r"C:\Users\Lenovo\WorkBuddy\2026-12-28-23-28-32\校园场地预约系统-期末报告-郑栋泽.docx"
PDF = OUT.replace(".docx", ".pdf")


def main():
    word = win32com.client.DispatchEx("Word.Application")
    word.Visible = False
    word.DisplayAlerts = 0
    try:
        doc = word.Documents.Open(OUT)
        # 接受模板中可能存在的修订
        try:
            if doc.Revisions.Count > 0:
                doc.Revisions.AcceptAll()
                print("revisions accepted:", doc.Revisions.Count)
        except Exception as e:
            print("revisions skip:", e)
        # 删除模板批注
        try:
            doc.DeleteAllComments()
            print("comments deleted")
        except Exception as e:
            print("comments delete skip:", e)
        # 重建页脚：封面无页码，摘要/目录用罗马数字，正文用阿拉伯数字（页脚只放一个 PAGE 域）
        for si in range(1, doc.Sections.Count + 1):
            sec = doc.Sections(si)
            foot = sec.Footers(1)
            foot.LinkToPrevious = False
            foot.Range.Delete()
            if si == 1:
                continue
            rng = foot.Range
            rng.ParagraphFormat.Alignment = 1  # 居中
            doc.Fields.Add(rng, 33)            # wdFieldPage
        # 更新所有域与目录
        doc.Fields.Update()
        for i in range(1, doc.TablesOfContents.Count + 1):
            doc.TablesOfContents(i).Update()
        doc.Repaginate()
        # 去掉目录超链接的下划线，统一为宋体五号、黑色
        try:
            for ti in range(1, doc.TablesOfContents.Count + 1):
                rng = doc.TablesOfContents(ti).Range
                rng.Font.Underline = 0
                rng.Font.Color = 0
                rng.Font.NameFarEast = "宋体"
                rng.Font.Name = "Times New Roman"
                rng.Font.Size = 10.5
            print("toc formatted")
        except Exception as e:
            print("toc format skip:", e)
        doc.Save()
        doc.SaveAs2(PDF, FileFormat=17)
        pages = doc.ComputeStatistics(2)  # wdStatisticPages
        print("pages:", pages)
        doc.Close(False)
    finally:
        word.Quit()


if __name__ == "__main__":
    main()

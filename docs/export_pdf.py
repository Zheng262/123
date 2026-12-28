# -*- coding: utf-8 -*-
"""用 Word 把定稿 docx 导出为 PDF 并统计页数（不再改动目录与域）。"""
import win32com.client

DOCX = r"C:\Users\Lenovo\WorkBuddy\2026-12-28-23-28-32\校园场地预约系统-期末报告-郑栋泽.docx"
PDF = DOCX.replace(".docx", ".pdf")

word = win32com.client.DispatchEx("Word.Application")
word.Visible = False
word.DisplayAlerts = 0
try:
    doc = word.Documents.Open(DOCX)
    doc.SaveAs2(PDF, FileFormat=17)
    print("pages:", doc.ComputeStatistics(2))
    doc.Close(False)
finally:
    word.Quit()

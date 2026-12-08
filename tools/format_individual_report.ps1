param(
    [string]$DocumentPath = "E:\pm-knowledge-base-git\成员甲-个人任务执行报告.docx",
    [string]$PdfPath = "E:\pm-knowledge-base-git\成员甲-个人任务执行报告.pdf"
)

$ErrorActionPreference = "Stop"
$word = $null
$document = $null

function Set-NoIndent($paragraphFormat) {
    $paragraphFormat.LeftIndent = 0
    $paragraphFormat.RightIndent = 0
    $paragraphFormat.FirstLineIndent = 0
    try { $paragraphFormat.CharacterUnitFirstLineIndent = 0 } catch {}
    try { $paragraphFormat.CharacterUnitLeftIndent = 0 } catch {}
}

function Set-EastAsiaFont($range, [string]$fontName, [double]$size, [bool]$bold) {
    $range.Font.NameFarEast = $fontName
    $range.Font.Size = $size
    $range.Font.Bold = if ($bold) { -1 } else { 0 }
}

function Find-ParagraphByText($doc, [string]$text) {
    foreach ($paragraph in $doc.Paragraphs) {
        if ($paragraph.Range.Text.Trim() -eq $text) {
            return $paragraph
        }
    }
    return $null
}

try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    $document = $word.Documents.Open($DocumentPath, $false, $false)

    # 页面设置
    $page = $document.PageSetup
    $page.TopMargin = $word.CentimetersToPoints(2.54)
    $page.BottomMargin = $word.CentimetersToPoints(2.54)
    $page.LeftMargin = $word.CentimetersToPoints(3.0)
    $page.RightMargin = $word.CentimetersToPoints(2.5)
    $page.HeaderDistance = $word.CentimetersToPoints(1.5)
    $page.FooterDistance = $word.CentimetersToPoints(1.75)

    # 正文样式：中文宋体、西文 Times New Roman、小四、1.5 倍行距、2 字符首行缩进。
    $normalStyle = $document.Styles.Item(-1)
    $normalStyle.Font.NameFarEast = "宋体"
    $normalStyle.Font.NameAscii = "Times New Roman"
    $normalStyle.Font.NameOther = "Times New Roman"
    $normalStyle.Font.Size = 12
    $normalStyle.Font.Bold = 0
    $normalStyle.ParagraphFormat.Alignment = 3
    $normalStyle.ParagraphFormat.LineSpacingRule = 1
    $normalStyle.ParagraphFormat.SpaceBefore = 0
    $normalStyle.ParagraphFormat.SpaceAfter = 0
    $normalStyle.ParagraphFormat.FirstLineIndent = 0
    try { $normalStyle.ParagraphFormat.CharacterUnitFirstLineIndent = 2 } catch {}

    # 标题样式的中文字体，不动西文字体设置。
    foreach ($styleId in @(-2, -3)) {
        $style = $document.Styles.Item($styleId)
        $style.Font.NameFarEast = "黑体"
        $style.Font.Bold = 0
        $style.ParagraphFormat.Alignment = 0
        Set-NoIndent $style.ParagraphFormat
    }
    $document.Styles.Item(-2).Font.Size = 16
    $document.Styles.Item(-2).ParagraphFormat.SpaceBefore = 12
    $document.Styles.Item(-2).ParagraphFormat.SpaceAfter = 6
    $document.Styles.Item(-3).Font.Size = 14
    $document.Styles.Item(-3).ParagraphFormat.SpaceBefore = 6
    $document.Styles.Item(-3).ParagraphFormat.SpaceAfter = 3

    # 读取原封面信息并删除原来的三行普通段落，再改为两列无框表格。
    $metadataParagraphs = @()
    $metadataRows = @()
    $patterns = @(
        @("姓名", "学号", "^姓名：\s*(.*?)\s+学号：\s*(.*)$"),
        @("组别", "项目角色", "^组别：\s*(.*?)\s+项目角色：\s*(.*)$"),
        @("协作方式", "日期", "^协作方式：\s*(.*?)\s+日期：\s*(.*)$")
    )
    foreach ($paragraph in $document.Paragraphs) {
        $text = $paragraph.Range.Text.Trim()
        if ($text -match "^(姓名|组别|协作方式)：") {
            $metadataParagraphs += $paragraph
            foreach ($pattern in $patterns) {
                $match = [regex]::Match($text, $pattern[2])
                if ($match.Success) {
                    $metadataRows += ,@(
                        "$($pattern[0])：$($match.Groups[1].Value.Trim())",
                        "$($pattern[1])：$($match.Groups[2].Value.Trim())"
                    )
                    break
                }
            }
        }
    }

    for ($i = $metadataParagraphs.Count - 1; $i -ge 0; $i--) {
        $metadataParagraphs[$i].Range.Delete() | Out-Null
    }

    $reportTitle = Find-ParagraphByText $document "个人任务执行报告"
    if (-not $reportTitle) {
        throw "未找到封面报告标题。"
    }

    $insertRange = $reportTitle.Range.Duplicate
    $insertRange.Collapse(0)
    $infoTable = $document.Tables.Add($insertRange, 3, 2)
    $infoTable.Borders.Enable = $false
    $infoTable.Rows.Alignment = 1
    $infoTable.PreferredWidthType = 2
    $infoTable.PreferredWidth = 100
    $infoTable.Columns.Item(1).PreferredWidthType = 2
    $infoTable.Columns.Item(1).PreferredWidth = 50
    $infoTable.Columns.Item(2).PreferredWidthType = 2
    $infoTable.Columns.Item(2).PreferredWidth = 50

    for ($row = 0; $row -lt $metadataRows.Count; $row++) {
        for ($column = 0; $column -lt 2; $column++) {
            $cell = $infoTable.Cell($row + 1, $column + 1)
            $cell.Range.Text = $metadataRows[$row][$column]
            $cell.VerticalAlignment = 1
            $cell.Range.ParagraphFormat.Alignment = 1
            $cell.Range.ParagraphFormat.LineSpacingRule = 1
            $cell.Range.ParagraphFormat.SpaceBefore = 0
            $cell.Range.ParagraphFormat.SpaceAfter = 0
            Set-NoIndent $cell.Range.ParagraphFormat
            $cell.Range.Font.NameFarEast = "宋体"
            $cell.Range.Font.NameAscii = "Times New Roman"
            $cell.Range.Font.NameOther = "Times New Roman"
            $cell.Range.Font.Size = 12
            $cell.Range.Font.Bold = 0
        }
    }
    $infoTable.Rows.Item(1).Range.ParagraphFormat.SpaceBefore = 24

    # 封面两级标题。
    $systemTitle = Find-ParagraphByText $document "天平校验视频分析系统"
    if ($systemTitle) {
        $systemTitle.Range.Font.NameFarEast = "黑体"
        $systemTitle.Range.Font.Size = 16
        $systemTitle.Range.Font.Bold = 0
        $systemTitle.Range.ParagraphFormat.Alignment = 1
        $systemTitle.Range.ParagraphFormat.SpaceBefore = 0
        $systemTitle.Range.ParagraphFormat.SpaceAfter = 18
        Set-NoIndent $systemTitle.Range.ParagraphFormat
    }

    $reportTitle = Find-ParagraphByText $document "个人任务执行报告"
    $reportTitle.Range.Font.NameFarEast = "黑体"
    $reportTitle.Range.Font.Size = 26
    $reportTitle.Range.Font.Bold = -1
    $reportTitle.Range.ParagraphFormat.Alignment = 1
    $reportTitle.Range.ParagraphFormat.SpaceBefore = 0
    $reportTitle.Range.ParagraphFormat.SpaceAfter = 30
    Set-NoIndent $reportTitle.Range.ParagraphFormat

    # 逐段处理标题和正文，避免主题字体或直接格式覆盖样式。
    foreach ($paragraph in $document.Paragraphs) {
        if ($paragraph.Range.Information(12)) {
            continue
        }
        $text = $paragraph.Range.Text.Trim()
        if ([string]::IsNullOrWhiteSpace($text) -or
            $text -eq "天平校验视频分析系统" -or
            $text -eq "个人任务执行报告") {
            continue
        }

        if ($text -eq "摘要" -or $text -match "^[一二三四五六七]、") {
            Set-EastAsiaFont $paragraph.Range "黑体" 16 $false
            $paragraph.Range.ParagraphFormat.Alignment = 0
            $paragraph.Range.ParagraphFormat.SpaceBefore = 12
            $paragraph.Range.ParagraphFormat.SpaceAfter = 6
            Set-NoIndent $paragraph.Range.ParagraphFormat
            continue
        }

        if ($text -match "^\d+\.\d+") {
            Set-EastAsiaFont $paragraph.Range "黑体" 14 $false
            $paragraph.Range.ParagraphFormat.Alignment = 0
            $paragraph.Range.ParagraphFormat.SpaceBefore = 6
            $paragraph.Range.ParagraphFormat.SpaceAfter = 3
            Set-NoIndent $paragraph.Range.ParagraphFormat
            continue
        }

        $paragraph.Range.Font.NameFarEast = "宋体"
        $paragraph.Range.Font.NameAscii = "Times New Roman"
        $paragraph.Range.Font.NameOther = "Times New Roman"
        $paragraph.Range.Font.Size = 12
        $paragraph.Range.Font.Bold = 0
        $paragraph.Range.ParagraphFormat.Alignment = 3
        $paragraph.Range.ParagraphFormat.LineSpacingRule = 1
        $paragraph.Range.ParagraphFormat.SpaceBefore = 0
        $paragraph.Range.ParagraphFormat.SpaceAfter = 0
        if ($text -match "^\d+\.\s+") {
            $paragraph.Range.ParagraphFormat.FirstLineIndent = 0
            try { $paragraph.Range.ParagraphFormat.CharacterUnitFirstLineIndent = 0 } catch {}
        }
        else {
            $paragraph.Style = -1
            $paragraph.Range.ParagraphFormat.LeftIndent = 0
            $paragraph.Range.ParagraphFormat.RightIndent = 0
            $paragraph.Range.ParagraphFormat.FirstLineIndent = 0
            try { $paragraph.Range.ParagraphFormat.CharacterUnitFirstLineIndent = 2 } catch {}
        }
    }

    # 工作内容表格统一为五号宋体，首行表头加粗。
    if ($document.Tables.Count -ge 2) {
        for ($tableIndex = 2; $tableIndex -le $document.Tables.Count; $tableIndex++) {
            $table = $document.Tables.Item($tableIndex)
            $table.Range.Font.NameFarEast = "宋体"
            $table.Range.Font.NameAscii = "Times New Roman"
            $table.Range.Font.NameOther = "Times New Roman"
            $table.Range.Font.Size = 10.5
            $table.Range.Font.Bold = 0
            $table.Rows.Item(1).Range.Font.Bold = -1
            $table.Rows.AllowBreakAcrossPages = $false
        }
    }

    $document.Save()
    $document.ExportAsFixedFormat($PdfPath, 17)
}
finally {
    if ($document) {
        $document.Close($false)
    }
    if ($word) {
        $word.Quit()
    }
}

Write-Output "FORMATTED_DOCX=$DocumentPath"
Write-Output "EXPORTED_PDF=$PdfPath"

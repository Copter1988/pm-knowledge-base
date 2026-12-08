param(
    [string]$DocumentPath = "E:\pm-knowledge-base-git\成员甲-个人任务执行报告.docx"
)

$ErrorActionPreference = "Stop"
$word = $null
$document = $null

try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    $document = $word.Documents.Open($DocumentPath, $false, $false)

    $intro = $null
    foreach ($paragraph in $document.Paragraphs) {
        if ($paragraph.Range.Text.Trim() -eq "如果由我主要担任项目经理的话，我会在以下方面调整：") {
            $intro = $paragraph
            break
        }
    }
    if (-not $intro) {
        throw "未找到调整事项引导段。"
    }

    $items = @()
    $paragraph = $intro.Next()
    while ($paragraph -and $items.Count -lt 6) {
        $text = $paragraph.Range.Text.Trim()
        if ($text -and -not $text.StartsWith("有了这些改进的话")) {
            $items += $paragraph
        }
        if ($text.StartsWith("有了这些改进的话")) {
            break
        }
        $paragraph = $paragraph.Next()
    }
    if ($items.Count -ne 6) {
        throw "编号列表项数量不正确：$($items.Count)"
    }

    $range = $document.Range($items[0].Range.Start, $items[-1].Range.End)
    $range.ListFormat.ApplyNumberDefault()
    $range.Font.NameFarEast = "宋体"
    $range.Font.NameAscii = "Times New Roman"
    $range.Font.NameOther = "Times New Roman"
    $range.Font.Size = 12
    $range.Font.Bold = 0
    $range.ParagraphFormat.Alignment = 3
    $range.ParagraphFormat.LineSpacingRule = 1
    $range.ParagraphFormat.SpaceBefore = 0
    $range.ParagraphFormat.SpaceAfter = 0
    $range.ParagraphFormat.FirstLineIndent = 0
    try { $range.ParagraphFormat.CharacterUnitFirstLineIndent = 0 } catch {}

    $document.Save()
    Write-Output "RESTORED_LIST_ITEMS=$($items.Count)"
}
finally {
    if ($document) {
        $document.Close($false)
    }
    if ($word) {
        $word.Quit()
    }
}

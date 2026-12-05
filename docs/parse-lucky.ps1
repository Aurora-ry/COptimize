# 解析 LuckyTool 页面 DSL，导出 (pageKey, packName, prefsName, type, key, titleRes, default) 目录
$ErrorActionPreference = 'Stop'
$root = 'D:\AndroidDev\projects\COptimize\core-lucky\src\main\java\com\luckyzyx\luckytool\ui\compose'
$outFile = 'D:\AndroidDev\projects\COptimize\build\catalog\lucky_catalog.tsv'

$rows = New-Object System.Collections.Generic.List[string]
$rows.Add("pageKey`tpackName`tprefsName`ttype`tkey`ttitleRes`tdefault")

$files = Get-ChildItem $root -Recurse -Filter *.kt
foreach ($f in $files) {
    $text = Get-Content $f.FullName -Raw
    if ($text -notmatch 'PageSpec\(') { continue }

    $pageKey = ''
    if ($text -match 'pageKey\s*=\s*"([^"]+)"') { $pageKey = $matches[1] }
    $packName = ''
    if ($text -match 'packName\s*=\s*"([^"]+)"') { $packName = $matches[1] }
    $prefsName = ''
    if ($text -match 'prefsName\s*=\s*([A-Za-z0-9_.]+)') { $prefsName = $matches[1] }

    # 逐行找 DSL 调用
    $lines = Get-Content $f.FullName
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        if ($line -notmatch '^\s+(switch|list|slider|custom|page|note|button)\s*\(') { continue }
        $type = $matches[1]

        # 收集这次调用的参数文本（最多 14 行，遇到 ) 结束）
        $chunk = ''
        for ($j = $i; $j -lt [Math]::Min($i + 14, $lines.Count); $j++) {
            $chunk += $lines[$j] + "`n"
            $t = $lines[$j].TrimEnd()
            if ($t.EndsWith(')') -or $t.EndsWith('),')) { break }
        }

        $key = ''
        if ($chunk -match 'key\s*=\s*"([^"]+)"') { $key = $matches[1] }
        elseif ($chunk -match '^\s+\w+\("([^"]+)"') { $key = $matches[1] }
        if (-not $key) { continue }

        $titleRes = ''
        if ($chunk -match 'R\.string\.([A-Za-z0-9_]+)') { $titleRes = $matches[1] }

        $default = ''
        if ($chunk -match 'default\s*=\s*"([^"]*)"') { $default = $matches[1] }
        elseif ($chunk -match 'default\s*=\s*(true|false)') { $default = $matches[1] }

        $rows.Add(("{0}`t{1}`t{2}`t{3}`t{4}`t{5}`t{6}" -f $pageKey, $packName, $prefsName, $type, $key, $titleRes, $default))
    }
}

New-Item -ItemType Directory -Force -Path (Split-Path $outFile) | Out-Null
Set-Content $outFile $rows -Encoding utf8
"导出 $($rows.Count - 1) 条功能项到 $outFile"
$rows | Select-Object -Skip 1 -First 8
# 生成 C优化 统一功能目录（v2）：中文标题优先，C17 从 UI 行反查键
$ErrorActionPreference = 'Stop'
$root = 'D:\AndroidDev\projects\COptimize'
$outDir = Join-Path $root 'build\catalog'
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

function Read-Raw($p) { if (Test-Path $p) { Get-Content -LiteralPath $p -Raw -Encoding UTF8 } else { '' } }

function Load-Strings($path) {
    $map = @{}
    if (-not (Test-Path $path)) { return $map }
    $xml = Read-Raw $path
    foreach ($m in [regex]::Matches($xml, '<string name="([^"]+)"[^>]*>(.*?)</string>', 'Singleline')) {
        $map[$m.Groups[1].Value] = ($m.Groups[2].Value -replace '\\''', "'" -replace '\"', '"' -replace '<[^>]+>', '').Trim()
    }
    return $map
}

$items = New-Object System.Collections.Generic.List[object]

# ---------- 1) LuckyTool ----------
$luckyZh = Load-Strings (Join-Path $root 'core-lucky\src\main\res\values-zh-rCN\strings.xml')
$luckyEn = Load-Strings (Join-Path $root 'core-lucky\src\main\res\values\strings.xml')
$tsv = Join-Path $outDir 'lucky_catalog.tsv'
foreach ($line in ((Get-Content -LiteralPath $tsv -Encoding UTF8) | Select-Object -Skip 1)) {
    if (-not $line.Trim()) { continue }
    $c = $line -split "`t"
    if ($c.Count -lt 7) { continue }
    $title = $c[4]
    if ($c[5] -and $luckyZh.ContainsKey($c[5])) { $title = $luckyZh[$c[5]] }
    elseif ($c[5] -and $luckyEn.ContainsKey($c[5])) { $title = $luckyEn[$c[5]] }
    $items.Add([pscustomobject]@{
        src = 'L'; group = $c[0]; pkg = $c[1]; prefs = $c[2]; type = $c[3]
        key = $c[4]; title = $title; default = $c[6]
    })
}

# ---------- 2) ONextBox ----------
$onextZh = Load-Strings (Join-Path $root 'core-onext\src\main\res\values-zh-rCN\strings.xml')
$onextEn = Load-Strings (Join-Path $root 'core-onext\src\main\res\values\strings.xml')
$reg = Read-Raw (Join-Path $root 'core-onext\src\main\java\com\mi\onextbox\ui\screens\ColorOs16FeatureRegistry.kt')
foreach ($m in [regex]::Matches($reg, 'Entry\("([^"]+)",.*?R\.string\.([a-z0-9_]+).*?setOf\(([^)]*)\)\)', 'Singleline')) {
    $id = $m.Groups[1].Value
    $resName = $m.Groups[2].Value
    $pkgs = [regex]::Matches($m.Groups[3].Value, '"([^"]+)"') | ForEach-Object { $_.Groups[1].Value }
    $title = if ($onextZh.ContainsKey($resName)) { $onextZh[$resName] } elseif ($onextEn.ContainsKey($resName)) { $onextEn[$resName] } else { $resName }
    $key = if ($id -match ':(.+)$') { $matches[1] } else { $id }
    $group = if ($id -match '^([^:]+):') { $matches[1] } else { 'onext' }
    $items.Add([pscustomobject]@{
        src = 'O'; group = $group; pkg = ($pkgs -join ','); prefs = 'lsp_features'; type = 'switch'
        key = $key; title = $title; default = ''
    })
}

# ---------- 3) StatusC17：常量表 + UI 行反查 ----------
$sbJava = Read-Raw (Join-Path $root 'core-c17\src\main\java\dev\puitheme\StatusBarSettings.java')
$c17Const = @{}
foreach ($m in [regex]::Matches($sbJava, '(?:public|private|protected)?\s*static\s+final\s+String\s+([A-Z0-9_]+)\s*=\s*"([^"]+)"')) {
    $c17Const[$m.Groups[1].Value] = $m.Groups[2].Value
}
foreach ($m in [regex]::Matches($sbJava, '([A-Z][A-Z0-9_]{2,})\s*=\s*"([a-z0-9_]+)"')) {
    if (-not $c17Const.ContainsKey($m.Groups[1].Value)) { $c17Const[$m.Groups[1].Value] = $m.Groups[2].Value }
}

$c17Rows = @{}
foreach ($f in (Get-ChildItem (Join-Path $root 'core-c17\src\main\java') -Recurse -Filter *.kt)) {
    $t = Read-Raw $f.FullName
    foreach ($m in [regex]::Matches($t, 'UiSwitchRow\(\s*"([^"]{1,40})"(?s:.{0,600}?)(?:StatusBarSettings|Settings)\.([A-Z][A-Z0-9_]{2,})')) {
        $title = $m.Groups[1].Value
        $const = $m.Groups[2].Value
        if (-not $c17Const.ContainsKey($const)) { continue }
        $key = $c17Const[$const]
        if (-not $c17Rows.ContainsKey($key)) { $c17Rows[$key] = $title }
    }
    foreach ($m in [regex]::Matches($t, 'app\.(?:save|bool)\(\s*"([a-z0-9_]{4,})"')) {
        $k = $m.Groups[1].Value
        if (-not $c17Rows.ContainsKey($k)) { $c17Rows[$k] = '' }
    }
}
foreach ($k in $c17Rows.Keys) {
    $t = $c17Rows[$k]
    if (-not $t) { $t = $k }
    $items.Add([pscustomobject]@{
        src = 'C17'; group = 'c17'; pkg = 'com.android.systemui'; prefs = 'c17'; type = 'switch'
        key = $k; title = $t; default = ''
    })
}

# ---------- 去重 + 输出 ----------
$seen = @{}
$final = New-Object System.Collections.Generic.List[object]
foreach ($i in $items) {
    $sig = "$($i.prefs)|$($i.key)"
    if ($seen.ContainsKey($sig)) { continue }
    $seen[$sig] = 1
    $final.Add($i)
}

$assetDir = Join-Path $root 'app\src\main\assets'
New-Item -ItemType Directory -Force -Path $assetDir | Out-Null
$compact = $final | ForEach-Object { [ordered]@{ s = $_.src; g = $_.group; p = $_.pkg; f = $_.prefs; t = $_.type; k = $_.key; n = $_.title; d = $_.default } }
$json = $compact | ConvertTo-Json -Depth 3 -Compress
Set-Content -LiteralPath (Join-Path $assetDir 'copt_catalog.json') -Value $json -Encoding UTF8
Set-Content -LiteralPath (Join-Path $outDir 'copt_catalog.json') -Value ($compact | ConvertTo-Json -Depth 3) -Encoding UTF8

"合计: $($final.Count)"
$final | Group-Object src | Select-Object Name, Count
"C17 有真实标题的条数: $(($final | Where-Object { $_.src -eq 'C17' -and $_.title -ne $_.key }).Count)"
"Lucky 中文标题条数: $(($final | Where-Object { $_.src -eq 'L' -and $_.title -match '[\u4e00-\u9fa5]' }).Count)"
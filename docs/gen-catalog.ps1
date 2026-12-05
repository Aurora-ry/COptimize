# 生成 C优化 统一功能目录：LuckyTool（tsv）+ ONextBox（注册表）+ StatusC17（运行时读取，不落盘）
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
            src    = 'L'; group = $c[0]; pkg = $c[1]; prefs = $c[2]; type = $c[3]
            key    = $c[4]; title = $title; default = $c[6]
            values = if ($c.Count -gt 7) { $c[7] } else { '' }
            labels = if ($c.Count -gt 8) { $c[8] } else { '' }
            min    = if ($c.Count -gt 9) { $c[9] } else { '' }
            max    = if ($c.Count -gt 10) { $c[10] } else { '' }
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
            key = $key; title = $title; default = ''; values = ''; labels = ''; min = ''; max = ''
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
$compact = $final | ForEach-Object {
    [ordered]@{
        s = $_.src; g = $_.group; p = $_.pkg; f = $_.prefs; t = $_.type
        k = $_.key; n = $_.title; d = $_.default
        v = $_.values; l = $_.labels; mn = $_.min; mx = $_.max
    }
}
Set-Content -LiteralPath (Join-Path $assetDir 'copt_catalog.json') -Value ($compact | ConvertTo-Json -Depth 3 -Compress) -Encoding UTF8
Set-Content -LiteralPath (Join-Path $outDir 'copt_catalog.json') -Value ($compact | ConvertTo-Json -Depth 3) -Encoding UTF8

"合计: $($final.Count)"
$final | Group-Object src | Select-Object Name, Count
"带选项: $(($final | Where-Object { $_.values }).Count) / 带范围: $(($final | Where-Object { $_.min }).Count)"
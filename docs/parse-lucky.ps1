# 解析 LuckyTool 页面 DSL，导出功能项（含下拉选项、滑块范围）
$ErrorActionPreference = 'Stop'
$root = 'D:\AndroidDev\projects\COptimize\core-lucky\src\main'
$outFile = 'D:\AndroidDev\projects\COptimize\build\catalog\lucky_catalog.tsv'
New-Item -ItemType Directory -Force -Path (Split-Path $outFile) | Out-Null

function Load-Strings($path) {
    $map = @{}
    if (-not (Test-Path $path)) { return $map }
    $xml = Get-Content -LiteralPath $path -Raw -Encoding UTF8
    foreach ($m in [regex]::Matches($xml, '<string name="([^"]+)"[^>]*>(.*?)</string>', 'Singleline')) {
        $map[$m.Groups[1].Value] = ($m.Groups[2].Value -replace '\\''', "'" -replace '&amp;', '&' -replace '<[^>]+>', '').Trim()
    }
    return $map
}

$zh = Load-Strings (Join-Path $root 'res\values-zh-rCN\strings.xml')
$en = Load-Strings (Join-Path $root 'res\values\strings.xml')
function Resolve-Ref($value) {
    if ($value -match '^@string/(.+)$') {
        $name = $matches[1]
        if ($zh.ContainsKey($name)) { return $zh[$name] }
        if ($en.ContainsKey($name)) { return $en[$name] }
        return $name
    }
    return $value
}

$arrays = @{}
foreach ($path in @("$root\res\values-zh-rCN\arrays.xml", "$root\res\values\arrays.xml")) {
    if (-not (Test-Path $path)) { continue }
    $xml = Get-Content -LiteralPath $path -Raw -Encoding UTF8
    foreach ($m in [regex]::Matches($xml, '<string-array name="([^"]+)"[^>]*>(.*?)</string-array>', 'Singleline')) {
        $name = $m.Groups[1].Value
        if ($arrays.ContainsKey($name)) { continue }
        $items = @()
        foreach ($i in [regex]::Matches($m.Groups[2].Value, '<item>(.*?)</item>', 'Singleline')) {
            $items += (Resolve-Ref ($i.Groups[1].Value.Trim()))
        }
        $arrays[$name] = $items
    }
}

$rows = New-Object System.Collections.Generic.List[string]
$rows.Add("pageKey`tpackName`tprefsName`ttype`tkey`ttitleRes`tdefault`tvalues`tlabels`tmin`tmax")

# 页面里大量 key 用的是常量（KEY_REDIRECT_ENABLED 之类），先把常量表收齐。
# 两套表：全局表按键名收（不同文件可能同名不同值，仅作兜底），对象表按「Object.CONST」收
# （LauncherBackupPrefs.KEY_ENABLED 这种跨文件引用必须靠它，否则整页功能都会漏）。
$consts = @{}
$objConsts = @{}
foreach ($cf in Get-ChildItem "$root\java\com\luckyzyx\luckytool" -Recurse -Filter *.kt) {
    $text = Get-Content $cf.FullName -Raw -Encoding UTF8
    foreach ($m in [regex]::Matches($text, 'const val ([A-Za-z0-9_]+)\s*=\s*"([^"]*)"')) {
        $consts[$m.Groups[1].Value] = $m.Groups[2].Value
    }
    # 每个 const 归属于它前面最近的 object 声明（同一文件内的兄弟对象也能正确归属）
    foreach ($obj in [regex]::Matches($text, '(?m)^\s*(?:private |internal |public )?object\s+([A-Za-z0-9_]+)')) {
        $tail = $text.Substring($obj.Index)
        $c = [regex]::Match($tail, 'const val ([A-Za-z0-9_]+)\s*=\s*"([^"]*)"')
        if ($c.Success) { $objConsts["$($obj.Groups[1].Value).$($c.Groups[1].Value)"] = $c.Groups[2].Value }
    }
}
function Resolve-Key($raw) {
    if ($script:fileConsts -and $script:fileConsts.ContainsKey($raw)) { return $script:fileConsts[$raw] }
    if ($raw.Contains('.')) {
        if ($objConsts.ContainsKey($raw)) { return $objConsts[$raw] }
        $raw = $raw.Substring($raw.LastIndexOf('.') + 1)
    }
    if ($consts.ContainsKey($raw)) { return $consts[$raw] }
    return ''
}

$files = Get-ChildItem "$root\java\com\luckyzyx\luckytool\ui\compose" -Recurse -Filter *.kt
foreach ($f in $files) {
    $text = Get-Content $f.FullName -Raw -Encoding UTF8
    if ($text -notmatch 'PageSpec\(') { continue }

    # 先收本文件的常量：同名常量在不同页面里指向不同键，必须以本文件为准
    $script:fileConsts = @{}
    foreach ($m in [regex]::Matches($text, 'const val ([A-Za-z0-9_]+)\s*=\s*"([^"]*)"')) {
        $script:fileConsts[$m.Groups[1].Value] = $m.Groups[2].Value
    }

    $pageKey = ''; $packName = ''; $prefsName = ''
    if ($text -match 'pageKey\s*=\s*"([^"]+)"') { $pageKey = $matches[1] }
    if ($text -match 'packName\s*=\s*"([^"]+)"') { $packName = $matches[1] }
    if ($text -match 'prefsName\s*=\s*([A-Za-z0-9_.]+)') { $prefsName = $matches[1] }

    $lines = Get-Content $f.FullName
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -notmatch '^\s+(switch|list|slider)\s*\(') { continue }
        $type = $matches[1]

        $chunk = ''
        $depth = 0
        for ($j = $i; $j -lt [Math]::Min($i + 20, $lines.Count); $j++) {
            $chunk += $lines[$j] + "`n"
            $depth += ([regex]::Matches($lines[$j], '\(')).Count
            $depth -= ([regex]::Matches($lines[$j], '\)')).Count
            if ($depth -le 0) { break }
        }

        $key = ''
        if ($chunk -match 'key\s*=\s*"([^"]+)"') { $key = $matches[1] }
        elseif ($chunk -match 'key\s*=\s*([A-Za-z_][A-Za-z0-9_.]*)') { $key = Resolve-Key $matches[1] }
        elseif ($chunk -match '^\s+\w+\("([^"]+)"') { $key = $matches[1] }
        if (-not $key) { continue }

        $titleRes = ''
        if ($chunk -match 'R\.string\.([A-Za-z0-9_]+)') { $titleRes = $matches[1] }

        $default = ''
        if ($chunk -match 'default\s*=\s*"([^"]*)"') { $default = $matches[1] }
        elseif ($chunk -match 'default\s*=\s*(true|false)') { $default = $matches[1] }

        $values = @(); $labels = @(); $min = ''; $max = ''
        if ($type -eq 'list') {
            if ($chunk -match 'entryValues\s*=\s*arrayOf\(([^)]*)\)') {
                $values = [regex]::Matches($matches[1], '"([^"]*)"') | ForEach-Object { $_.Groups[1].Value }
            }
            if ($chunk -match 'entries\s*=\s*c\.resources\.getStringArray\(R\.array\.([A-Za-z0-9_]+)\)') {
                $arrayName = $matches[1]
                if ($arrays.ContainsKey($arrayName)) { $labels = $arrays[$arrayName] }
            } elseif ($chunk -match 'entries\s*=\s*arrayOf\(([^)]*)\)') {
                $labels = [regex]::Matches($matches[1], '"([^"]*)"') | ForEach-Object { $_.Groups[1].Value }
            }
        } elseif ($type -eq 'slider') {
            if ($chunk -match 'valueRange\s*=\s*(-?\d+(?:\.\d+)?)\s*\.\.\s*(-?\d+(?:\.\d+)?)') {
                $min = $matches[1]; $max = $matches[2]
            }
        }

        $rows.Add(("{0}`t{1}`t{2}`t{3}`t{4}`t{5}`t{6}`t{7}`t{8}`t{9}`t{10}" -f `
                    $pageKey, $packName, $prefsName, $type, $key, $titleRes, $default,
            ($values -join '|'), ($labels -join '|'), $min, $max))
    }
}

Set-Content -LiteralPath $outFile -Value $rows -Encoding UTF8
"导出 $($rows.Count - 1) 条功能项；数组定义 $($arrays.Count) 组"
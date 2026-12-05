$ErrorActionPreference = 'SilentlyContinue'
$root = 'D:\AndroidDev\sources'
$projects = @{
    'LUCKY' = "$root\LuckyTool\app\src\main\java"
    'ONEXT' = "$root\ONextBox\app\src\main\java"
    'C17'   = "$root\c17-statusbar\app\src\main\java"
}

$report = @()
$summary = @{}
$classOwners = @{}
$prefKeys = @{}
$targetClasses = @{}

foreach ($p in $projects.Keys) {
    $dir = $projects[$p]
    if (-not (Test-Path $dir)) { $summary[$p] = 'MISSING'; continue }
    $files = Get-ChildItem $dir -Recurse -File -Include *.kt,*.java
    $summary[$p] = "files=$($files.Count)"
    foreach ($f in $files) {
        $text = Get-Content $f.FullName -Raw
        if (-not $text) { continue }
        # 包名 + 类名
        $pkg = ([regex]::Match($text, '(?m)^\s*package\s+([\w\.]+)')).Groups[1].Value
        foreach ($m in [regex]::Matches($text, '(?m)^\s*(?:@\w+(?:\([^\)]*\))?\s*)*(?:public\s+|internal\s+|private\s+)?(?:open\s+|abstract\s+|final\s+|data\s+|sealed\s+|enum\s+|annotation\s+)*(?:class|object|interface)\s+(\w+)')) {
            $fqn = if ($pkg) { "$pkg.$($m.Groups[1].Value)" } else { $m.Groups[1].Value }
            if (-not $classOwners.ContainsKey($fqn)) { $classOwners[$fqn] = @() }
            if ($classOwners[$fqn] -notcontains $p) { $classOwners[$fqn] += $p }
        }
        # Hook 目标类（字符串形式的全限定类名）
        foreach ($m in [regex]::Matches($text, '"((?:com|android|oplus|coloros|io|miui)[\w\.]*\.[A-Z][\w$]*)"')) {
            $cls = $m.Groups[1].Value
            if (-not $targetClasses.ContainsKey($cls)) { $targetClasses[$cls] = @() }
            if ($targetClasses[$cls] -notcontains $p) { $targetClasses[$cls] += $p }
        }
        # 偏好键
        foreach ($m in [regex]::Matches($text, '(?:getBoolean|getString|getInt|getLong|getFloat)\(\s*"([a-z0-9_]{3,60})"')) {
            $k = $m.Groups[1].Value
            if (-not $prefKeys.ContainsKey($k)) { $prefKeys[$k] = @() }
            if ($prefKeys[$k] -notcontains $p) { $prefKeys[$k] += $p }
        }
    }
}

Write-Output "=== 规模 ==="
foreach ($k in $summary.Keys) { Write-Output "$k : $($summary[$k])" }

$dupClasses = $classOwners.GetEnumerator() | Where-Object { $_.Value.Count -gt 1 }
Write-Output "`n=== 跨工程同名类（潜在冲突）: $($dupClasses.Count) ==="
$dupClasses | Select-Object -First 40 | ForEach-Object { Write-Output "$($_.Key)  <-  $($_.Value -join ',')" }

$sharedTargets = $targetClasses.GetEnumerator() | Where-Object { $_.Value.Count -gt 1 }
Write-Output "`n=== 多个工程同时 Hook 的类: $($sharedTargets.Count) ==="
$sharedTargets | Sort-Object { $_.Value.Count } -Descending | Select-Object -First 40 | ForEach-Object { Write-Output "$($_.Key)  <-  $($_.Value -join ',')" }

$dupPrefs = $prefKeys.GetEnumerator() | Where-Object { $_.Value.Count -gt 1 }
Write-Output "`n=== 跨工程同名偏好键: $($dupPrefs.Count) ==="
$dupPrefs | Select-Object -First 30 | ForEach-Object { Write-Output "$($_.Key) <- $($_.Value -join ',')" }
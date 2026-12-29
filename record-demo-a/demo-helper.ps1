# record-demo-a\demo-helper.ps1  —  录屏演示助手
# 用法（在项目根目录的 PowerShell 里）：
#   Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass -Force
#   . .\record-demo-a\demo-helper.ps1
# 之后用: api GET "/movies/home"  /  api POST "/auth/login" "00-login-user1.json"  /  sql "SELECT ..."
$ErrorActionPreference = 'Stop'
if (-not $DemoBase) { $DemoBase = 'http://localhost:8080/api/gy/v1' }
$script:DemoOut = Join-Path $PSScriptRoot 'out'
if (-not (Test-Path $script:DemoOut)) { New-Item -ItemType Directory -Path $script:DemoOut | Out-Null }
$script:DemoCounter = 0
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8; $OutputEncoding = [System.Text.Encoding]::UTF8 } catch {}

function api {
    param(
        [Parameter(Mandatory=$true, Position=0)][string]$Method,
        [Parameter(Mandatory=$true, Position=1)][string]$Path,
        [Parameter(Position=2)][object]$Json,
        [Parameter(Position=3)][string]$Token
    )
    $uri = if ($Path -match '^https?://') { $Path } else { $DemoBase + $Path }
    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    $body = $null
    if ($null -ne $Json) {
        if ($Json -is [string]) {
            if ($Json -match '^\s*[\{\[]') { $body = $Json }
            else {
                $f = Join-Path $PSScriptRoot ("payloads\" + $Json)
                if (Test-Path $f) { $body = Get-Content -Raw -Encoding UTF8 $f } else { $body = $Json }
            }
        } else {
            $body = $Json | ConvertTo-Json -Depth 8 -Compress
        }
    }
    $text = $null
    try {
        if ($null -ne $body) {
            $resp = Invoke-WebRequest -Uri $uri -Method $Method -Headers $headers -ContentType 'application/json; charset=utf-8' -Body $body -UseBasicParsing
        } else {
            $resp = Invoke-WebRequest -Uri $uri -Method $Method -Headers $headers -UseBasicParsing
        }
        if ($resp.PSObject.Properties.Name -contains 'RawContentStream' -and $resp.RawContentStream) {
            $ms = New-Object System.IO.MemoryStream
            $resp.RawContentStream.CopyTo($ms)
            $text = [System.Text.Encoding]::UTF8.GetString($ms.ToArray())
        } else { $text = $resp.Content }
    } catch {
        $r = $_.Exception.Response
        if ($null -eq $r) { throw }
        $s = $r.GetResponseStream()
        $rd = New-Object System.IO.StreamReader($s, [System.Text.Encoding]::UTF8)
        $text = $rd.ReadToEnd(); $rd.Close()
    }
    if ($null -eq $text) { $text = '' }
    $script:DemoCounter++
    $outfile = Join-Path $script:DemoOut ("{0}-{1}.json" -f (Get-Date -Format 'yyyyMMdd-HHmmss'), $script:DemoCounter)
    [System.IO.File]::WriteAllText($outfile, $text, (New-Object System.Text.UTF8Encoding($false)))
    return ($text | ConvertFrom-Json)
}

function sql {
    param([Parameter(Mandatory=$true)][string]$Query)
    $mysql = 'D:\rj\MySQL\MySQL Server 8.0\bin\mysql.exe'
    $pw = if ($env:MYSQL_PASSWORD) { $env:MYSQL_PASSWORD } else { '3.1415926' }
    & $mysql -uroot "-p$pw" --default-character-set=utf8mb4 gy_cinema -e $Query
}

Write-Host "Demo helper loaded. API base: $DemoBase"

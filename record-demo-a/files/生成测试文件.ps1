# 生成录屏用的上传测试文件（不随仓库提交大文件）
$dir = $PSScriptRoot
Add-Type -AssemblyName System.Drawing
# 1) 合法小图 64x64
$bmp = New-Object System.Drawing.Bitmap 64,64
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.Clear([System.Drawing.Color]::FromArgb(54,120,200)); $g.Dispose()
$bmp.Save((Join-Path $dir 'upload-ok.png'), [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
# 2) 非图片（改名的 txt）
Set-Content -Path (Join-Path $dir 'not-image.txt') -Value 'not an image' -Encoding ASCII
# 3) 6MB 假 png（只用于测试“超过 5MB 被拒”）
$bytes = New-Object byte[] (6*1024*1024)
[System.IO.File]::WriteAllBytes((Join-Path $dir 'too-big.png'), $bytes)
Write-Host '已生成 upload-ok.png / not-image.txt / too-big.png'

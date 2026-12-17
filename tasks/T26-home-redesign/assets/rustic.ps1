# Photographs rustic.html, one material at a time, into the app's pictures. The cover becomes a JPEG (no see-through parts).
param([string]$Only)
$edge = @("$env:ProgramFiles\Google\Chrome\Application\chrome.exe","${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
$out = (Resolve-Path "$PSScriptRoot\..\..\..\app\ui\src\main\res\drawable-nodpi").Path
Add-Type -AssemblyName System.Drawing
$all = @(@('cover',390,844,2), @('page',378,250,3), @('stitch',378,250,3), @('rim',70,80,4), @('face',70,80,4), @('coin',46,46,4), @('ring',240,240,3), @('band',240,240,3))
foreach ($m in $all) {
    if ($Only -and $m[0] -ne $Only) { continue }
    $png = "$out\rustic_$($m[0]).png"
    # headless windows have a minimum width, so the picture is taken large and cut to size
    $w = [Math]::Max($m[1], 600); $h = [Math]::Max($m[2], 500); $tmp = "$env:TEMP\rustic_$($m[0]).png"
    Remove-Item $tmp -ErrorAction SilentlyContinue
    Start-Process $edge -Wait -ArgumentList '--headless','--disable-gpu','--hide-scrollbars',"--force-device-scale-factor=$($m[3])",'--default-background-color=00000000',"--window-size=$w,$h",'--virtual-time-budget=4000',"--user-data-dir=`"$env:TEMP\t26-wax`"","--screenshot=`"$tmp`"","`"file:///$($PSScriptRoot -replace '\\','/')/rustic.html?s=$($m[0])`""
    $src = [Drawing.Bitmap]::FromFile($tmp)
    $cut = $src.Clone((New-Object Drawing.Rectangle 0,0,($m[1]*$m[3]),($m[2]*$m[3])), [Drawing.Imaging.PixelFormat]::Format32bppArgb)
    if ($m[0] -eq 'cover') {
        $j = [Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
        $e = New-Object Drawing.Imaging.EncoderParameters 1; $e.Param[0] = New-Object Drawing.Imaging.EncoderParameter ([Drawing.Imaging.Encoder]::Quality), ([long]80)
        $cut.Save("$out\rustic_cover.jpg", $j, $e)
    } else { $cut.Save($png) }
    $cut.Dispose(); $src.Dispose()
}
Get-ChildItem $out -Filter 'rustic_*' | Select-Object Name, Length

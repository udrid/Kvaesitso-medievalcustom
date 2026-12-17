# Builds Bound-Book-keyboard.zip (FUTO Keyboard 0.1.30+ theme): leather from the Home wallpaper picture, darkened so letters stand out.
Add-Type -AssemblyName System.Drawing
$src=[Drawing.Image]::FromFile("$PSScriptRoot\..\..\..\docs\design\shots\T26\wallpaper.png")
$b=New-Object Drawing.Bitmap 1080,900;$g=[Drawing.Graphics]::FromImage($b)
$g.DrawImage($src,(New-Object Drawing.Rectangle 0,0,1080,900),(New-Object Drawing.Rectangle 0,700,1080,900),'Pixel')
$g.FillRectangle((New-Object Drawing.SolidBrush ([Drawing.Color]::FromArgb(95,8,3,2))),0,0,1080,900)
$g.FillRectangle((New-Object Drawing.SolidBrush ([Drawing.Color]::FromArgb(255,160,118,58))),0,0,1080,3)
$j=[Drawing.Imaging.ImageCodecInfo]::GetImageEncoders()|?{$_.MimeType -eq 'image/jpeg'};$e=New-Object Drawing.Imaging.EncoderParameters 1;$e.Param[0]=New-Object Drawing.Imaging.EncoderParameter ([Drawing.Imaging.Encoder]::Quality),([long]86)
$b.Save("$PSScriptRoot\leather.jpg",$j,$e);$src.Dispose()
Compress-Archive "$PSScriptRoot\theme.txt","$PSScriptRoot\leather.jpg","$PSScriptRoot\BookType.ttf","$PSScriptRoot\OFL-imfellenglish.txt" "$PSScriptRoot\Bound-Book-keyboard.zip" -Force
Get-ChildItem $PSScriptRoot | Select-Object Name,Length

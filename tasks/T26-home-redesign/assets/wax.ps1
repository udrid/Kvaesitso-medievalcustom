# Photographs wax.html with a see-through background: 4 seals, 66 css px each, 3x.
$edge = @("$env:ProgramFiles\Google\Chrome\Application\chrome.exe","${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
$out = Resolve-Path "$PSScriptRoot\..\..\..\app\ui\src\main\res\drawable-nodpi"
Start-Process $edge -Wait -ArgumentList '--headless','--disable-gpu','--hide-scrollbars','--force-device-scale-factor=3','--default-background-color=00000000','--window-size=264,66',"--user-data-dir=`"$env:TEMP\t26-wax`"","--screenshot=`"$out\medieval_wax.png`"","`"file:///$($PSScriptRoot -replace '\\','/')/wax.html`""
Get-Item "$out\medieval_wax.png","$out\medieval_leather.png" | Select-Object Name,Length

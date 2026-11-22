param(
    [string]$LanAddress = '192.168.200.105',
    [int]$Port = 18443
)
$ErrorActionPreference = 'Stop'
$taskName = 'RadiationMonitor-TestServer'
$scriptPath = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot 'start-test-server-after-logon.ps1')).Path
$powershell = Join-Path $PSHOME 'powershell.exe'
if (-not (Test-Path -LiteralPath $powershell)) {
    $powershell = (Get-Command powershell.exe -ErrorAction Stop).Source
}
$arguments = "-NoProfile -ExecutionPolicy Bypass -File `"$scriptPath`" -LanAddress $LanAddress -Port $Port"
$action = New-ScheduledTaskAction -Execute $powershell -Argument $arguments -WorkingDirectory $PSScriptRoot
$user = "$env:USERDOMAIN\$env:USERNAME"
$trigger = New-ScheduledTaskTrigger -AtLogOn -User $user
$principal = New-ScheduledTaskPrincipal -UserId $user -LogonType Interactive -RunLevel Limited
$settings = New-ScheduledTaskSettingsSet -MultipleInstances IgnoreNew -StartWhenAvailable `
    -RestartCount 3 -RestartInterval (New-TimeSpan -Minutes 1) `
    -ExecutionTimeLimit (New-TimeSpan -Seconds 0)
Register-ScheduledTask -TaskName $taskName -Action $action -Trigger $trigger `
    -Principal $principal -Settings $settings -Description 'Starts the local Radiation Monitor HTTPS test server after Windows sign-in.' -Force | Out-Null
Write-Host "Installed $taskName for $user. It starts after Windows sign-in."
Write-Host "Test with: Start-ScheduledTask -TaskName '$taskName'"

param(
    [string]$LanAddress = '192.168.200.105',
    [int]$Port = 18443
)
$ErrorActionPreference = 'Stop'

function Test-LocalAddress([string]$Address) {
    foreach ($adapter in [System.Net.NetworkInformation.NetworkInterface]::GetAllNetworkInterfaces()) {
        if ($adapter.OperationalStatus -ne 'Up') { continue }
        foreach ($unicast in $adapter.GetIPProperties().UnicastAddresses) {
            if ($unicast.Address.ToString() -eq $Address) { return $true }
        }
    }
    return $false
}

function Test-Listener([string]$Address, [int]$PortNumber) {
    $client = [System.Net.Sockets.TcpClient]::new()
    try {
        $result = $client.BeginConnect($Address, $PortNumber, $null, $null)
        if (-not $result.AsyncWaitHandle.WaitOne(1000)) { return $false }
        $client.EndConnect($result)
        return $true
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

$deadline = (Get-Date).AddMinutes(5)
while (-not (Test-LocalAddress $LanAddress)) {
    if ((Get-Date) -ge $deadline) { throw "LAN address $LanAddress did not become available within 5 minutes." }
    Start-Sleep -Seconds 5
}

if (Test-Listener $LanAddress $Port) {
    Write-Host "Port $Port is already accepting connections on $LanAddress; no second server started."
    return
}

$certificateDirectory = Join-Path $PSScriptRoot '..\radiation-pi\data\lan-https'
& (Join-Path $PSScriptRoot 'run-lan-https.ps1') -LanAddress $LanAddress -Port $Port `
    -KeyStorePath (Join-Path $certificateDirectory 'server.p12') `
    -KeyStorePasswordFile (Join-Path $certificateDirectory 'keystore-password.txt')
if ($LASTEXITCODE -ne 0) { throw "PostgreSQL server exited with code $LASTEXITCODE." }

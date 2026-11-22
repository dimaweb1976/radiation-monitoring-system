param(
    [Parameter(Mandatory = $true)][string]$LanAddress,
    [Parameter(Mandatory = $true)][string]$KeyStorePath,
    [Parameter(Mandatory = $true)][string]$KeyStorePasswordFile,
    [int]$Port = 8443
)
$ErrorActionPreference = 'Stop'
$localEnvironment = Join-Path $PSScriptRoot '.env.local.ps1'
if (-not (Test-Path -LiteralPath $localEnvironment)) {
    throw "Missing $localEnvironment. Configure local database and API tokens first."
}
$keyStore = (Resolve-Path -LiteralPath $KeyStorePath).Path
$password = (Get-Content -LiteralPath $KeyStorePasswordFile -Raw).Trim()
if (-not $password) { throw 'The keystore password file is empty.' }
$ip = [System.Net.IPAddress]::Parse($LanAddress)
if ($ip.AddressFamily -ne [System.Net.Sockets.AddressFamily]::InterNetwork) {
    throw 'LanAddress must be an IPv4 address assigned to this Windows computer.'
}
if ($Port -lt 1 -or $Port -gt 65535) { throw 'Port must be between 1 and 65535.' }

. $localEnvironment
$settings = @{
    SERVER_ADDRESS = $LanAddress
    SERVER_PORT = [string]$Port
    SERVER_SSL_KEY_STORE = 'file:///' + $keyStore.Replace('\', '/')
    SERVER_SSL_KEY_STORE_PASSWORD = $password
    SERVER_SSL_KEY_STORE_TYPE = 'PKCS12'
    SERVER_SSL_KEY_ALIAS = 'radiation-test'
}
$old = @{}
foreach ($name in $settings.Keys) {
    $old[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
    [Environment]::SetEnvironmentVariable($name, $settings[$name], 'Process')
}
try {
    Write-Host "Operational HTTPS server: https://$($LanAddress):$Port/"
    & (Join-Path $PSScriptRoot 'mvnw.cmd') 'spring-boot:run'
} finally {
    foreach ($name in $settings.Keys) {
        [Environment]::SetEnvironmentVariable($name, $old[$name], 'Process')
    }
}

$ErrorActionPreference = 'Stop'

try {
    $response = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/stations' -TimeoutSec 3
    if ($response.StatusCode -eq 200) {
        Write-Host 'Radiation Monitor already responds on localhost:8080.'
        return
    }
} catch {
    # The server is not ready yet.
}

& (Join-Path $PSScriptRoot 'run-local.ps1')
if ($LASTEXITCODE -ne 0) { throw "PostgreSQL server exited with code $LASTEXITCODE." }

param(
    [string]$DecolectaToken
)

$ErrorActionPreference = 'Stop'

if ([string]::IsNullOrWhiteSpace($DecolectaToken)) {
    $DecolectaToken = [Environment]::GetEnvironmentVariable('DECOLECTA_API_TOKEN', 'User')
}

if ([string]::IsNullOrWhiteSpace($DecolectaToken)) {
    $secureToken = Read-Host 'Pega el token vigente de Decolecta' -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureToken)
    try {
        $DecolectaToken = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

if ([string]::IsNullOrWhiteSpace($DecolectaToken)) {
    throw 'El token de Decolecta es obligatorio para habilitar la consulta por DNI.'
}

$env:DECOLECTA_API_TOKEN = $DecolectaToken
Write-Host 'Iniciando MS6 con consulta DNI habilitada...' -ForegroundColor Cyan
& "$PSScriptRoot\mvnw.cmd" spring-boot:run

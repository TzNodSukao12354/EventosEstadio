$ErrorActionPreference = "Stop"

$backendPath = Join-Path $PSScriptRoot "backend"
$maven = Get-Command mvn -ErrorAction SilentlyContinue
if ($null -eq $maven) {
    throw "Maven was not found. Install Maven or start the backend using the project's configured Java environment."
}

$adminUsername = Read-Host "Choose a username for the temporary V2 administrator"
if ([string]::IsNullOrWhiteSpace($adminUsername)) {
    throw "The administrator username cannot be empty."
}

$adminPassword = Read-Host "Choose an administrator password (at least 12 characters)" -AsSecureString
if ($adminPassword.Length -lt 12) {
    throw "The administrator password must contain at least 12 characters."
}

$previousUsername = Get-Item Env:BOOTSTRAP_ADMIN_USERNAME -ErrorAction SilentlyContinue
$previousPassword = Get-Item Env:BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($adminPassword)

try {
    $env:BOOTSTRAP_ADMIN_USERNAME = $adminUsername
    $env:BOOTSTRAP_ADMIN_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    Push-Location $backendPath
    & $maven.Source spring-boot:run "-Dspring-boot.run.profiles=demo"
    if ($LASTEXITCODE -ne 0) {
        throw "The V2 backend stopped with an error. Read the Maven output above."
    }
}
finally {
    if ((Get-Location).Path -eq $backendPath) {
        Pop-Location
    }
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    if ($null -eq $previousUsername) {
        Remove-Item Env:BOOTSTRAP_ADMIN_USERNAME -ErrorAction SilentlyContinue
    }
    else {
        $env:BOOTSTRAP_ADMIN_USERNAME = $previousUsername.Value
    }
    if ($null -eq $previousPassword) {
        Remove-Item Env:BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    }
    else {
        $env:BOOTSTRAP_ADMIN_PASSWORD = $previousPassword.Value
    }
}

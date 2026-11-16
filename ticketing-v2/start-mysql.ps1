$ErrorActionPreference = "Stop"

$backendPath = Join-Path $PSScriptRoot "backend"
$maven = Get-Command mvn -ErrorAction SilentlyContinue
if ($null -eq $maven) {
    throw "Maven was not found. Install Maven or start the backend using the project's configured Java environment."
}

$dbUsername = Read-Host "MySQL username [root]"
if ([string]::IsNullOrWhiteSpace($dbUsername)) {
    $dbUsername = "root"
}
$dbPassword = Read-Host "MySQL password (input is hidden)" -AsSecureString

$adminUsername = Read-Host "V2 administrator username"
if ([string]::IsNullOrWhiteSpace($adminUsername)) {
    throw "The administrator username cannot be empty."
}
$adminPassword = Read-Host "V2 administrator password (at least 12 characters)" -AsSecureString
if ($adminPassword.Length -lt 12) {
    throw "The administrator password must contain at least 12 characters."
}

$environmentNames = @(
    "DB_USERNAME",
    "DB_PASSWORD",
    "BOOTSTRAP_ADMIN_USERNAME",
    "BOOTSTRAP_ADMIN_PASSWORD"
)
$previousEnvironment = @{}
foreach ($name in $environmentNames) {
    $previousEnvironment[$name] = Get-Item "Env:$name" -ErrorAction SilentlyContinue
}

function ConvertTo-PlainText {
    param([Security.SecureString]$Value)
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Value)
    try {
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

try {
    $env:DB_USERNAME = $dbUsername
    $env:DB_PASSWORD = ConvertTo-PlainText $dbPassword
    $env:BOOTSTRAP_ADMIN_USERNAME = $adminUsername
    $env:BOOTSTRAP_ADMIN_PASSWORD = ConvertTo-PlainText $adminPassword

    Push-Location $backendPath
    & $maven.Source spring-boot:run "-Dspring-boot.run.profiles=local"
    if ($LASTEXITCODE -ne 0) {
        throw "The V2 backend stopped with an error. Read the Maven output above."
    }
}
finally {
    if ((Get-Location).Path -eq $backendPath) {
        Pop-Location
    }
    foreach ($name in $environmentNames) {
        $previous = $previousEnvironment[$name]
        if ($null -eq $previous) {
            Remove-Item "Env:$name" -ErrorAction SilentlyContinue
        }
        else {
            Set-Item "Env:$name" $previous.Value
        }
    }
}

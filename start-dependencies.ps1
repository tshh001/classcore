$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$envPath = Join-Path $PSScriptRoot '.env'
$examplePath = Join-Path $PSScriptRoot '.env.example'
$envAlreadyExists = Test-Path $envPath
$currentLines = @()

if ($envAlreadyExists) {
    $currentLines = Get-Content $envPath -Encoding UTF8
    $mysqlPasswordLine = $currentLines | Where-Object { $_ -match '^CLASSCORE_DB_ROOT_PASSWORD=' } | Select-Object -First 1
    $hasMysqlPassword = $mysqlPasswordLine -and $mysqlPasswordLine -match '^CLASSCORE_DB_ROOT_PASSWORD=.+$' -and $mysqlPasswordLine -notmatch '^CLASSCORE_DB_ROOT_PASSWORD=replace-with-'
}
else {
    $hasMysqlPassword = $false
}

$projectName = $env:COMPOSE_PROJECT_NAME
if (-not $projectName -and $envAlreadyExists) {
    $projectNameLine = $currentLines | Where-Object { $_ -match '^COMPOSE_PROJECT_NAME=' } | Select-Object -First 1
    if ($projectNameLine) {
        $projectName = $projectNameLine.Substring('COMPOSE_PROJECT_NAME='.Length)
    }
}
if (-not $projectName) {
    $projectName = (Split-Path $PSScriptRoot -Leaf).ToLowerInvariant() -replace '[^a-z0-9_-]', ''
}
$mysqlVolume = "${projectName}_mysql-data"
$volumeNames = docker volume ls --format '{{.Name}}'
if ($LASTEXITCODE -ne 0) {
    throw 'Unable to inspect Docker volumes. Confirm Docker Desktop is running.'
}
$hasExistingMysqlVolume = $volumeNames -contains $mysqlVolume
if ($hasExistingMysqlVolume -and -not $hasMysqlPassword) {
    throw "Existing MySQL volume '$mysqlVolume' found, but .env has no usable CLASSCORE_DB_ROOT_PASSWORD. Restore the original .env; the database password cannot be regenerated without resetting the data volume."
}

if (-not (Test-Path $envPath)) {
    Copy-Item $examplePath $envPath
}

$lines = [System.Collections.Generic.List[string]]::new()
Get-Content $envPath -Encoding UTF8 | ForEach-Object { $lines.Add($_) }

function New-Secret {
    $bytes = New-Object byte[] 32
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $generator.GetBytes($bytes)
        return [System.BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
    }
    finally {
        $generator.Dispose()
    }
}

function Set-DefaultEntry([string]$name, [string]$value) {
    $pattern = '^' + [regex]::Escape($name) + '='
    $index = -1
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -match $pattern) {
            $index = $i
            break
        }
    }
    if ($index -lt 0) {
        $lines.Add("$name=$value")
    }
    elseif ($lines[$index] -match '^' + [regex]::Escape($name) + '=(|replace-with-.+)$') {
        $lines[$index] = "$name=$value"
    }
}

Set-DefaultEntry 'CLASSCORE_DB_ROOT_PASSWORD' (New-Secret)
Set-DefaultEntry 'CLASSCORE_REDIS_PASSWORD' (New-Secret)

$utf8WithoutBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($envPath, ($lines -join "`r`n") + "`r`n", $utf8WithoutBom)

docker compose up -d --wait mysql redis
if ($LASTEXITCODE -ne 0) {
    throw 'MySQL or Redis did not start successfully. Check Docker Desktop and run docker compose logs mysql redis.'
}

Write-Host 'MySQL and Redis are ready. Locally generated credentials are saved in the Git-ignored .env file.'

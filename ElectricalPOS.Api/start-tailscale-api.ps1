<#
.SYNOPSIS
    Starts ElectricalPOS.Api bound cleanly for LAN + Tailscale remote access from the Android app.
.DESCRIPTION
    Detects the active Tailscale IPv4 address (100.x.y.z) and LAN IPv4 address,
    prints the exact URLs to paste into the ElectricalPOS mobile app,
    optionally creates the Windows Firewall rule for TCP port 5000, and runs the API.
#>
param(
    [int]$Port = 5000,
    [switch]$ConfigureFirewall
)

$ErrorActionPreference = "Stop"
Set-Location -Path $PSScriptRoot

if ($ConfigureFirewall) {
    $ruleName = "ElectricalPOS API (Port $Port)"
    $existing = Get-NetFirewallRule -DisplayName $ruleName -ErrorAction SilentlyContinue
    if (-not $existing) {
        New-NetFirewallRule -DisplayName $ruleName `
            -Direction Inbound `
            -Action Allow `
            -Protocol TCP `
            -LocalPort $Port `
            -Profile Any | Out-Null
        Write-Host "[OK] Firewall rule created for TCP port $Port." -ForegroundColor Green
    } else {
        Write-Host "[OK] Firewall rule already exists for TCP port $Port." -ForegroundColor Green
    }
}

$tailscaleIp = $null
$tailscaleDns = $null
if (Get-Command tailscale -ErrorAction SilentlyContinue) {
    try {
        $tailscaleIp = (tailscale ip -4 2>$null | Select-Object -First 1).Trim()
        $statusJson = tailscale status --json 2>$null | ConvertFrom-Json
        if ($statusJson.Self.DNSName) {
            $tailscaleDns = $statusJson.Self.DNSName.TrimEnd('.')
        }
    } catch {
        # Tailscale may not be logged in yet.
    }
}

$lanIp = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object {
        $_.IPAddress -notlike "127.*" -and
        $_.IPAddress -notlike "169.254.*" -and
        $_.IPAddress -notlike "100.*" -and
        $_.PrefixOrigin -ne "WellKnown"
    } |
    Select-Object -First 1 -ExpandProperty IPAddress

Write-Host ""
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  ElectricalPOS.Api - LAN & Tailscale Remote Host" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
if ($tailscaleIp) {
    Write-Host "  Tailscale IP  : http://$tailscaleIp`:$Port" -ForegroundColor Green
} else {
    Write-Host "  Tailscale IP  : [Not detected - run 'tailscale up']" -ForegroundColor Yellow
}
if ($tailscaleDns) {
    Write-Host "  MagicDNS URL  : http://$tailscaleDns`:$Port" -ForegroundColor Green
}
if ($lanIp) {
    Write-Host "  LAN Wi-Fi URL : http://$lanIp`:$Port" -ForegroundColor White
}
Write-Host "  Swagger UI    : http://localhost:$Port/swagger" -ForegroundColor DarkGray
Write-Host "  Health Check  : http://localhost:$Port/api/health" -ForegroundColor DarkGray
Write-Host "  HTTPS (Opt.)  : tailscale serve --bg https / http://127.0.0.1:$Port" -ForegroundColor DarkCyan
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host ""

if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) {
    $secretDir = Join-Path $env:LOCALAPPDATA "ElectricalPOS"
    $secretFile = Join-Path $secretDir "jwt_secret.key"
    if (Test-Path $secretFile) {
        $env:JWT_SECRET = (Get-Content -Path $secretFile -Raw).Trim()
    } else {
        New-Item -ItemType Directory -Path $secretDir -Force | Out-Null
        $bytes = New-Object byte[] 48
        $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
        try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
        $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
        Set-Content -Path $secretFile -Value $env:JWT_SECRET -NoNewline
        Write-Host "[OK] Generated strong local JWT signing key at $secretFile" -ForegroundColor Green
    }
}

$env:ASPNETCORE_URLS = "http://0.0.0.0:$Port"
dotnet run --project "$PSScriptRoot\ElectricalPOS.Api.csproj"

$ErrorActionPreference = 'Stop'

$certDir = Split-Path -Parent $MyInvocation.MyCommand.Path

if (-not (Get-Command mkcert -ErrorAction SilentlyContinue)) {
    throw "mkcert no esta instalado en PATH. Instalalo con: winget install FiloSottile.mkcert"
}

Write-Host "Asegurando Root CA local de mkcert..."
mkcert -install

Write-Host "Generando certificados TLS locales en $certDir ..."
mkcert `
    -cert-file (Join-Path $certDir 'localhost.pem') `
    -key-file (Join-Path $certDir 'localhost-key.pem') `
    localhost 127.0.0.1 '::1' '*.localhost' '*.restosuite.local' restosuite.local backend

Write-Host "Certificados listos: localhost.pem y localhost-key.pem"

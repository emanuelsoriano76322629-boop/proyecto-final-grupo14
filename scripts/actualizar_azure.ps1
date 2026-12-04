# Sube los cambios a GitHub y actualiza StepMatch en Azure con un solo comando.
# Uso (PowerShell, desde la carpeta del proyecto):
#   .\scripts\actualizar_azure.ps1 "Describe aquí tu cambio"
# Requisitos: la llave SSH en $HOME\.ssh\azure_grupo14 y la VM encendida.
param([string]$Mensaje = "Actualización del proyecto")

$ErrorActionPreference = "Stop"
$Servidor = "azureuser@stepmatch-grupo14.chilecentral.cloudapp.azure.com"
$Llave = Join-Path $HOME ".ssh\azure_grupo14"
Set-Location (Split-Path $PSScriptRoot -Parent)

Write-Host "1/3 Guardando cambios en Git..." -ForegroundColor Cyan
git add -A
git diff --cached --quiet
if ($LASTEXITCODE -ne 0) { git commit -m $Mensaje } else { Write-Host "   (no hay cambios nuevos que guardar)" }

Write-Host "2/3 Subiendo a GitHub..." -ForegroundColor Cyan
git push

Write-Host "3/3 Actualizando el servidor de Azure (puede tardar 3-5 min si cambió la app)..." -ForegroundColor Cyan
ssh -i $Llave -o ConnectTimeout=15 $Servidor "cd ~/grupo14 && git pull --ff-only && docker compose up -d --build && docker compose ps --format '{{.Service}}  {{.Status}}'"
if ($LASTEXITCODE -ne 0) {
  Write-Host "No se pudo actualizar el servidor. ¿La VM está encendida? ¿El firewall permite tu red?" -ForegroundColor Red
  exit 1
}
Write-Host "Listo: http://stepmatch-grupo14.chilecentral.cloudapp.azure.com (las réplicas tardan ~1 min en quedar healthy)" -ForegroundColor Green

# Demo de DRP (PowerShell): toma el último respaldo, rompe la base (DROP), restaura BD + fotos y mide el RTO.
$ErrorActionPreference = 'Continue'
Set-Location (Join-Path $PSScriptRoot "..")

$sql = Get-ChildItem backups\respaldo_*.sql.gz -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$fotos = Get-ChildItem backups\uploads_*.tgz -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $sql) { Write-Host "No hay respaldos en backups\ (espera 1 minuto tras levantar el stack)"; exit 1 }
Write-Host "Respaldo de BD:    $($sql.Name)"
Write-Host "Respaldo de fotos: $(if ($fotos) { $fotos.Name } else { '<ninguno>' })"

# Las credenciales se leen del propio contenedor db
# El 2>/dev/null va dentro del contenedor: PowerShell 5.1 trata el stderr de un .exe como error
# (y las comillas dobles se escapan a mano por el paso de argumentos de PowerShell 5.1)
function Invoke-Db([string]$cmd) { $arg = "($cmd) 2>/dev/null"; docker compose exec -T db sh -c $arg.Replace('"', '\"') }
$cuenta = 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -N -e "SELECT COUNT(*) FROM zapatilla" $MYSQL_DATABASE'
function Get-Http { try { (Invoke-WebRequest http://localhost/zapatillas -UseBasicParsing -TimeoutSec 10).StatusCode } catch { if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 'error' } } }

Write-Host "Zapatillas antes del desastre: $(Invoke-Db $cuenta)"
Write-Host ">> DESASTRE: se elimina la base de datos"
Invoke-Db 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "DROP DATABASE $MYSQL_DATABASE"' | Out-Null
Write-Host "   /zapatillas ahora responde: HTTP $(Get-Http)"

Write-Host ">> RECUPERACIÓN (cronómetro en marcha)"
$cronometro = [Diagnostics.Stopwatch]::StartNew()
Invoke-Db 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "CREATE DATABASE $MYSQL_DATABASE CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"' | Out-Null
$dbId = docker compose ps -q db
docker cp $sql.FullName "${dbId}:/tmp/restaurar.sql.gz"
Invoke-Db 'gunzip -c /tmp/restaurar.sql.gz | mysql -uroot -p"$MYSQL_ROOT_PASSWORD" $MYSQL_DATABASE; rm -f /tmp/restaurar.sql.gz' | Out-Null
if ($fotos) {
  $appId = (docker compose ps -q app | Select-Object -First 1)
  docker cp $fotos.FullName "${appId}:/tmp/fotos.tgz"
  docker compose exec -T -u root --index 1 app sh -c 'tar xzf /tmp/fotos.tgz -C /data/uploads && chown -R app:app /data/uploads; rm -f /tmp/fotos.tgz'
}
$codigo = 'error'
for ($i = 0; $i -lt 60; $i++) { $codigo = Get-Http; if ($codigo -eq 200) { break }; Start-Sleep -Seconds 1 }
$cronometro.Stop()
Write-Host "   /zapatillas responde: HTTP $codigo"
Write-Host "Zapatillas tras restaurar: $(Invoke-Db $cuenta)"
Write-Host "RTO medido: $([int]$cronometro.Elapsed.TotalMilliseconds) ms"
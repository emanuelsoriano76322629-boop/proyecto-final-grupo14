# Demo de tolerancia a fallas (PowerShell): se "cae" una réplica y el servicio sigue respondiendo.
# Se usa 'kill 1' dentro del contenedor (no 'docker kill'): así Docker aplica restart: unless-stopped.
Set-Location (Join-Path $PSScriptRoot "..")
Write-Host "Réplicas actuales:"; docker compose ps app --format '{{.Name}}  {{.Status}}'
$victima = (docker compose ps -q app | Select-Object -First 1)
$nombre = (docker inspect -f '{{.Name}}' $victima).TrimStart('/')
Write-Host "Reinicios antes: $(docker inspect -f '{{.RestartCount}}' $victima)"
Write-Host ">> Tumbando la réplica $nombre (kill 1 dentro del contenedor)"
docker exec $victima sh -c 'kill 1'
for ($i = 1; $i -le 20; $i++) {
  try {
    $r = Invoke-WebRequest -Uri http://localhost/ -UseBasicParsing -TimeoutSec 10
    $codigo = $r.StatusCode; $rep = $r.Headers['X-Replica']
  } catch {
    $codigo = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 'error' }
    $rep = '?'
  }
  Write-Host "petición $i -> HTTP $codigo  réplica $rep"
  Start-Sleep -Milliseconds 500
}
Write-Host "Docker la reinicia solo (restart: unless-stopped); esperando..."
$rc = 0
for ($i = 1; $i -le 30; $i++) {
  $rc = [int](docker inspect -f '{{.RestartCount}}' $victima)
  if ($rc -ge 1) { break }
  Start-Sleep -Seconds 1
}
Write-Host "RestartCount de ${nombre}: $rc"
docker compose ps app --format '{{.Name}}  {{.Status}}'
#!/usr/bin/env bash
# Demo de tolerancia a fallas: se "cae" una réplica y el servicio sigue respondiendo.
# Se usa 'kill 1' dentro del contenedor (no 'docker kill'): así Docker aplica restart: unless-stopped.
set -u
export MSYS_NO_PATHCONV=1   # evita que Git Bash en Windows reescriba rutas
cd "$(dirname "$0")/.."
echo "Réplicas actuales:"; docker compose ps app --format '{{.Name}}  {{.Status}}'
VICTIMA=$(docker compose ps -q app | head -n1)
NOMBRE=$(docker inspect -f '{{.Name}}' "$VICTIMA" | tr -d '/')
echo "Reinicios antes: $(docker inspect -f '{{.RestartCount}}' "$VICTIMA")"
echo ">> Tumbando la réplica $NOMBRE (kill 1 dentro del contenedor)"
docker exec "$VICTIMA" sh -c 'kill 1'
for i in $(seq 1 20); do
  curl -s -o /dev/null -D - -w "%{http_code}" http://localhost/ | awk -v n="$i" 'BEGIN{r="?"} /^[Xx]-[Rr]eplica:/{r=$2} /^[0-9][0-9][0-9]$/{c=$1} END{gsub(/\r/,"",r); printf "petición %d -> HTTP %s  réplica %s\n", n, c, r}'
  sleep 0.5
done
echo "Docker la reinicia solo (restart: unless-stopped); esperando..."
for i in $(seq 1 30); do
  RC=$(docker inspect -f '{{.RestartCount}}' "$VICTIMA")
  [ "$RC" -ge 1 ] && break
  sleep 1
done
echo "RestartCount de $NOMBRE: $RC"
docker compose ps app --format '{{.Name}}  {{.Status}}'
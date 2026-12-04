#!/usr/bin/env bash
# Demo de DRP: toma el último respaldo, rompe la base (DROP), restaura BD + fotos y mide el RTO.
set -euo pipefail
export MSYS_NO_PATHCONV=1   # evita que Git Bash en Windows reescriba rutas como /data/uploads
cd "$(dirname "$0")/.."

SQL=$(ls -1t backups/respaldo_*.sql.gz 2>/dev/null | head -n1 || true)
FOTOS=$(ls -1t backups/uploads_*.tgz 2>/dev/null | head -n1 || true)
[ -n "$SQL" ] || { echo "No hay respaldos en backups/ (espera 1 minuto tras levantar el stack)"; exit 1; }
echo "Respaldo de BD:    $SQL"
echo "Respaldo de fotos: ${FOTOS:-<ninguno>}"

# Credenciales: se leen del propio contenedor db (no dependen de .env en el host)
db() { docker compose exec -T db sh -c "$1" 2>/dev/null; }
CUENTA='mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -N -e "SELECT COUNT(*) FROM zapatilla" $MYSQL_DATABASE'
ROMPER='mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "DROP DATABASE $MYSQL_DATABASE"'
CREAR='mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "CREATE DATABASE $MYSQL_DATABASE CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"'
CARGAR='mysql -uroot -p"$MYSQL_ROOT_PASSWORD" $MYSQL_DATABASE'

echo "Zapatillas antes del desastre: $(db "$CUENTA")"
echo ">> DESASTRE: se elimina la base de datos"
db "$ROMPER"
echo "   /zapatillas ahora responde: HTTP $(curl -s -o /dev/null -w '%{http_code}' http://localhost/zapatillas || true)"

echo ">> RECUPERACIÓN (cronómetro en marcha)"
T0=$(date +%s%N)
db "$CREAR"
gunzip -c "$SQL" | docker compose exec -T db sh -c "$CARGAR" 2>/dev/null
if [ -n "$FOTOS" ]; then
  docker compose exec -T --index 1 app sh -c 'tar xzf - -C /data/uploads' < "$FOTOS"
fi
CODIGO=000
for i in $(seq 1 60); do
  CODIGO=$(curl -s -o /dev/null -w '%{http_code}' http://localhost/zapatillas || true)
  [ "$CODIGO" = "200" ] && break
  sleep 1
done
T1=$(date +%s%N)
echo "   /zapatillas responde: HTTP $CODIGO"
echo "Zapatillas tras restaurar: $(db "$CUENTA")"
echo "RTO medido: $(( (T1 - T0) / 1000000 )) ms"
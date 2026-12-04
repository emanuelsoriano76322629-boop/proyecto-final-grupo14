#!/usr/bin/env bash
# Carga zapatillas de ejemplo (con sus fotos de stepmatch/db/fotos-demo) usando la propia web:
# registra a dos usuarios demo y publica 8 zapatillas por el formulario (así las fotos pasan por la app
# y quedan en el volumen "uploads" compartido). Se puede ejecutar varias veces (el registro repetido se ignora).
# Uso: bash scripts/cargar_demo.sh [URL]      (por defecto http://localhost)
# Para borrar luego estos datos: stepmatch/db/eliminar_datos_demo.sql
set -u
URL="${1:-http://localhost}"
cd "$(dirname "$0")/.."
FOTOS=stepmatch/db/fotos-demo
JAR=$(mktemp)
trap 'rm -f "$JAR"' EXIT

csrf() { grep -o 'name="_csrf"[^>]*' | head -1 | sed 's/.*value="//;s/".*//'; }

registrar() { # nombre correo
  local t; t=$(curl -s -c "$JAR" -b "$JAR" "$URL/registro" | csrf)
  curl -s -o /dev/null -c "$JAR" -b "$JAR" --data-urlencode "_csrf=$t" --data-urlencode "nombre=$1" \
    --data-urlencode "correo=$2" --data-urlencode "contrasena=Demo1234!" --data-urlencode "confirmacion=Demo1234!" "$URL/registro"
}

entrar() { # correo
  : > "$JAR"
  local t; t=$(curl -s -c "$JAR" -b "$JAR" "$URL/login" | csrf)
  curl -s -o /dev/null -c "$JAR" -b "$JAR" --data-urlencode "_csrf=$t" --data-urlencode "username=$1" \
    --data-urlencode "password=Demo1234!" "$URL/login"
}

publicar() { # marca modelo talla pie precio foto descripcion
  local t; t=$(curl -s -c "$JAR" -b "$JAR" "$URL/zapatillas/nueva" | csrf)
  local codigo
  codigo=$(curl -s -o /dev/null -w '%{http_code}' -c "$JAR" -b "$JAR" -F "_csrf=$t" -F "marca=$1" -F "modelo=$2" \
    -F "talla=$3" -F "pie=$4" -F "precio=$5" -F "descripcion=$7" -F "imagen=@$FOTOS/$6;type=image/jpeg" "$URL/zapatillas/guardar")
  echo "  $1 $2 (talla $3, pie $4) -> HTTP $codigo"
}

echo "Registrando usuarios demo (clave: Demo1234!)"
registrar "Ana Torres" ana@stepmatch.pe
registrar "Luis Ramos" luis@stepmatch.pe

echo "Publicando como ana@stepmatch.pe"
entrar ana@stepmatch.pe
publicar Nike "Air Max 270" 42 DERECHO 280 nike-air-max-270.jpg "Poco uso, perdí el izquierdo."
publicar Adidas "Ultraboost 22" 41 IZQUIERDO 320 adidas-ultraboost-22.jpg "Como nueva."
publicar Puma "RS-X Bold" 40 DERECHO 190 puma-rs-x-bold.jpg "Edición urbana."
publicar "New Balance" "574 Classic" 43 IZQUIERDO 210 new-balance-574-classic.jpg "Clásica, buen estado."

echo "Publicando como luis@stepmatch.pe"
entrar luis@stepmatch.pe
publicar Nike "React Infinity Run" 42 IZQUIERDO 260 nike-react-infinity-run.jpg "Pie izquierdo, ideal para tu par."
publicar Reebok "Classic Leather" 41 DERECHO 150 reebok-classic-leather.jpg "Cuero blanco."
publicar Asics "Gel-Nimbus 25" 40 IZQUIERDO 340 asics-gel-nimbus-25.jpg "Running, amortiguación máxima."
publicar "New Balance" "990v5" 43 DERECHO 450 new-balance-990v5.jpg "Hecha en USA."
echo "Listo: abre $URL/zapatillas"
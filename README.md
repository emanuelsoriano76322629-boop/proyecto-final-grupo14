# StepMatch en la nube — Proyecto Final Servicios Cloud (Grupo 14)

**StepMatch** es una plataforma web para comprar, vender e intercambiar zapatillas *sueltas* (una por pie). Está hecha con Spring Boot 3.5 (Java 17), Thymeleaf, Spring Security + JWT y MySQL 8. Este repositorio la empaqueta como un servicio cloud con balanceo, sesiones compartidas, respaldos automáticos, monitoreo y alertas, todo con Docker Compose.

## Arquitectura

```
Internet -> Nginx :80 (balanceador) -> app x2 (Spring Boot, :8080 interno) -> MySQL 8
                                           |-> Redis (sesiones compartidas)
                                           |-> volumen "uploads" (fotos compartidas)
backup  : cada 60 s mysqldump + tar de fotos -> ./backups (últimos 30 de cada uno)
monitoreo: Prometheus :9090 + Grafana :3000 + node-exporter (CPU/RAM/disco) + Alloy -> Loki (logs)
```

**En producción (Azure):** http://stepmatch-grupo14.chilecentral.cloudapp.azure.com · diagramas en [`docs/`](docs/) (lógico y físico).

- **Redes**: `publica` (Nginx), `privada` (interna: app, MySQL, Redis, backup; sin salida al exterior) y `monitoreo`.
- **Sesiones**: con el perfil `cloud` Spring Session guarda la sesión en Redis, así cualquier réplica atiende al usuario. Sin ese perfil (tests, `mvnw spring-boot:run`) no se necesita Redis.
- **Fotos**: volumen `uploads` montado en `/data/uploads` de todas las réplicas.
- **Réplica visible**: cada respuesta lleva el encabezado `X-Replica` y el pie de página muestra "Atendido por la réplica: ...".
- Actuator (`/actuator/prometheus`) no se publica por Nginx (404); Prometheus lo lee por la red `monitoreo`.
- Los 212 tests de la app (H2) se ejecutan con `cd stepmatch && ./mvnw test`.

## Cómo levantar

Requisitos: Docker Desktop (Windows) o Docker Engine + Compose (Linux).

```bash
cp .env.example .env        # opcional: sin .env se usan valores por defecto de demo
docker compose up -d --build
docker compose ps           # app x2 deben quedar "healthy" (~1 min)
```

| Servicio | URL |
|---|---|
| App (vía Nginx) | http://localhost |
| Grafana (admin / `GRAFANA_PASSWORD`, por defecto `admin12345`) | http://localhost:3000 |
| Prometheus (usuario `admin` / `PROMETHEUS_PASSWORD`, por defecto `admin12345`) | http://localhost:9090 |

Los logs de todos los contenedores (Alloy -> Loki, 7 días) se ven en Grafana: tablero "StepMatch - Servicios Cloud", fila **Logs**, o Explore -> Loki (`{service="app"}`).

Al primer arranque MySQL crea las tablas con `stepmatch/db/schema.sql`. Las fotos y la base viven en volúmenes (`uploads`, `mysqldata`); `docker compose down` los conserva, `down -v` los borra.

### Primer usuario ADMIN

Regístrate en http://localhost/registro y luego:

```bash
docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" -e "UPDATE usuario SET rol=\"ADMIN\" WHERE correo=\"tu-correo@ejemplo.com\""'
```

(En Git Bash de Windows anteponer `MSYS_NO_PATHCONV=1`.)

### Datos de ejemplo (opcional)

```bash
bash scripts/cargar_demo.sh      # 2 usuarios (clave Demo1234!) y 8 zapatillas con foto
```

Se pueden borrar después con `stepmatch/db/eliminar_datos_demo.sql`.

## Demos

1. **Balanceo**: `for i in 1 2 3 4 5 6; do curl -sI http://localhost/ | grep -i x-replica; done` -> alterna entre 2 réplicas.
2. **Escalado**: `docker compose up -d --scale app=4 --no-recreate` (cada réplica tiene 0.5 CPU, así que 4 réplicas dan más capacidad); volver con `--scale app=2`.
3. **Carga (k6)**: `docker compose --profile carga run --rm k6` (10 min: sube a 40 usuarios, 4 min de pico para escalar a 4 réplicas, y baja; SLO p95 < 1 s y errores < 2 %). Corrida corta: `docker compose --profile carga run --rm k6 run --duration 30s --vus 10 /scripts/carga.js`. Mira Grafana mientras corre.
4. **Falla de una réplica**: `bash scripts/demo_falla.sh` (o `.\scripts\demo_falla.ps1`). Se "cae" una réplica con `kill 1`, las peticiones siguen en 200 y Docker la reinicia (`RestartCount`). No usar `docker kill`: Docker no reinicia lo que se detiene a mano.
5. **Restauración (DRP)**: `bash scripts/restaurar.sh` (o `.\scripts\restaurar.ps1`). Toma el último respaldo, borra la base, restaura BD y fotos y mide el RTO. RPO objetivo = 1 min.
6. **Alertas** (Prometheus -> Alerts): CPUAlta, MemoriaAlta, LatenciaP95Alta, ErroresAltos, ReplicaCaida, DiscoBajo.

## Despliegue en Azure (VM Ubuntu) — modelo IaaS

Desplegado en **Azure for Students**, región **Chile Central** (`chilecentral`), grupo de recursos `rg-grupo14`:

| Recurso | Valor |
|---|---|
| VM | `vm-grupo14` · Standard_B2s_v2 (2 vCPU, 8 GiB) · Ubuntu 24.04 LTS · disco 30 GB Standard HDD |
| IP pública / DNS | estática · `stepmatch-grupo14.chilecentral.cloudapp.azure.com` |
| Firewall (NSG) | 80 abierto a Internet; 22, 3000 y 9090 abiertos pero protegidos: SSH solo con llave, Grafana y Prometheus con usuario y contraseña |
| Software | Docker Engine 29 + Compose 2.40 (paquetes de Ubuntu) |

Creación (Azure Cloud Shell):

```bash
az group create -n rg-grupo14 -l chilecentral
az vm create -g rg-grupo14 -n vm-grupo14 -l chilecentral --image Ubuntu2404 --size Standard_B2s_v2 \
  --admin-username azureuser --ssh-key-values "<llave-publica>" --public-ip-sku Standard \
  --os-disk-size-gb 30 --storage-sku Standard_LRS --nsg-rule NONE
az network nsg rule create -g rg-grupo14 --nsg-name vm-grupo14NSG -n web-publica --priority 100 \
  --protocol Tcp --destination-port-ranges 80 --access Allow
az network nsg rule create -g rg-grupo14 --nsg-name vm-grupo14NSG -n admin-solo-mi-ip --priority 110 \
  --protocol Tcp --source-address-prefixes '*' --destination-port-ranges 22 3000 9090 --access Allow
# (al inicio se limitó a <IP-admin>/32, pero la IP cambia con cada red; la protección quedó en la llave y las contraseñas)
az network public-ip update -g rg-grupo14 -n vm-grupo14PublicIP --dns-name stepmatch-grupo14
```

En la VM (por SSH):

```bash
sudo apt-get install -y docker.io docker-compose-v2 docker-buildx && sudo usermod -aG docker $USER
git clone <url-del-repositorio> grupo14 && cd grupo14
cp .env.example .env && nano .env      # claves aleatorias: openssl rand -hex 16 / openssl rand -base64 48
docker compose up -d --build
bash scripts/cargar_demo.sh            # opcional: datos de ejemplo
```

Costos: la VM se **detiene (desasigna)** desde el portal cuando no se usa (el apagado automático de Azure no está disponible en Chile Central). La IP es estática y se conserva.

### Resultados medidos en Azure

| Prueba | Resultado |
|---|---|
| Carga k6 desde Lima (10 min, hasta 40 usuarios) | 39 932 peticiones, 0 % errores, p95 367 ms (incluye la red) |
| Escalado 2 -> 4 réplicas en el pico | Peticiones por réplica de ~48/s a ~24/s, sin errores |
| Caída de una réplica (`demo_falla.sh`) | 20/20 peticiones con HTTP 200; la réplica volvió sola en ~52 s |
| Borrado y restauración de la BD (`restaurar.sh`) | RTO 4,0 s (objetivo 5 min); RPO <= 1 min |

## Estructura

```
stepmatch/     app Spring Boot (+ Dockerfile, db/schema.sql, db/fotos-demo)
nginx/ prometheus/ grafana/ carga/ scripts/ backups/ docs/
_tienda_anterior/   versión anterior del proyecto (Flask + PostgreSQL), apartada y fuera de git
```
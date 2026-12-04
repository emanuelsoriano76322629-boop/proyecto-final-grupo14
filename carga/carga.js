// Prueba de elasticidad: sube la carga por etapas y la vuelve a bajar.
// Ejecutar: docker compose --profile carga run --rm k6
// Corrida corta de validación: docker compose --profile carga run --rm k6 run --duration 30s --vus 5 /scripts/carga.js
import http from 'k6/http';
import { check, sleep } from 'k6';

const destino = __ENV.DESTINO || 'http://nginx';

export const options = {
  stages: [
    { duration: '1m', target: 5 },    // carga base
    { duration: '3m', target: 40 },   // pico: debe subir la CPU
    { duration: '4m', target: 40 },   // sostenido: aquí se escala a 4 réplicas (arrancan en ~1-2 min)
    { duration: '2m', target: 5 },    // descenso
  ],
  thresholds: {
    http_req_duration: ['p(95)<1000'],  // SLO de clase
    http_req_failed: ['rate<0.02'],     // errores < 2 %
  },
};

// Páginas públicas que renderizan Thymeleaf y consultan MySQL
const tallas = ['38', '40', '41', '42', '43', '44'];
const pies = ['DERECHO', 'IZQUIERDO'];

export default function () {
  const talla = tallas[Math.floor(Math.random() * tallas.length)];
  const pie = pies[Math.floor(Math.random() * pies.length)];
  const rutas = ['/', '/zapatillas', `/zapatillas/buscar?talla=${talla}&pie=${pie}`];
  const r = http.get(destino + rutas[Math.floor(Math.random() * rutas.length)]);
  check(r, { 'status 200': (x) => x.status === 200 });
  sleep(0.2);
}
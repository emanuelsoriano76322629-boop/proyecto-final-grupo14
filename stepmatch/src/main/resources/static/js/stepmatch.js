/* =========================================================================
   StepMatch — Interacciones de interfaz (Bootstrap 5.3 + JavaScript)
   ========================================================================= */
(function () {
  'use strict';

  // Thymeleaf elimina el atributo xmlns:th al renderizar. Si sigue presente,
  // la página se está abriendo como prototipo estático (sin Spring Boot) y
  // simulamos en el navegador lo que haría el servidor.
  const DEMO = document.documentElement.hasAttribute('xmlns:th');

  const DESCUENTO_ESPERA = 0.15; // 15 % de descuento por espera de par
  const $  = (sel, ctx = document) => ctx.querySelector(sel);
  const $$ = (sel, ctx = document) => Array.from(ctx.querySelectorAll(sel));
  const soles = (n) => 'S/ ' + Number(n || 0).toFixed(2);
  const talla = (n) => Number(n).toFixed(1);
  // Precio de espera: el servidor lo envía en data-espera (Zapatilla.getPrecioEspera); si falta, se calcula
  const precioEspera = (d) => (d.espera ? Number(d.espera) : Number(d.precio) * (1 - DESCUENTO_ESPERA));
  const opuesto = (pie) => (pie === 'DERECHO' ? 'IZQUIERDO' : 'DERECHO');
  const nombrePie = (pie) => (pie === 'DERECHO' ? 'Derecho' : 'Izquierdo');

  /* ---------- Toast de notificación ---------- */
  function toast(mensaje, tipo = 'success') {
    let zona = $('#smToasts');
    if (!zona) {
      zona = document.createElement('div');
      zona.id = 'smToasts';
      zona.className = 'toast-container position-fixed bottom-0 end-0 p-3';
      document.body.appendChild(zona);
    }
    const icono = tipo === 'success' ? 'bi-check-circle-fill' : 'bi-info-circle-fill';
    const el = document.createElement('div');
    el.className = 'toast align-items-center border-0 shadow';
    el.setAttribute('role', 'status');
    el.innerHTML =
      '<div class="d-flex"><div class="toast-body d-flex gap-2 align-items-center fw-semibold">' +
      '<i class="bi ' + icono + ' text-success fs-5"></i><span></span></div>' +
      '<button type="button" class="btn-close me-2 m-auto" data-bs-dismiss="toast" aria-label="Cerrar"></button></div>';
    $('span', el).textContent = mensaje;
    zona.appendChild(el);
    el.addEventListener('hidden.bs.toast', () => el.remove());
    new bootstrap.Toast(el, { delay: 4000 }).show();
  }

  /* ---------- Validación de formularios (Bootstrap) ---------- */
  $$('form.needs-validation').forEach((form) => {
    form.addEventListener('submit', (e) => {
      if (!form.checkValidity()) {
        e.preventDefault();
        e.stopImmediatePropagation();
        const alerta = $('[data-form-alert]', form);
        if (alerta) alerta.hidden = false;
        const primero = $(':invalid', form);
        if (primero) primero.focus();
      }
      form.classList.add('was-validated');
    });
  });

  /* ---------- Selector de talla (− / +) ---------- */
  $$('[data-step]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const input = $(btn.dataset.target);
      const paso = Number(input.step) || 0.5;
      const actual = Number(input.value) || Number(input.dataset.default) || 40;
      const valor = Math.min(Number(input.max), Math.max(Number(input.min), actual + paso * Number(btn.dataset.step)));
      input.value = talla(valor);
      input.dispatchEvent(new Event('input', { bubbles: true }));
    });
  });

  /* ---------- Explicación de pie opuesto ---------- */
  function actualizarFlujo() {
    const flujo = $('[data-pie-flow]');
    if (!flujo) return;
    const pie = ($('input[name="pie"]:checked') || {}).value || 'DERECHO';
    const t = $('#talla') && $('#talla').value ? talla($('#talla').value) : '—';
    $('[data-flow-tienes]', flujo).textContent = nombrePie(pie) + ' · ' + t;
    $('[data-flow-buscamos]', flujo).textContent = nombrePie(opuesto(pie)) + ' · ' + t;
  }
  $$('input[name="pie"], #talla').forEach((el) => el.addEventListener('input', actualizarFlujo));
  $$('input[name="pie"]').forEach((el) => el.addEventListener('change', actualizarFlujo));
  actualizarFlujo();

  /* =======================================================================
     LISTADO (/zapatillas)
     ======================================================================= */
  const tabla = $('#tablaZapatillas');
  if (tabla) {
    const filas = () => $$('tbody tr[data-marca]', tabla);
    const fTexto = $('#fTexto'), fTalla = $('#fTalla'), fPie = $('#fPie'), fEstado = $('#fEstado');

    function filtrar() {
      const q = fTexto.value.trim().toLowerCase();
      let visibles = 0;
      filas().forEach((tr) => {
        const ok =
          (!q || tr.dataset.marca.toLowerCase().includes(q)) &&
          (!fTalla.value || talla(tr.dataset.talla) === talla(fTalla.value)) &&
          (!fPie.value || tr.dataset.pie === fPie.value) &&
          (!fEstado.value || tr.dataset.estado === fEstado.value);
        tr.hidden = !ok;
        if (ok) visibles++;
      });
      $('#contador').textContent = visibles;
      $('#sinResultados').hidden = visibles > 0;
      $('#wrapTabla').hidden = visibles === 0;
    }
    [fTexto, fTalla, fPie, fEstado].forEach((el) => el.addEventListener('input', filtrar));
    $('#limpiarFiltros').addEventListener('click', () => {
      fTexto.value = ''; fTalla.value = ''; fPie.value = ''; fEstado.value = '';
      filtrar();
    });
    $('#filtros').addEventListener('submit', (e) => { e.preventDefault(); filtrar(); });

    // Modal de detalle
    $('#modalDetalle').addEventListener('show.bs.modal', (e) => {
      const d = e.relatedTarget.closest('tr').dataset;
      const m = e.target;
      $('[data-d="titulo"]', m).textContent = d.marca;
      $('[data-d="talla"]', m).textContent = 'Talla ' + talla(d.talla);
      $('[data-d="pie"]', m).textContent = nombrePie(d.pie);
      $('[data-d="pie"]', m).className = 'sm-badge ' + (d.pie === 'DERECHO' ? 'is-right' : 'is-left');
      $('[data-d="precio"]', m).textContent = soles(d.precio);
      $('[data-d="espera"]', m).textContent = soles(precioEspera(d));
      $('[data-d="descripcion"]', m).textContent = d.descripcion || 'Sin descripción.';
      $('[data-d="fecha"]', m).textContent = d.fecha;
      $('[data-d="vendedor"]', m).textContent = d.vendedor || '';
      $('[data-d="vendedor-wrap"]', m).hidden = !d.vendedor;
      $('[data-d="media"]', m).className = 'sm-result-media rounded-4 ' + (d.pie === 'DERECHO' ? 'is-right' : 'is-left');
      const imagen = $('[data-d="image"]', m);
      imagen.hidden = !d.imagen;
      imagen.src = d.imagen || '';
      $('[data-d="shoe"]', m).hidden = Boolean(d.imagen);
      $('[data-d="shoe"]', m).setAttribute('class', 'sm-shoe' + (d.pie === 'IZQUIERDO' ? ' is-left' : ''));
      $('[data-d="buscar"]', m).href = d.buscarUrl;
    });

    // Modal de confirmación de eliminación
    const modalEliminar = $('#modalEliminar');
    let filaAEliminar = null;
    modalEliminar.addEventListener('show.bs.modal', (e) => {
      filaAEliminar = e.relatedTarget.closest('tr');
      const form = $('form', modalEliminar);
      $('[data-d="nombre"]', modalEliminar).textContent = filaAEliminar.dataset.marca;
      form.action = form.dataset.base + filaAEliminar.dataset.id;
    });
    $('form', modalEliminar).addEventListener('submit', (e) => {
      if (!DEMO) return;
      e.preventDefault();
      const nombre = filaAEliminar.dataset.marca;
      filaAEliminar.remove();
      bootstrap.Modal.getInstance(modalEliminar).hide();
      filtrar();
      toast('Se eliminó la publicación «' + nombre + '».');
    });
  }

  /* =======================================================================
     BUSCAR PAR (/zapatillas/buscar)
     ======================================================================= */
  const formBuscar = $('#formBuscar');
  if (formBuscar) {
    const grid = $('#gridResultados');
    const tarjetas = () => $$('[data-resultado]', grid);

    function pintarResumen(t, pieBuscado, n) {
      $('[data-r="talla"]').textContent = talla(t);
      $('[data-r="pie"]').textContent = nombrePie(pieBuscado);
      $('[data-r="pie"]').className = 'sm-badge ' + (pieBuscado === 'DERECHO' ? 'is-right' : 'is-left');
      $('[data-r="total"]').textContent = n;
      $$('[data-r="pie-vacio"]').forEach((el) => (el.textContent = nombrePie(pieBuscado).toLowerCase()));
      $$('[data-r="talla-vacio"]').forEach((el) => (el.textContent = talla(t)));
    }

    // En el prototipo, la búsqueda se resuelve en el navegador con la misma
    // regla que buscarParCompatible(): misma talla, pie contrario, DISPONIBLE.
    formBuscar.addEventListener('submit', (e) => {
      if (!DEMO || !formBuscar.checkValidity()) return;
      e.preventDefault();
      const t = talla($('#talla').value);
      const pieBuscado = opuesto($('input[name="pie"]:checked').value);
      let n = 0;
      tarjetas().forEach((card) => {
        const ok = talla(card.dataset.talla) === t && card.dataset.pie === pieBuscado && card.dataset.estado === 'DISPONIBLE';
        card.hidden = !ok;
        if (ok) n++;
      });
      pintarResumen(t, pieBuscado, n);
      $('#bloqueResultados').hidden = n === 0;
      $('#bloqueVacio').hidden = n > 0;
      if (window.innerWidth < 992) $('#resultados').scrollIntoView({ behavior: 'smooth' });
    });

    // Llegada desde «Buscar su par» del catálogo: buscar.html?talla=40.5&pie=DERECHO
    const params = new URLSearchParams(location.search);
    if (DEMO && params.has('talla') && params.has('pie')) {
      $('#talla').value = talla(params.get('talla'));
      const radio = $('input[name="pie"][value="' + params.get('pie') + '"]');
      if (radio) radio.checked = true;
      actualizarFlujo();
      formBuscar.requestSubmit();
    }

    // Orden de resultados (el bloque solo existe cuando el servidor devolvió resultados)
    const orden = $('#orden');
    if (orden && grid) {
      const ordenar = () => tarjetas()
        .sort((a, b) => orden.value === 'precio'
          ? Number(a.dataset.precio) - Number(b.dataset.precio)
          : (b.dataset.fecha || '').localeCompare(a.dataset.fecha || ''))
        .forEach((card) => grid.appendChild(card));
      orden.addEventListener('change', ordenar);
      ordenar();
    }

    // Modal: elegir modalidad de adquisición (CU-04)
    const modal = $('#modalModalidad');
    function actualizarTotal() {
      const precio = Number(modal.dataset.precio);
      const espera = Number(modal.dataset.espera);
      const modo = $('input[name="modalidad"]:checked', modal).value;
      const hoy = modo === 'ESPERA' ? espera : precio;
      $('[data-m="hoy"]', modal).textContent = soles(hoy);
      $('[data-m="nota"]', modal).textContent = {
        INMEDIATA: 'Pagas el precio estándar y la zapatilla se reserva para ti.',
        ESPERA:    'Tu pedido queda EN ESPERA hasta que alguien necesite el pie opuesto.',
        GARANTIA:  'Si en 4 días no hay match, se te devuelve la diferencia: ' + soles(precio - espera) + '.'
      }[modo];
    }
    modal.addEventListener('show.bs.modal', (e) => {
      const d = e.relatedTarget.closest('[data-resultado]').dataset;
      const precio = Number(d.precio);
      const espera = precioEspera(d);
      modal.dataset.precio = precio;
      modal.dataset.espera = espera;
      $('[name="zapatillaId"]', modal).value = d.id;
      $('[data-m="nombre"]', modal).textContent = d.nombre;
      $('[data-m="detalle"]', modal).textContent = 'Talla ' + talla(d.talla) + ' · Pie ' + nombrePie(d.pie).toLowerCase();
      $$('[data-m="precio"]', modal).forEach((el) => (el.textContent = soles(precio)));
      $$('[data-m="espera"]', modal).forEach((el) => (el.textContent = soles(espera)));
      $('#modoInmediata').checked = true;
      actualizarTotal();
    });
    $$('input[name="modalidad"]', modal).forEach((r) => r.addEventListener('change', actualizarTotal));
    $('form', modal).addEventListener('submit', (e) => {
      if (!DEMO) return;
      e.preventDefault();
      bootstrap.Modal.getInstance(modal).hide();
      const modo = $('input[name="modalidad"]:checked', modal).nextElementSibling.querySelector('strong').textContent;
      toast('¡Listo! Elegiste «' + modo + '» para ' + $('[data-m="nombre"]', modal).textContent + '.');
    });
  }

  /* =======================================================================
     NUEVA PUBLICACIÓN (/zapatillas/nueva) — vista previa en vivo
     ======================================================================= */
  const formNueva = $('#formZapatilla');
  if (formNueva) {
    const v = (id) => ($('#' + id) ? $('#' + id).value.trim() : '');
    const archivoImagen = $('#imagen', formNueva);
    const imagenVista = $('[data-p="image"]');
    const zapatoVista = $('[data-p="shoe"]');
    const nombreImagen = $('#nombreImagen', formNueva);
    const imagenGuardada = imagenVista.getAttribute('src');
    let urlTemporal = null;
    function actualizarImagen() {
      if (urlTemporal) URL.revokeObjectURL(urlTemporal);
      const archivo = archivoImagen.files && archivoImagen.files[0];
      if (archivo) {
        urlTemporal = URL.createObjectURL(archivo);
        imagenVista.src = urlTemporal;
        imagenVista.hidden = false;
        zapatoVista.hidden = true;
        nombreImagen.textContent = archivo.name;
      } else {
        imagenVista.src = imagenGuardada || '';
        imagenVista.hidden = !imagenGuardada;
        zapatoVista.hidden = Boolean(imagenGuardada);
        nombreImagen.textContent = 'Ningún archivo seleccionado';
      }
    }
    function previsualizar() {
      const pie = ($('input[name="pie"]:checked', formNueva) || {}).value;
      const precio = Number(v('precio'));
      $('[data-p="marca"]').textContent = v('marca') || 'Marca';
      $('[data-p="modelo"]').textContent = v('modelo') || 'Modelo de la zapatilla';
      $('[data-p="talla"]').textContent = 'Talla ' + (v('talla') ? talla(v('talla')) : '—');
      $('[data-p="pie"]').textContent = pie ? nombrePie(pie) : 'Pie —';
      $('[data-p="pie"]').className = 'sm-badge ' + (pie === 'IZQUIERDO' ? 'is-left' : pie ? 'is-right' : '');
      $('[data-p="media"]').className = 'sm-result-media ' + (pie === 'IZQUIERDO' ? 'is-left' : 'is-right');
      $('[data-p="shoe"]').setAttribute('class', 'sm-shoe' + (pie === 'IZQUIERDO' ? ' is-left' : ''));
      $('[data-p="descripcion"]').textContent = v('descripcion') || 'Cuenta el estado, el uso y cualquier detalle que ayude a decidir.';
      $('[data-p="precio"]').textContent = precio > 0 ? soles(precio) : 'S/ —';
      $('[data-p="espera"]').textContent = precio > 0 ? soles(precio * (1 - DESCUENTO_ESPERA)) + ' si espera su par' : '';
      $('#ayudaPrecio').textContent = precio > 0
        ? 'Con la modalidad de espera, el comprador pagaría ' + soles(precio * (1 - DESCUENTO_ESPERA)) + '.'
        : 'Es el precio de compra inmediata. La espera aplica 15 % de descuento.';
      $('#contadorDescripcion').textContent = v('descripcion').length;
    }
    formNueva.addEventListener('input', previsualizar);
    formNueva.addEventListener('change', previsualizar);
    archivoImagen.addEventListener('change', actualizarImagen);
    previsualizar();

    formNueva.addEventListener('submit', (e) => {
      if (!DEMO || !formNueva.checkValidity()) return;
      e.preventDefault();
      location.href = 'lista.html?publicado=1';
    });
  }

  /* =======================================================================
     REGISTRO — fuerza y confirmación de contraseña
     ======================================================================= */
  const clave = $('#contrasena');
  const confirmacion = $('#confirmacion');
  if (clave && confirmacion) {
    const barra = $('#fuerza > span');
    const texto = $('#fuerzaTexto');
    function evaluar() {
      const c = clave.value;
      const puntos = [c.length >= 8, /[A-Z]/.test(c), /[0-9]/.test(c), /[^A-Za-z0-9]/.test(c)].filter(Boolean).length;
      const niveles = [
        ['0%', '#E9E5DF', 'Usa al menos 8 caracteres.'],
        ['25%', '#E5483D', 'Débil'],
        ['50%', '#F5A524', 'Aceptable'],
        ['75%', '#12A58A', 'Buena'],
        ['100%', '#0B7D68', 'Excelente']
      ];
      const [ancho, color, etiqueta] = niveles[c ? puntos : 0];
      barra.style.width = ancho;
      barra.style.backgroundColor = color;
      texto.textContent = etiqueta;
      confirmacion.setCustomValidity(confirmacion.value && confirmacion.value !== c ? 'no-coincide' : '');
    }
    clave.addEventListener('input', evaluar);
    confirmacion.addEventListener('input', evaluar);
  }

  // Mostrar / ocultar contraseña
  $$('[data-toggle-pass]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const input = $(btn.dataset.togglePass);
      const visible = input.type === 'text';
      input.type = visible ? 'password' : 'text';
      btn.innerHTML = visible ? '<i class="bi bi-eye"></i>' : '<i class="bi bi-eye-slash"></i>';
      btn.setAttribute('aria-label', visible ? 'Mostrar contraseña' : 'Ocultar contraseña');
    });
  });

  // Alertas que en Spring dependen de un parámetro (?registrado, ?error…)
  if (DEMO) {
    const qs = new URLSearchParams(location.search);
    $$('[data-demo-param]').forEach((el) => { if (qs.has(el.dataset.demoParam)) el.hidden = false; });
  }

  // Formularios de autenticación en modo prototipo
  $$('form[data-demo-redirect]').forEach((form) => {
    form.addEventListener('submit', (e) => {
      if (!DEMO || !form.checkValidity()) return;
      e.preventDefault();
      location.href = form.dataset.demoRedirect;
    });
  });
})();

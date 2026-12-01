/*
 * Formulario de atención (maestro-detalle): agregar y quitar filas de tratamientos y ver el total al momento.
 * Es solo ayuda visual: el servidor vuelve a validar todo y calcula el total que se guarda (RN07).
 * Sin JavaScript el formulario igual funciona con las filas que trae.
 */
(function () {
    'use strict';

    var tabla = document.getElementById('detalle');
    if (!tabla) {
        return;
    }
    var cuerpo = tabla.tBodies[0];
    var total = document.getElementById('total');
    var aviso = document.getElementById('aviso-filas');
    var agregar = document.getElementById('agregar-fila');
    var soles = new Intl.NumberFormat('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

    /** Precio en céntimos del tratamiento elegido en la fila (enteros: sin errores de redondeo). */
    function centimos(fila) {
        var opcion = fila.querySelector('select').selectedOptions[0];
        return opcion && opcion.dataset.precio ? Math.round(parseFloat(opcion.dataset.precio) * 100) : 0;
    }

    function cantidad(fila) {
        var n = parseInt(fila.querySelector('input[name="cantidad"]').value, 10);
        return n >= 1 && n <= 32 ? n : 0;
    }

    function recalcular() {
        var suma = 0;
        Array.prototype.forEach.call(cuerpo.rows, function (fila) {
            var elegido = fila.querySelector('select').value !== '';
            var subtotal = centimos(fila) * cantidad(fila);
            suma += subtotal;
            fila.querySelector('[data-subtotal]').textContent = elegido ? 'S/ ' + soles.format(subtotal / 100) : '—';
        });
        total.textContent = 'S/ ' + soles.format(suma / 100);
        // Para el formulario del plan: plan.js muestra cuánto sale cada cuota
        tabla.dataset.centimos = String(suma);
        tabla.dispatchEvent(new CustomEvent('totalcambio'));
    }

    function limpiar(fila) {
        fila.querySelector('select').value = '';
        fila.querySelector('input[name="cantidad"]').value = '1';
    }

    function avisar(texto) {
        aviso.textContent = texto;
    }

    // Agregar: copia la primera fila (con la misma lista de tratamientos), la deja vacía y lleva el foco a ella
    agregar.hidden = false;
    agregar.addEventListener('click', function () {
        var nueva = cuerpo.rows[0].cloneNode(true);
        limpiar(nueva);
        cuerpo.appendChild(nueva);
        recalcular();
        nueva.querySelector('select').focus();
        avisar('Fila agregada. Hay ' + cuerpo.rows.length + ' filas.');
    });

    // Quitar: si es la única fila, solo se vacía; si no, se borra y el foco pasa a la fila vecina
    cuerpo.addEventListener('click', function (evento) {
        var boton = evento.target.closest('[data-quitar]');
        if (!boton) {
            return;
        }
        var fila = boton.closest('tr');
        if (cuerpo.rows.length === 1) {
            limpiar(fila);
            fila.querySelector('select').focus();
        } else {
            var vecina = fila.nextElementSibling || fila.previousElementSibling;
            fila.remove();
            vecina.querySelector('select').focus();
        }
        recalcular();
        avisar('Fila quitada. Hay ' + cuerpo.rows.length + (cuerpo.rows.length === 1 ? ' fila.' : ' filas.'));
    });

    cuerpo.addEventListener('change', recalcular);
    cuerpo.addEventListener('input', recalcular);
    recalcular();
})();

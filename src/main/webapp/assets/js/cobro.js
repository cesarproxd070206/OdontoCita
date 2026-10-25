/*
 * Formulario de cobro: muestra el n.º de operación solo para Yape/Plin o tarjeta y, en efectivo,
 * calcula el vuelto. Es solo ayuda: el servidor vuelve a validar todo (RN08).
 */
(function () {
    'use strict';

    var form = document.getElementById('formCobro');
    if (!form) {
        return;
    }
    var grupoReferencia = document.getElementById('grupo-referencia');
    var referencia = document.getElementById('referencia');
    var grupoVuelto = document.getElementById('grupo-vuelto');
    var recibido = document.getElementById('recibido');
    var vuelto = document.getElementById('vuelto');
    var total = Math.round(parseFloat(document.getElementById('total-cobro').dataset.total) * 100);
    var soles = new Intl.NumberFormat('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

    function metodoElegido() {
        var marcado = form.querySelector('input[name="metodo"]:checked');
        return marcado ? marcado : null;
    }

    function actualizar() {
        var marcado = metodoElegido();
        var conReferencia = marcado !== null && marcado.dataset.conReferencia === 'true';
        grupoReferencia.hidden = !conReferencia;
        referencia.required = conReferencia;
        grupoVuelto.hidden = marcado === null || conReferencia;
        calcularVuelto();
    }

    function calcularVuelto() {
        var recibe = Math.round(parseFloat(recibido.value) * 100);
        if (isNaN(recibe)) {
            vuelto.textContent = '';
        } else if (recibe < total) {
            vuelto.textContent = 'Faltan S/ ' + soles.format((total - recibe) / 100);
        } else {
            vuelto.textContent = 'Vuelto: S/ ' + soles.format((recibe - total) / 100);
        }
    }

    form.addEventListener('change', actualizar);
    recibido.addEventListener('input', calcularVuelto);
    actualizar();
})();

/*
 * Formulario del plan: muestra cuánto sale cada cuota mientras se arma el plan.
 * Usa el total que calcula atencion.js (en céntimos, sin errores de redondeo) y reparte igual que el servidor:
 * cuotas iguales redondeadas hacia abajo y la última con lo que falta. Es solo ayuda: el servidor calcula las cuotas.
 */
(function () {
    'use strict';

    var tabla = document.getElementById('detalle');
    var cuotas = document.getElementById('cuotas');
    var resumen = document.getElementById('resumen-cuotas');
    if (!tabla || !cuotas || !resumen) {
        return;
    }
    var soles = new Intl.NumberFormat('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

    function texto(centimos) {
        return 'S/ ' + soles.format(centimos / 100);
    }

    function actualizar() {
        var total = parseInt(tabla.dataset.centimos || '0', 10);
        var n = parseInt(cuotas.value, 10);
        if (!(n >= 1 && n <= 24) || total <= 0) {
            resumen.textContent = '';
            return;
        }
        var base = Math.floor(total / n);
        var ultima = total - base * (n - 1);
        if (n === 1) {
            resumen.textContent = 'Un solo pago de ' + texto(total) + '.';
        } else if (base === ultima) {
            resumen.textContent = n + ' cuotas de ' + texto(base) + '.';
        } else {
            resumen.textContent = (n - 1) + ' cuotas de ' + texto(base) + ' y una última de ' + texto(ultima) + '.';
        }
    }

    tabla.addEventListener('totalcambio', actualizar);
    cuotas.addEventListener('input', actualizar);
    actualizar();
})();

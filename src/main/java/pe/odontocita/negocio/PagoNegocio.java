package pe.odontocita.negocio;

import jakarta.persistence.PersistenceException;
import java.math.BigDecimal;
import java.util.Map;
import pe.odontocita.dao.AtencionDAO;
import pe.odontocita.dao.PagoDAO;
import pe.odontocita.modelo.Atencion;
import pe.odontocita.modelo.EstadoPago;
import pe.odontocita.modelo.MetodoPago;
import pe.odontocita.modelo.Pago;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.reporte.ConstanciaPdf;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/**
 * RF12–RF13: cobro de una atención pendiente y su constancia.
 * Permisos (sección 4 del diseño): recepción cobra y emite la constancia; el admin solo consulta y descarga;
 * el odontólogo no entra al módulo (lo impide FiltroAcceso).
 */
public class PagoNegocio {

    /** La atención que se va a cobrar, con sus detalles, para mostrar el resumen antes de cobrar. */
    public Atencion paraCobrar(int idAtencion, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        Atencion atencion = Transaccion.resultado(em -> new AtencionDAO(em).buscarPorId(idAtencion));
        if (atencion == null) {
            throw new NegocioException("La atención no existe.");
        }
        if (!atencion.isPendiente()) {
            throw new PagoYaRegistradoException(idAtencion);
        }
        return atencion;
    }

    /**
     * T2: registra el pago y deja la atención PAGADA, todo en una transacción (si falla a la mitad, no queda
     * ni el pago ni el cambio de estado: prueba T10). Devuelve el pago.
     */
    public Pago cobrar(Formulario f, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        Map<String, String> errores = ReglasCobro.validar(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int idAtencion = Integer.parseInt(f.get("atencion"));
        MetodoPago metodo = ReglasCobro.metodo(f.get("metodo"));
        String referencia = ReglasCobro.referencia(metodo, f.get("referencia"));
        BigDecimal montoVisto = ReglasCobro.monto(f.get("monto"));
        try {
            return Transaccion.resultado(em -> {
                // La misma fila que bloquea la corrección del odontólogo: cobrar y corregir nunca van a la vez
                Atencion atencion = new AtencionDAO(em).bloquear(idAtencion);
                if (atencion == null) {
                    throw new NegocioException("La atención no existe.");
                }
                if (!atencion.isPendiente()) {
                    throw new PagoYaRegistradoException(idAtencion);  // RN13: el segundo intento no crea otro pago
                }
                if (!ReglasCobro.montoEsElTotal(montoVisto, atencion.getTotal())) {
                    throw new NegocioException("El total de la atención cambió mientras abrías el cobro (ahora es S/ "
                            + atencion.getTotal() + "). Revisa el detalle y vuelve a cobrar.");
                }
                Pago pago = new Pago();
                pago.setAtencion(atencion);
                pago.setMonto(atencion.getTotal());  // RN08: el importe íntegro, calculado por el sistema
                pago.setMetodo(metodo);
                pago.setReferencia(referencia);
                pago.setUsuario(em.getReference(Usuario.class, usuario.getIdUsuario()));
                new PagoDAO(em).registrar(pago);
                atencion.setEstadoPago(EstadoPago.PAGADA);
                return pago;
            });
        } catch (PersistenceException e) {
            // Respaldo del UNIQUE de la base: una atención, un pago (RN05)
            if (Transaccion.violaRestriccion(e, "uq_pago_atencion")) {
                throw new PagoYaRegistradoException(idAtencion);
            }
            throw e;
        }
    }

    /** El pago de una atención (para mostrarlo en su ficha), o null si no se cobró. Solo admin y recepción. */
    public Pago deAtencion(int idAtencion, UsuarioSesion usuario) {
        if (!puedeVerCobros(usuario)) {
            return null;
        }
        return Transaccion.resultado(em -> new PagoDAO(em).deAtencion(idAtencion));
    }

    /** RF13: la constancia en PDF de una atención ya cobrada. */
    public byte[] constancia(int idAtencion, UsuarioSesion usuario) {
        if (!puedeVerCobros(usuario)) {
            throw new AccesoDenegadoException();
        }
        // Primero se leen los datos y se suelta la conexión; el PDF se arma después (la primera vez Jasper
        // compila el diseño y tarda unos segundos: no hace falta tener la base ocupada mientras tanto)
        Atencion atencion = Transaccion.resultado(em -> new AtencionDAO(em).buscarPorId(idAtencion));
        if (atencion == null) {
            throw new NegocioException("La atención no existe.");
        }
        Pago pago = Transaccion.resultado(em -> new PagoDAO(em).deAtencion(idAtencion));
        if (pago == null) {
            throw new NegocioException("La atención todavía no se cobró: la constancia sale después del cobro.");
        }
        return ConstanciaPdf.generar(atencion, pago);
    }

    public boolean puedeCobrar(UsuarioSesion usuario) {
        return usuario.isRecepcion();
    }

    public boolean puedeVerCobros(UsuarioSesion usuario) {
        return usuario.isRecepcion() || usuario.isAdmin();
    }

    private void exigirRecepcion(UsuarioSesion usuario) {
        if (!puedeCobrar(usuario)) {
            throw new AccesoDenegadoException();
        }
    }
}

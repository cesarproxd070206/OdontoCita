package pe.odontocita.util;

import java.util.List;

/**
 * Una página de resultados: los elementos de esa página y los números para dibujar la paginación.
 * Las páginas se cuentan desde 1.
 */
public class Pagina<T> {

    private final List<T> elementos;
    private final int numero;
    private final int tamano;
    private final long total;

    public Pagina(List<T> elementos, int numero, int tamano, long total) {
        this.elementos = elementos;
        this.numero = numero;
        this.tamano = tamano;
        this.total = total;
    }

    /** Convierte el número de página pedido (puede venir mal en la URL) en uno válido. */
    public static int corregir(int numero, int tamano, long total) {
        int ultima = Math.max(1, (int) Math.ceil((double) total / tamano));
        return Math.min(Math.max(numero, 1), ultima);
    }

    /** Fila desde la que empieza la página (para setFirstResult). */
    public static int inicio(int numero, int tamano) {
        return (numero - 1) * tamano;
    }

    public List<T> getElementos() {
        return elementos;
    }

    public int getNumero() {
        return numero;
    }

    public long getTotal() {
        return total;
    }

    public int getTotalPaginas() {
        return Math.max(1, (int) Math.ceil((double) total / tamano));
    }

    public boolean isHayAnterior() {
        return numero > 1;
    }

    public boolean isHaySiguiente() {
        return numero < getTotalPaginas();
    }

    /** Para mostrar "Mostrando 11–20 de 25". */
    public long getDesde() {
        return total == 0 ? 0 : (long) (numero - 1) * tamano + 1;
    }

    public long getHasta() {
        return Math.min((long) numero * tamano, total);
    }
}

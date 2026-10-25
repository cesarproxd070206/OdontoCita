package pe.odontocita.util;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Paginación")
class PaginaTest {

    @ParameterizedTest(name = "página pedida {0} con {1} resultados -> página {2}")
    @CsvSource({
        "1, 25, 1",
        "3, 25, 3",
        "9, 25, 3",   // más allá de la última: se queda en la última
        "0, 25, 1",   // cero o negativa: primera
        "-4, 25, 1",
        "5, 0, 1"     // sin resultados: primera
    })
    void corregir_should_devolverPaginaValida(int pedida, long total, int esperada) {
        assertEquals(esperada, Pagina.corregir(pedida, 10, total));
    }

    @Test
    @DisplayName("25 pacientes de 10 en 10: la página 3 muestra del 21 al 25")
    void ultima_pagina_parcial() {
        Pagina<String> pagina = new Pagina<>(List.of("a", "b", "c", "d", "e"), 3, 10, 25);

        assertAll(
                () -> assertEquals(3, pagina.getTotalPaginas()),
                () -> assertEquals(21, pagina.getDesde()),
                () -> assertEquals(25, pagina.getHasta()),
                () -> assertTrue(pagina.isHayAnterior()),
                () -> assertFalse(pagina.isHaySiguiente()));
    }

    @Test
    @DisplayName("sin resultados muestra 0 de 0 y una sola página")
    void sin_resultados() {
        Pagina<String> pagina = new Pagina<>(List.of(), 1, 10, 0);

        assertAll(
                () -> assertEquals(1, pagina.getTotalPaginas()),
                () -> assertEquals(0, pagina.getDesde()),
                () -> assertEquals(0, pagina.getHasta()),
                () -> assertFalse(pagina.isHayAnterior()),
                () -> assertFalse(pagina.isHaySiguiente()));
    }

    @Test
    @DisplayName("la fila de inicio de la página 2 es la 10 (se cuenta desde 0)")
    void inicio_de_pagina() {
        assertEquals(10, Pagina.inicio(2, 10));
    }
}

package com.sescam.radiodiagnostico.informes;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InformeServiceImplTest {

    private InformeServiceImpl servicio;

    @BeforeEach
    void preparar() {

        servicio = new InformeServiceImpl();
    }

    @Test
    void crearInformeCorrectamente() {

        Informe informe =
                servicio.crearInforme(
                        "medico",
                        "1",
                        "10",
                        "RX",
                        "Normal",
                        "img1,img2");

        assertEquals(
                1,
                informe.id());
    }

    @Test
    void medicoNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crearInforme(
                        null,
                        "1",
                        "1",
                        "RX",
                        "Texto",
                        ""));
    }

    @Test
    void idPacienteInvalido() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crearInforme(
                        "med",
                        "abc",
                        "1",
                        "RX",
                        "Texto",
                        ""));
    }

    @Test
    void idPruebaInvalido() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crearInforme(
                        "med",
                        "1",
                        "-1",
                        "RX",
                        "Texto",
                        ""));
    }

    @Test
    void tipoPruebaVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crearInforme(
                        "med",
                        "1",
                        "1",
                        "",
                        "Texto",
                        ""));
    }

    @Test
    void contenidoVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crearInforme(
                        "med",
                        "1",
                        "1",
                        "RX",
                        "",
                        ""));
    }

    @Test
    void imagenVacia() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.crearInforme(
                        "med",
                        "1",
                        "1",
                        "RX",
                        "Texto",
                        "img1,,img2"));
    }

    @Test
    void imagenesVaciasPermitidas() {

        Informe informe =
                servicio.crearInforme(
                        "med",
                        "1",
                        "1",
                        "RX",
                        "Texto",
                        "");

        assertTrue(
                informe.imagenes().isEmpty());
    }

    @Test
    void consultarInformeExistente() {

        Informe informe =
                servicio.crearInforme(
                        "med",
                        "1",
                        "1",
                        "RX",
                        "Texto",
                        "");

        Optional<Informe> encontrado =
                servicio.consultarInforme(
                        informe.id());

        assertTrue(
                encontrado.isPresent());
    }

    @Test
    void consultarInformeInexistente() {

        assertTrue(
                servicio.consultarInforme(999)
                        .isEmpty());
    }

    @Test
    void consultarInformesPaciente() {

        servicio.crearInforme(
                "med",
                "1",
                "10",
                "RX",
                "Uno",
                "");

        servicio.crearInforme(
                "med",
                "1",
                "20",
                "TAC",
                "Dos",
                "");

        List<Informe> informes =
                servicio.consultarInformesPaciente(
                        1);

        assertEquals(
                2,
                informes.size());
    }

    @Test
    void consultarInformesPacienteSinInformes() {

        assertTrue(
                servicio.consultarInformesPaciente(7)
                        .isEmpty());
    }

    @Test
void idPruebaCero() {

    assertThrows(
            IllegalArgumentException.class,
            () -> servicio.crearInforme(
                    "med",
                    "1",
                    "0",
                    "RX",
                    "Texto",
                    ""));
}
}
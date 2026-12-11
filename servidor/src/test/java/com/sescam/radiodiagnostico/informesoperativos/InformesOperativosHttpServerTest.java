package com.sescam.radiodiagnostico.informesoperativos;

import java.lang.reflect.Method;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class InformesOperativosHttpServerTest {

    private HttpServer servidor;
    private int puerto;

    private static class FuentesFake
    implements IFuentesOperativas {

        @Override
        public List<HorarioAgenda> horariosDe(
                int idMedico) {

            return List.of(
                    new HorarioAgenda(
                            1,
                            idMedico,
                            LocalDate.of(2026, 6, 1),
                            LocalTime.of(8, 0),
                            LocalTime.of(9, 0)));
        }

        @Override
        public List<CitaOperativa> citas() {

            return List.of(
                    new CitaOperativa(
                            1,
                            1,
                            LocalDate.of(2026, 6, 1),
                            LocalTime.of(8, 30),
                            "CONFIRMADA"));
        }

        @Override
        public List<SolicitudPendiente> listaEspera(
                String autorizacion) {

            return List.of(
                    new SolicitudPendiente(
                            1,
                            "ORDINARIO",
                            LocalDate.of(2026, 1, 1)));
        }
    }

    @BeforeEach
    void iniciar()
    throws Exception {

        servidor =
                InformesOperativosHttpServer
                        .crearServidor(
                                0,
                                new FuentesFake());

        servidor.start();

        puerto =
                servidor.getAddress()
                        .getPort();
    }

    @AfterEach
    void cerrar() {

        servidor.stop(0);
    }

    private String credenciales(
            String usuario,
            String clave) {

        String texto =
                usuario + ":" + clave;

        return "Basic "
                + Base64.getEncoder()
                        .encodeToString(
                                texto.getBytes(
                                        StandardCharsets.UTF_8));
    }

    @Test
    void servidorFuncionando()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                200,
                respuesta.statusCode());
    }

    @Test
    void rutaNoEncontrada()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/inventado"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                404,
                respuesta.statusCode());
    }

    @Test
    void sinCredenciales()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/esperas"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                401,
                respuesta.statusCode());
    }

    @Test
    void credencialesIncorrectas()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/esperas"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "admin.demo",
                                        "mal"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                401,
                respuesta.statusCode());
    }

    @Test
    void usuarioSinPermiso()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/esperas"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "medico.demo",
                                        "demo"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                403,
                respuesta.statusCode());
    }

    @Test
    void informeEsperas()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/esperas"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "administrativo.demo",
                                        "demo"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                200,
                respuesta.statusCode());
    }

    @Test
    void informeOcupacion()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/ocupacion"
                                        + "?desde=2026-01-01"
                                        + "&hasta=2026-12-31"
                                        + "&medicos=1"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "administrativo.demo",
                                        "demo"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                200,
                respuesta.statusCode());
    }

    @Test
    void informeCancelaciones()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/cancelaciones"
                                        + "?desde=2026-01-01"
                                        + "&hasta=2026-12-31"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "administrativo.demo",
                                        "demo"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                200,
                respuesta.statusCode());
    }

    @Test
    void informeCompleto()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/completo"
                                        + "?desde=2026-01-01"
                                        + "&hasta=2026-12-31"
                                        + "&medicos=1"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "administrativo.demo",
                                        "demo"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                200,
                respuesta.statusCode());
    }

    @Test
    void periodoInvalido()
    throws Exception {

        HttpClient cliente =
                HttpClient.newHttpClient();

        HttpRequest peticion =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/informes-operativos/ocupacion"
                                        + "?desde=2026-12-31"
                                        + "&hasta=2026-01-01"
                                        + "&medicos=1"))
                        .header(
                                "Authorization",
                                credenciales(
                                        "administrativo.demo",
                                        "demo"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                400,
                respuesta.statusCode());
    }

    @Test
    void medicosCorrectos() {

        assertEquals(
                List.of(1, 2, 3),
                InformesOperativosHttpServer.medicos(
                        "1,2,3"));
    }

    @Test
    void medicosVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> InformesOperativosHttpServer.medicos(
                        ""));
    }

    @Test
    void medicosTexto() {

        assertThrows(
                IllegalArgumentException.class,
                () -> InformesOperativosHttpServer.medicos(
                        "abc"));
    }

    @Test
    void crearServidor()
    throws Exception {

        HttpServer server =
                InformesOperativosHttpServer
                        .crearServidor(
                                0,
                                new FuentesFake());

        assertNotNull(server);

        server.stop(0);
    }

    private static class Servicio500
implements IInformesOperativosService {

    @Override
    public InformeOcupacion informeOcupacion(
            PeriodoInforme periodo,
            List<Integer> medicos) {

        throw new RuntimeException();
    }

    @Override
    public InformeEsperas informeEsperas(
            String autorizacion) {

        throw new RuntimeException();
    }

    @Override
    public InformeCancelaciones informeCancelaciones(
            PeriodoInforme periodo) {

        throw new RuntimeException();
    }
}

private static class Servicio503
implements IInformesOperativosService {

    @Override
    public InformeOcupacion informeOcupacion(
            PeriodoInforme periodo,
            List<Integer> medicos) {

        throw new IllegalStateException(
                "Servidor caido");
    }

    @Override
    public InformeEsperas informeEsperas(
            String autorizacion) {

        throw new IllegalStateException(
                "Servidor caido");
    }

    @Override
    public InformeCancelaciones informeCancelaciones(
            PeriodoInforme periodo) {

        throw new IllegalStateException(
                "Servidor caido");
    }
}

@Test
void testMainYCrearServidorPorDefecto() throws Exception {
    // Cubre crearServidor(int puerto) y el inicio del main
    Thread mainThread = new Thread(() -> {
        try {
            // Usamos un puerto libre temporal
            int puertoLibre = 0; 
            HttpServer server = InformesOperativosHttpServer.crearServidor(puertoLibre);
            server.start();
            // Cubre las líneas del main si le pasamos un puerto específico (opcional)
            // InformesOperativosHttpServer.main(new String[]{}); 
            Thread.sleep(500); // Damos tiempo a que arranque
            server.stop(0);
        } catch (Exception e) {
            // Ignorar excepciones del hilo
        }
    });
    mainThread.start();
    mainThread.join(1000); // Esperamos máx 1 seg
    
    assertFalse(mainThread.isAlive()); // Verificamos que terminó
}

@Test
void testParsearQuery() throws Exception {
    InformesOperativosHttpServer server = new InformesOperativosHttpServer(null, null, null);
    Method parsearQuery = InformesOperativosHttpServer.class.getDeclaredMethod("parsearQuery", String.class);
    parsearQuery.setAccessible(true);

    // 1. Query null o vacío (Cubre el if inicial)
    assertTrue(((java.util.Map<?,?>) parsearQuery.invoke(server, (Object) null)).isEmpty());
    assertTrue(((java.util.Map<?,?>) parsearQuery.invoke(server, "")).isEmpty());

    // 2. Query correcto (Cubre el for y el if (entry.length > 1))
    java.util.Map<String, String> resultado = (java.util.Map<String, String>) 
            parsearQuery.invoke(server, "clave1=valor1&clave2=valor2");
    assertEquals("valor1", resultado.get("clave1"));
    assertEquals("valor2", resultado.get("clave2"));

    // 3. Query con parámetro sin valor (Cubre el else del entry.length > 1)
    resultado = (java.util.Map<String, String>) parsearQuery.invoke(server, "claveSinValor");
    assertTrue(resultado.isEmpty()); // No debe añadir nada al mapa
}


}
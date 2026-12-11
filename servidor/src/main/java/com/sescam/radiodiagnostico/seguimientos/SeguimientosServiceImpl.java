package com.sescam.radiodiagnostico.seguimientos;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Servicio de seguimientos periódicos (CDU16, RF07).
 *
 * Al prescribir un seguimiento calcula la fecha de cada revisión y crea en el
 * CDU2 una solicitud por revisión. Esas solicitudes son la "necesidad de
 * nuevas citas" del RF07: el personal administrativo las cita con el CDU3.
 */
public class SeguimientosServiceImpl implements ISeguimientosService {

    static final int MAX_TIPO_PRUEBA = 100;
    static final int MAX_INDICACION = 500;
    static final int MIN_MESES = 1;
    static final int MAX_MESES = 24;
    static final int MIN_REVISIONES = 1;
    static final int MAX_REVISIONES = 12;
    static final int MAX_DIAS_PRIMERA_REVISION = 365;

    private final RepositorioSeguimientos repositorio;
    private final IGeneradorSolicitudes generador;
    private final Clock reloj;

    /** Serializa las escrituras para no duplicar seguimientos ni solicitudes. */
    private final Object escritura = new Object();

    public SeguimientosServiceImpl(RepositorioSeguimientos repositorio,
            IGeneradorSolicitudes generador, Clock reloj) {
        this.repositorio = repositorio;
        this.generador = generador;
        this.reloj = reloj;
    }

    @Override
    public Seguimiento prescribir(String medico, String autorizacion, Prescripcion datos) {
        String autor = obligatorio(medico, "Falta el médico que prescribe el seguimiento.");
        if (datos == null) {
            throw invalido("Faltan los datos del seguimiento.");
        }
        LocalDate hoy = LocalDate.now(reloj);

        int idPaciente = leerId(datos.idPaciente(),
                "El ID de paciente debe ser un entero mayor que 0.");
        String tipo = texto(datos.tipoPrueba(), MAX_TIPO_PRUEBA,
                "El tipo de prueba es obligatorio.",
                "El tipo de prueba no puede superar los " + MAX_TIPO_PRUEBA + " caracteres.");
        String indicacion = texto(datos.indicacionClinica(), MAX_INDICACION,
                "La indicación clínica es obligatoria.",
                "La indicación clínica no puede superar los " + MAX_INDICACION + " caracteres.");
        Prioridad prioridad = leerPrioridad(datos.prioridad());
        LocalDate primera = leerPrimeraRevision(datos.fechaPrimeraRevision(), hoy);
        int meses = leerEntero(datos.mesesEntreRevisiones(), MIN_MESES, MAX_MESES,
                "Los meses entre revisiones deben ser un entero entre "
                        + MIN_MESES + " y " + MAX_MESES + ".");
        int numero = leerEntero(datos.numeroRevisiones(), MIN_REVISIONES, MAX_REVISIONES,
                "El número de revisiones debe ser un entero entre "
                        + MIN_REVISIONES + " y " + MAX_REVISIONES + ".");

        List<Revision> revisiones = new ArrayList<>();
        for (int i = 0; i < numero; i++) {
            // Se suma desde la primera fecha para no arrastrar el ajuste de fin de mes.
            revisiones.add(new Revision(i + 1, primera.plusMonths((long) i * meses), null));
        }

        synchronized (escritura) {
            boolean repetido = repositorio.buscarPorPaciente(idPaciente).stream()
                    .anyMatch(s -> s.activo(hoy) && s.tipoPrueba().equalsIgnoreCase(tipo));
            if (repetido) {
                throw new SeguimientosException(Codigo.OPERACION_NO_PERMITIDA,
                        "El paciente ya tiene un seguimiento activo de " + tipo + ".");
            }
            Seguimiento seguimiento = new Seguimiento(repositorio.siguienteId(), idPaciente,
                    autor, tipo, indicacion, prioridad, meses, hoy, revisiones);
            repositorio.guardar(seguimiento);
            return generar(seguimiento, autorizacion).seguimiento();
        }
    }

    @Override
    public Seguimiento consultar(int id) {
        if (id <= 0) {
            throw invalido("El ID de seguimiento debe ser un entero mayor que 0.");
        }
        return repositorio.buscar(id).orElseThrow(() -> new SeguimientosException(
                Codigo.NO_ENCONTRADO, "No existe el seguimiento " + id + "."));
    }

    @Override
    public List<Seguimiento> listarPorPaciente(int idPaciente) {
        if (idPaciente <= 0) {
            throw invalido("El ID de paciente debe ser un entero mayor que 0.");
        }
        return repositorio.buscarPorPaciente(idPaciente);
    }

    @Override
    public Seguimiento generarPendientes(String medico, String autorizacion, int id) {
        String autor = obligatorio(medico, "Falta el médico que realiza la operación.");
        synchronized (escritura) {
            Seguimiento seguimiento = consultar(id);
            if (!seguimiento.medico().equals(autor)) {
                throw new SeguimientosException(Codigo.OPERACION_NO_PERMITIDA,
                        "Solo el médico que prescribió el seguimiento puede generar sus solicitudes.");
            }
            if (seguimiento.revisionesPendientes() == 0) {
                throw new SeguimientosException(Codigo.OPERACION_NO_PERMITIDA,
                        "El seguimiento " + id + " no tiene revisiones pendientes.");
            }
            Generacion resultado = generar(seguimiento, autorizacion);
            if (resultado.generadas() == 0) {
                throw resultado.error();
            }
            return resultado.seguimiento();
        }
    }

    /** Resultado de intentar generar las solicitudes pendientes. */
    private record Generacion(Seguimiento seguimiento, int generadas,
            SeguimientosException error) {
    }

    /**
     * Crea la solicitud de cada revisión pendiente, en orden. Se detiene en el
     * primer fallo: si el CDU2 no responde o rechaza la petición, el resto
     * también fallaría. Guarda el seguimiento tras cada solicitud creada.
     */
    private Generacion generar(Seguimiento seguimiento, String autorizacion) {
        Seguimiento actual = seguimiento;
        int generadas = 0;
        for (Revision revision : seguimiento.revisiones()) {
            if (revision.tieneSolicitud()) {
                continue;
            }
            try {
                int idSolicitud = generador.generarSolicitud(autorizacion,
                        actual.idPaciente(), actual.tipoPrueba(), actual.indicacionClinica(),
                        justificacion(actual, revision), actual.prioridad());
                actual = actual.conRevision(revision.conSolicitud(idSolicitud));
                repositorio.guardar(actual);
                generadas++;
            } catch (SeguimientosException e) {
                return new Generacion(actual, generadas, e);
            }
        }
        return new Generacion(actual, generadas, null);
    }

    static String justificacion(Seguimiento seguimiento, Revision revision) {
        return "Seguimiento " + seguimiento.id() + ": revisión " + revision.numero()
                + " de " + seguimiento.revisiones().size()
                + ", prevista para " + revision.fechaPrevista() + ".";
    }

    private static LocalDate leerPrimeraRevision(String texto, LocalDate hoy) {
        LocalDate fecha;
        try {
            fecha = LocalDate.parse(obligatorio(texto,
                    "La fecha de la primera revisión es obligatoria."));
        } catch (DateTimeParseException e) {
            throw invalido("La fecha de la primera revisión debe tener el formato AAAA-MM-DD.");
        }
        if (fecha.isBefore(hoy)) {
            throw invalido("La primera revisión no puede ser anterior a hoy.");
        }
        if (fecha.isAfter(hoy.plusDays(MAX_DIAS_PRIMERA_REVISION))) {
            throw invalido("La primera revisión debe ser dentro del próximo año.");
        }
        return fecha;
    }

    private static Prioridad leerPrioridad(String texto) {
        String valor = obligatorio(texto, "La prioridad es obligatoria.");
        try {
            return Prioridad.valueOf(valor.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw invalido("Prioridad no válida. Use URGENTE, PREFERENTE u ORDINARIO.");
        }
    }

    private static int leerId(String texto, String mensaje) {
        try {
            int id = Integer.parseInt(obligatorio(texto, mensaje));
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            // se trata abajo
        }
        throw invalido(mensaje);
    }

    private static int leerEntero(String texto, int minimo, int maximo, String mensaje) {
        try {
            int valor = Integer.parseInt(obligatorio(texto, mensaje));
            if (valor >= minimo && valor <= maximo) {
                return valor;
            }
        } catch (NumberFormatException e) {
            // se trata abajo
        }
        throw invalido(mensaje);
    }

    private static String texto(String texto, int maximo, String siFalta,
            String siSobra) {
        String valor = obligatorio(texto, siFalta);
        if (valor.length() > maximo) {
            throw invalido(siSobra);
        }
        return valor;
    }

    private static String obligatorio(String texto, String mensaje) {
        if (texto == null || texto.isBlank()) {
            throw invalido(mensaje);
        }
        return texto.strip();
    }

    private static SeguimientosException invalido(String mensaje) {
        return new SeguimientosException(Codigo.DATOS_INVALIDOS, mensaje);
    }
}

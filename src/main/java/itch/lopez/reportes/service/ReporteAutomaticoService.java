package itch.lopez.reportes.service;

import itch.lopez.reportes.dto.*;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.springframework.http.HttpStatus.*;

@Service
public class ReporteAutomaticoService {
    private final RestClient inscripciones;
    private final RestClient asistencias;
    private final RestClient eventos;
    private final Validator validator;
    private final ReporteService reportes;

    public ReporteAutomaticoService(Validator validator, ReporteService reportes,
            @Value("${reportes.eventos.url}") String eventosUrl,
            @Value("${reportes.inscripciones.url}") String inscripcionesUrl,
            @Value("${reportes.asistencia.url}") String asistenciaUrl) {
        this.validator = validator;
        this.reportes = reportes;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.inscripciones = RestClient.builder().baseUrl(inscripcionesUrl).requestFactory(factory).build();
        this.asistencias = RestClient.builder().baseUrl(asistenciaUrl).requestFactory(factory).build();
        this.eventos = RestClient.builder().baseUrl(eventosUrl).requestFactory(factory).build();
    }

    public record EventoRemoto(Long idEvento, String titulo, String descripcion, Long categoriaId,
        Long organizadorId, Integer cupoMaximo, Boolean esAlAireLibre, String estado, Integer estatus,
        List<AgendaDatoDto> agendas) {}
    public record InscripcionRemota(Long id, Long eventoId, Long estudianteId, String estado) {}
    public record AsistenciaRemota(Long inscripcionId, Long eventoId, Long estudianteId,
                                   LocalDate fecha, Boolean asistio, Integer estatus) {}

    public ReporteDto generar(long idEvento, long idTipo, String autorizacion) {
        if (idEvento <= 0 || idTipo <= 0)
            throw new ResponseStatusException(BAD_REQUEST, "El evento y el tipo deben tener un ID positivo");
        if (autorizacion == null || !autorizacion.matches("(?i)Bearer +[^\\s]+"))
            throw new ResponseStatusException(UNAUTHORIZED, "Envía el token JWT en Authorization: Bearer");
        var origen = consultar(eventos, "Eventos", "/api/evento/{id}", idEvento, autorizacion, EventoRemoto.class);
        if (origen == null || !Objects.equals(origen.idEvento(), idEvento))
            throw new ResponseStatusException(BAD_GATEWAY, "Eventos devolvió un ID distinto al solicitado");
        if (origen.estatus() != null && origen.estatus() == 0)
            throw new ResponseStatusException(CONFLICT, "El evento está inactivo");
        if (origen.agendas() == null || origen.agendas().isEmpty())
            throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "El evento no tiene fechas de agenda");

        var dias = new HashSet<LocalDate>();
        for (var a : origen.agendas()) {
            if (a == null || a.getFechaInicio() == null || a.getFechaFin() == null ||
                (a.getEventoId() != null && !Objects.equals(a.getEventoId(), idEvento)) ||
                a.getFechaFin().isBefore(a.getFechaInicio()) ||
                ChronoUnit.DAYS.between(a.getFechaInicio(), a.getFechaFin()) > 3660)
                throw new ResponseStatusException(BAD_GATEWAY, "Eventos devolvió una agenda inválida");
            a.getFechaInicio().datesUntil(a.getFechaFin()).forEach(dias::add);
            dias.add(a.getFechaFin());
        }

        var e = new EventoDatoDto();
        e.setId(idEvento);
        e.setNombre(origen.titulo());
        e.setDescripcion(origen.descripcion());
        e.setCategoriaId(origen.categoriaId());
        e.setOrganizadorId(origen.organizadorId());
        e.setCupoMaximo(origen.cupoMaximo());
        e.setEsAlAireLibre(origen.esAlAireLibre());
        e.setEstado(origen.estado());
        e.setEstatus(origen.estatus());
        e.setFecha(Collections.min(dias));
        e.setAgendas(origen.agendas());

        var filas = consultar(inscripciones, "Inscripciones", "/api/inscripciones/evento/{id}",
            idEvento, autorizacion, InscripcionRemota[].class);
        var registros = consultar(asistencias, "Asistencia", "/api/asistencia/evento/{id}",
            idEvento, autorizacion, AsistenciaRemota[].class);
        var inscritos = new ArrayList<InscripcionDatoDto>();
        var estudiantes = new HashMap<Long,Long>();
        for (var i : filas) {
            if (i == null || !Objects.equals(i.eventoId(), idEvento) || i.estado() == null)
                throw new ResponseStatusException(BAD_GATEWAY, "Respuesta inválida de Inscripciones");
            if (!"INSCRITO".equals(i.estado())) continue;
            if (i.id() == null || i.estudianteId() == null || estudiantes.putIfAbsent(i.id(), i.estudianteId()) != null)
                throw new ResponseStatusException(BAD_GATEWAY, "Inscripción incompleta o duplicada");
            inscritos.add(new InscripcionDatoDto(i.id(), idEvento, i.estudianteId(), 1));
        }
        Set<Long> presentes = new HashSet<>();
        Map<Long,Set<LocalDate>> faltas = new HashMap<>();
        for (var r : registros) {
            if (r == null || !Objects.equals(r.eventoId(), idEvento) || r.estatus() == null)
                throw new ResponseStatusException(BAD_GATEWAY, "Respuesta inválida de Asistencia");
            if (r.estatus() != 1 || !estudiantes.containsKey(r.inscripcionId())) continue;
            if (!Objects.equals(estudiantes.get(r.inscripcionId()), r.estudianteId()) ||
                r.fecha() == null || r.asistio() == null)
                throw new ResponseStatusException(BAD_GATEWAY, "Registro de asistencia inconsistente");
            if (!dias.contains(r.fecha())) continue;
            if (r.asistio()) presentes.add(r.inscripcionId());
            else faltas.computeIfAbsent(r.inscripcionId(), key -> new HashSet<>()).add(r.fecha());
        }
        var asistencia = new ArrayList<AsistenciaDatoDto>();
        for (var i : inscritos) {
            if (presentes.contains(i.getId())) asistencia.add(new AsistenciaDatoDto(i.getId(), true));
            else if (faltas.getOrDefault(i.getId(), Set.of()).containsAll(dias))
                asistencia.add(new AsistenciaDatoDto(i.getId(), false));
        }

        var solicitud = new GenerarReporteRequestDto();
        solicitud.setIdTipo(idTipo);
        solicitud.setParametrosFiltro(new FiltrosReporteDto(idEvento, null, null, null));
        solicitud.setEventos(List.of(e));
        solicitud.setInscripciones(inscritos);
        solicitud.setAsistencias(asistencia);
        solicitud.setParticipacionConsultada(true);
        if (!validator.validate(solicitud).isEmpty())
            throw new ResponseStatusException(BAD_GATEWAY, "Los datos consultados no son válidos para el reporte");
        return reportes.generarReporte(solicitud, "Datos consultados mediante las APIs de Eventos, Inscripciones y Asistencia");
    }
    private <T> T consultar(RestClient cliente, String servicio, String ruta, long id,
                           String autorizacion, Class<T> tipo) {
        try {
            T cuerpo = cliente.get().uri(ruta, id)
                .header(org.springframework.http.HttpHeaders.AUTHORIZATION, autorizacion)
                .retrieve().body(tipo);
            if (cuerpo == null) throw new ResponseStatusException(BAD_GATEWAY, servicio + " devolvió una respuesta vacía");
            return cuerpo;
        } catch (HttpClientErrorException.Unauthorized ex) {
            throw new ResponseStatusException(UNAUTHORIZED, servicio + " rechazó el token JWT");
        } catch (HttpClientErrorException.Forbidden ex) {
            throw new ResponseStatusException(FORBIDDEN, "El usuario no tiene permiso para consultar " + servicio);
        } catch (HttpClientErrorException.NotFound ex) {
            if (cliente == eventos) throw new ResponseStatusException(NOT_FOUND, "El evento no existe en Eventos");
            throw new ResponseStatusException(BAD_GATEWAY, "No se encontró la consulta de " + servicio);
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "No se pudo conectar con " + servicio);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(BAD_GATEWAY, servicio + " no devolvió una respuesta válida");
        }
    }
}

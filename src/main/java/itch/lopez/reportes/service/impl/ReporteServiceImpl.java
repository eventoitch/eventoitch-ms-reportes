package itch.lopez.reportes.service.impl;
import java.time.*;
import java.util.*;
import java.math.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import jakarta.persistence.criteria.Predicate;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import itch.lopez.reportes.dto.*;
import itch.lopez.reportes.entity.*;
import itch.lopez.reportes.mapper.ReporteMapper;
import itch.lopez.reportes.repository.*;
import itch.lopez.reportes.service.ReporteService;

@Service @RequiredArgsConstructor @Transactional
public class ReporteServiceImpl implements ReporteService {
    private final ReporteRepository reporteRepository;
    private final TipoReporteRepository tipoReporteRepository;

    private void positivo(Long id) {
        if(id==null || id<=0) throw new ResponseStatusException(BAD_REQUEST,"El identificador debe ser mayor que cero");
    }
    private void rango(LocalDate desde,LocalDate hasta) {
        if(desde!=null && hasta!=null && desde.isAfter(hasta))
            throw new ResponseStatusException(BAD_REQUEST,"La fecha inicial no puede ser posterior a la final");
    }
    private Reporte activo(Long id) {
        positivo(id);
        return reporteRepository.findByIdAndEstatus(id,1).orElseThrow(()->
            new ResponseStatusException(NOT_FOUND,"Reporte no encontrado o inactivo"));
    }
    @Override
    public ReporteDto generarReporte(GenerarReporteRequestDto r) {
        TipoReporte tipo=tipoReporteRepository.findByIdAndEstatus(r.getIdTipo(),1).orElseThrow(()->
            new ResponseStatusException(NOT_FOUND,"Tipo de reporte no encontrado o inactivo"));
        FiltrosReporteDto f=r.getParametrosFiltro(); rango(f.getFechaDesde(),f.getFechaHasta());
        // Valida la coherencia de TODO el conjunto antes de aplicar filtros.
        Map<Long,EventoDatoDto> eventos=new LinkedHashMap<>();
        for(var e:r.getEventos()) {
            if(eventos.putIfAbsent(e.getId(),e)!=null) error("Hay identificadores de evento duplicados");
        }
        Map<Long,InscripcionDatoDto> inscripciones=new LinkedHashMap<>();
        Set<String> participantes=new HashSet<>();
        for(var i:r.getInscripciones()) {
            if(!eventos.containsKey(i.getIdEvento())) error("Una inscripción hace referencia a un evento no incluido");
            if(inscripciones.putIfAbsent(i.getId(),i)!=null) error("Hay identificadores de inscripción duplicados");
            if(i.getEstatus()==1 && !participantes.add(i.getIdEvento()+":"+i.getIdUsuario()))
                error("Un usuario tiene más de una inscripción activa en el mismo evento");
        }
        Map<Long,Boolean> asistencias=new HashMap<>();
        for(var a:r.getAsistencias()) {
            if(!inscripciones.containsKey(a.getIdInscripcion())) error("Una asistencia hace referencia a una inscripción no incluida");
            if(asistencias.putIfAbsent(a.getIdInscripcion(),a.getAsistio())!=null)
                error("Hay asistencias duplicadas para una inscripción");
        }
        if(f.getIdEvento()!=null && !eventos.containsKey(f.getIdEvento()))
            throw new ResponseStatusException(NOT_FOUND,"El evento solicitado no está incluido en los datos recibidos");
        List<Map<String,Object>> detalle=new ArrayList<>();
        Set<Long> usuarios=new HashSet<>(),usuariosAsistentes=new HashSet<>();
        List<Map<String,Object>> participantesDetalle=new ArrayList<>();
        long inscritos=0,asistieron=0,ausentes=0,sinRegistro=0;
        for(var e:eventos.values()) {
            if(e.getEstatus()!=1 || (f.getIdEvento()!=null && !f.getIdEvento().equals(e.getId()))
                || (f.getFechaDesde()!=null && e.getFecha().isBefore(f.getFechaDesde()))
                || (f.getFechaHasta()!=null && e.getFecha().isAfter(f.getFechaHasta()))) continue;
            long n=0,a=0,no=0,pendiente=0;
            for(var i:inscripciones.values()) {
                if(i.getEstatus()!=1 || !e.getId().equals(i.getIdEvento())) continue;
                n++; usuarios.add(i.getIdUsuario());
                Boolean valor=asistencias.get(i.getId());
                if(Boolean.TRUE.equals(valor)) { a++; usuariosAsistentes.add(i.getIdUsuario()); }
                else if(Boolean.FALSE.equals(valor)) no++;
                else pendiente++;
                if(f.getAsistio()==null || f.getAsistio().equals(valor)) {
                    Map<String,Object> persona=new LinkedHashMap<>();
                    persona.put("idEvento",e.getId());persona.put("nombreEvento",e.getNombre().trim());
                    persona.put("fechaEvento",e.getFecha().toString());persona.put("idInscripcion",i.getId());
                    persona.put("idUsuario",i.getIdUsuario());persona.put("asistio",valor);
                    persona.put("resultado",valor==null?"Sin registro":(valor?"Asistió":"Falta confirmada"));
                    participantesDetalle.add(persona);
                }
            }
            inscritos+=n;asistieron+=a;ausentes+=no;sinRegistro+=pendiente;
            Map<String,Object> d=new LinkedHashMap<>();
            d.put("idEvento",e.getId());d.put("nombreEvento",e.getNombre().trim());d.put("fechaEvento",e.getFecha().toString());
            d.put("inscripcionesActivas",n);d.put("asistenciasConfirmadas",a);d.put("ausenciasConfirmadas",no);
            d.put("sinRegistroAsistencia",pendiente);d.put("porcentajeAsistencia",porcentaje(a,n));detalle.add(d);
        }
        Map<String,Object> resumen=new LinkedHashMap<>();
        resumen.put("origenDatos","Datos proporcionados en la solicitud; sin consulta automática a otros microservicios");
        resumen.put("totalEventos",detalle.size());resumen.put("totalInscripciones",inscritos);
        resumen.put("usuariosUnicosInscritos",usuarios.size());resumen.put("totalAsistencias",asistieron);
        resumen.put("usuariosUnicosAsistentes",usuariosAsistentes.size());resumen.put("ausenciasConfirmadas",ausentes);
        resumen.put("sinRegistroAsistencia",sinRegistro);resumen.put("porcentajeAsistencia",porcentaje(asistieron,inscritos));
        resumen.put("porEvento",detalle);
        resumen.put("totalResultados",participantesDetalle.size());
        resumen.put("detalleParticipantes",participantesDetalle);
        resumen.put("criterioDetalle",f.getAsistio()==null?"Todos los inscritos":(f.getAsistio()?"Solo asistencias confirmadas":"Solo faltas confirmadas"));
        Map<String,Object> filtros=new LinkedHashMap<>();filtros.put("idEvento",f.getIdEvento());
        filtros.put("asistio",f.getAsistio());
        filtros.put("fechaDesde",f.getFechaDesde()==null?null:f.getFechaDesde().toString());
        filtros.put("fechaHasta",f.getFechaHasta()==null?null:f.getFechaHasta().toString());
        Reporte reporte=new Reporte();reporte.setTipoReporte(tipo);reporte.setFechaGeneracion(LocalDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        reporte.setParametrosFiltro(ReporteMapper.mapToJson(filtros));reporte.setDatosResumen(ReporteMapper.mapToJson(resumen));
        return ReporteMapper.mapToReporteDto(reporteRepository.save(reporte));
    }
    private BigDecimal porcentaje(long asistentes,long inscritos) {
        return inscritos==0?BigDecimal.ZERO.setScale(2):BigDecimal.valueOf(asistentes).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(inscritos),2,RoundingMode.HALF_UP);
    }
    private void error(String mensaje) { throw new ResponseStatusException(BAD_REQUEST,mensaje); }
    @Override @Transactional(readOnly=true)
    public ReporteDto getReporteById(Long id) { return ReporteMapper.mapToReporteDto(activo(id)); }
    @Override @Transactional(readOnly=true)
    public List<ReporteDto> buscarReportes(Long idTipo,LocalDate fechaDesde,LocalDate fechaHasta,Integer estatus) {
        if(estatus==null || (estatus!=0 && estatus!=1)) error("El estatus debe ser 0 o 1");
        if(idTipo!=null) positivo(idTipo);rango(fechaDesde,fechaHasta);
        return reporteRepository.findAll((root,query,cb)->{
            List<Predicate> p=new ArrayList<>();p.add(cb.equal(root.get("estatus"),estatus));
            if(idTipo!=null) p.add(cb.equal(root.get("tipoReporte").get("id"),idTipo));
            if(fechaDesde!=null) p.add(cb.greaterThanOrEqualTo(root.get("fechaGeneracion"),fechaDesde.atStartOfDay()));
            if(fechaHasta!=null) p.add(cb.lessThanOrEqualTo(root.get("fechaGeneracion"),fechaHasta.atTime(LocalTime.MAX)));
            return cb.and(p.toArray(Predicate[]::new));
        },Sort.by(Sort.Direction.DESC,"fechaGeneracion","id")).stream().map(ReporteMapper::mapToReporteDto).toList();
    }
    @Override
    public void deleteReporte(Long id) { Reporte r=activo(id);r.setEstatus(0);reporteRepository.save(r); }
    @Override
    public ReporteDto reactivarReporte(Long id) {
        positivo(id);
        Reporte r=reporteRepository.findById(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Reporte no encontrado"));
        if(r.getEstatus()==1) throw new ResponseStatusException(CONFLICT,"El reporte ya está activo");
        if(r.getTipoReporte().getEstatus()!=1) throw new ResponseStatusException(CONFLICT,"Primero debes reactivar el tipo de reporte");
        r.setEstatus(1);return ReporteMapper.mapToReporteDto(reporteRepository.save(r));
    }
}

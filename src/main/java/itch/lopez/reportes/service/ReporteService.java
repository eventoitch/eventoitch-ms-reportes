package itch.lopez.reportes.service;
import java.util.List;
import java.time.LocalDate;
import itch.lopez.reportes.dto.*;
public interface ReporteService {
    ReporteDto generarReporte(GenerarReporteRequestDto r);
    ReporteDto generarReporte(GenerarReporteRequestDto r, String origenDatos);
    ReporteDto getReporteById(Long id);
    List<ReporteDto> buscarReportes(Long idTipo,LocalDate fechaDesde,LocalDate fechaHasta,Integer estatus);
    void deleteReporte(Long id);
    ReporteDto reactivarReporte(Long id);
}

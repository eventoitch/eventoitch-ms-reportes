package itch.lopez.reportes.service;
import java.util.List;
import itch.lopez.reportes.dto.*;
public interface TipoReporteService {
    TipoReporteDto createTipoReporte(TipoReporteRequestDto r);
    TipoReporteDto getTipoReporteById(Long id);
    List<TipoReporteDto> getAllTipoReporte(Integer estatus);
    TipoReporteDto updateTipoReporte(Long id,TipoReporteRequestDto r);
    void deleteTipoReporte(Long id);
}

package itch.lopez.reportes.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import itch.lopez.reportes.dto.*;
import itch.lopez.reportes.entity.*;
import itch.lopez.reportes.mapper.TipoReporteMapper;
import itch.lopez.reportes.repository.*;
import itch.lopez.reportes.service.TipoReporteService;

@Service
@RequiredArgsConstructor
@Transactional
public class TipoReporteServiceImpl implements TipoReporteService {
    private final TipoReporteRepository tipoReporteRepository;
    private final ReporteRepository reportes;
    private TipoReporte activo(Long id) {
        if (id == null || id <= 0) throw new ResponseStatusException(BAD_REQUEST,"El identificador debe ser mayor que cero");
        return tipoReporteRepository.findByIdAndEstatus(id, 1).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Tipo de reporte no encontrado o inactivo"));
    }
    @Override
    public TipoReporteDto createTipoReporte(TipoReporteRequestDto r) {
        TipoReporte t = tipoReporteRepository.findByNombreIgnoreCase(r.getNombre().trim()).orElse(null);
        if (t != null && t.getEstatus() == 1)
            throw new ResponseStatusException(CONFLICT, "Ya existe un tipo con ese nombre");
        if (t == null) t = new TipoReporte();
        
        TipoReporteMapper.actualizar(t, r); t.setEstatus(1);
        return TipoReporteMapper.mapToTipoReporteDto(tipoReporteRepository.save(t));
    }
    @Transactional(readOnly = true)
    @Override
    public List<TipoReporteDto> getAllTipoReporte(Integer estatus) {
        if (estatus == null || (estatus != 0 && estatus != 1))
            throw new ResponseStatusException(BAD_REQUEST, "El estatus debe ser 0 o 1");
        return tipoReporteRepository.findByEstatusOrderByIdAsc(estatus).stream()
                .map(TipoReporteMapper::mapToTipoReporteDto).toList();
    }
    @Transactional(readOnly = true)
    @Override
    public TipoReporteDto getTipoReporteById(Long id) {
        return TipoReporteMapper.mapToTipoReporteDto(activo(id));
    }
    @Override
    public TipoReporteDto updateTipoReporte(Long id, TipoReporteRequestDto r) {
        TipoReporte t = activo(id);
        tipoReporteRepository.findByNombreIgnoreCase(r.getNombre().trim()).filter(x -> !x.getId().equals(id))
                .ifPresent(x -> { throw new ResponseStatusException(CONFLICT, "Ya existe un tipo con ese nombre"); });
        
        TipoReporteMapper.actualizar(t, r);
        return TipoReporteMapper.mapToTipoReporteDto(tipoReporteRepository.save(t));
    }
    @Override
    public void deleteTipoReporte(Long id) {
        TipoReporte t = activo(id);
        if (reportes.existsByTipoReporte_IdAndEstatus(id, 1))
            throw new ResponseStatusException(CONFLICT, "El tipo está asociado a reportes activos");
        t.setEstatus(0); tipoReporteRepository.save(t);
    }
}

package itch.lopez.reportes.mapper;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;
import itch.lopez.reportes.entity.Reporte;
import itch.lopez.reportes.dto.ReporteDto;
public class ReporteMapper {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    @SuppressWarnings("unchecked")
    public static ReporteDto mapToReporteDto(Reporte r) {
        return new ReporteDto(r.getId(),r.getTipoReporte().getId(),r.getTipoReporte().getNombre(),
            JSON.readValue(r.getParametrosFiltro(),Map.class),r.getFechaGeneracion(),
            JSON.readValue(r.getDatosResumen(),Map.class),r.getEstatus());
    }
    public static String mapToJson(Map<String,Object> datos) { return JSON.writeValueAsString(datos); }
}

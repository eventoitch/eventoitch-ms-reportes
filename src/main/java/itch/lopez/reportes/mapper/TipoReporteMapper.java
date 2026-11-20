package itch.lopez.reportes.mapper;
import itch.lopez.reportes.dto.*;
import itch.lopez.reportes.entity.TipoReporte;
public class TipoReporteMapper {
    public static TipoReporte mapToTipoReporte(TipoReporteRequestDto r) {
        TipoReporte t=new TipoReporte(); actualizar(t,r); return t;
    }
    public static void actualizar(TipoReporte t,TipoReporteRequestDto r) {
        t.setNombre(r.getNombre().trim());
        t.setDescripcion(r.getDescripcion()==null?null:r.getDescripcion().trim());
    }
    public static TipoReporteDto mapToTipoReporteDto(TipoReporte t) {
        return new TipoReporteDto(t.getId(),t.getNombre(),t.getDescripcion(),t.getEstatus());
    }
}

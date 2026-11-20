package itch.lopez.reportes.dto;
import lombok.*;
import java.util.Map;
import java.time.LocalDateTime;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ReporteDto {
    private Long id;
    private Long idTipo;
    private String tipoReporte;
    private Map<String,Object> parametrosFiltro;
    private LocalDateTime fechaGeneracion;
    private Map<String,Object> datosResumen;
    private Integer estatus;
}

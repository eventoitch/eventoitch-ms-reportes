package itch.lopez.reportes.dto;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TipoReporteDto {
    private Long id;
    private String nombre;
    private String descripcion;
    private Integer estatus;
}

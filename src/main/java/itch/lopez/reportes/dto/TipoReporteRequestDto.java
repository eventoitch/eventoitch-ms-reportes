package itch.lopez.reportes.dto;
import lombok.*;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TipoReporteRequestDto {
    @NotBlank(message="Este campo es obligatorio") @Size(max=100)
    private String nombre;
    @Size(max=255) private String descripcion;
}

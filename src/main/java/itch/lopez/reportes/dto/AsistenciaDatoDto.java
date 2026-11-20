package itch.lopez.reportes.dto;
import lombok.*;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AsistenciaDatoDto {
    @NotNull @Positive private Long idInscripcion;
    @NotNull private Boolean asistio;
}

package itch.lopez.reportes.dto;
import lombok.*;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class InscripcionDatoDto {
    @NotNull @Positive private Long id;
    @NotNull @Positive private Long idEvento;
    @NotNull @Positive private Long idUsuario;
    @NotNull @Min(0) @Max(1) private Integer estatus;
}

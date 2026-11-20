package itch.lopez.reportes.dto;
import lombok.*;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class EventoDatoDto {
    @NotNull @Positive private Long id;
    @NotBlank @Size(max=150) private String nombre;
    @NotNull private LocalDate fecha;
    @NotNull @Min(0) @Max(1) private Integer estatus;
}

package itch.lopez.reportes.dto;
import lombok.*;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class GenerarReporteRequestDto {
    @NotNull(message="Este campo es obligatorio") @Positive
    private Long idTipo;
    @NotNull @Valid private FiltrosReporteDto parametrosFiltro;
    @NotNull @Size(max=5000) private List<@NotNull @Valid EventoDatoDto> eventos;
    @NotNull @Size(max=50000) private List<@NotNull @Valid InscripcionDatoDto> inscripciones;
    @NotNull @Size(max=50000) private List<@NotNull @Valid AsistenciaDatoDto> asistencias;
    private Boolean participacionConsultada;
}

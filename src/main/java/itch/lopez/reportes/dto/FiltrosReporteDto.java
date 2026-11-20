package itch.lopez.reportes.dto;
import lombok.*;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class FiltrosReporteDto {
    @Positive private Long idEvento;
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;
    // null: todos; true: asistencias confirmadas; false: faltas confirmadas.
    private Boolean asistio;
}

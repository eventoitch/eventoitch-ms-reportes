package itch.lopez.reportes.dto;
import lombok.*;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class EventoDatoDto {
    @NotNull @Positive private Long id;
    @NotBlank @Size(max=150) private String nombre;
    @NotNull private LocalDate fecha;
    @Size(max=2000) private String descripcion;
    @Positive private Long categoriaId;
    @Positive private Long organizadorId;
    private Boolean esAlAireLibre;
    @Size(max=100)
    private java.util.List<@NotNull @jakarta.validation.Valid AgendaDatoDto> agendas;
    @Size(max=180) private String lugar;
    @Size(max=60) private String estado;
    @PositiveOrZero private Integer cupoMaximo;
    private LocalDate fechaFin;
    private java.time.LocalTime horaInicio;
    private java.time.LocalTime horaFin;
    @NotNull @Min(0) @Max(1) private Integer estatus;
}

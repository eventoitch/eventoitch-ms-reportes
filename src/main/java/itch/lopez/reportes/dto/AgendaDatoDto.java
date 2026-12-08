package itch.lopez.reportes.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class AgendaDatoDto {
    @Positive private Long idAgenda;
    @Positive private Long eventoId;
    @Size(max=150) private String tituloEvento;
    @Positive private Long espacioId;
    @Size(max=180) private String nombreEspacio;
    @NotNull private LocalDate fechaInicio;
    @NotNull private LocalDate fechaFin;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    @Size(max=60) private String estadoDisponibilidad;
}

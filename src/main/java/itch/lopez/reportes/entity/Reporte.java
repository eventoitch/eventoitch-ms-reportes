package itch.lopez.reportes.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@Entity @Table(name="reportes")
public class Reporte {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="id_tipo",nullable=false,foreignKey=@ForeignKey(name="fk_reportes_tipo"))
    private TipoReporte tipoReporte;
    @Column(name="parametros_filtro",nullable=false,columnDefinition="TEXT")
    private String parametrosFiltro;
    @Column(name="fecha_generacion",nullable=false)
    private LocalDateTime fechaGeneracion;
    @Column(name="datos_resumen",nullable=false,columnDefinition="LONGTEXT")
    private String datosResumen;
    @Column(name="estatus",nullable=false)
    private Integer estatus=1;
}

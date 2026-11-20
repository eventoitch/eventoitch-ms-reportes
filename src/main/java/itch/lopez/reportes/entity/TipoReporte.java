package itch.lopez.reportes.entity;
import jakarta.persistence.*;
import lombok.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@Entity
@Table(name="tipos_reporte", uniqueConstraints=@UniqueConstraint(name="uk_tipos_reporte_nombre",columnNames="nombre"))
public class TipoReporte {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="nombre",nullable=false,length=100)
    private String nombre;
    @Column(name="descripcion",length=255)
    private String descripcion;
    @Column(name="estatus",nullable=false)
    private Integer estatus=1;
}

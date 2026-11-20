package itch.lopez.reportes.repository;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import itch.lopez.reportes.entity.Reporte;
public interface ReporteRepository extends JpaRepository<Reporte,Long>,JpaSpecificationExecutor<Reporte> {
    Optional<Reporte> findByIdAndEstatus(Long id,Integer estatus);
    boolean existsByTipoReporte_IdAndEstatus(Long id,Integer estatus);
}

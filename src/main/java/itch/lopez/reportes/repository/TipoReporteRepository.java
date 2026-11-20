package itch.lopez.reportes.repository;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.lopez.reportes.entity.TipoReporte;
public interface TipoReporteRepository extends JpaRepository<TipoReporte,Long> {
    Optional<TipoReporte> findByIdAndEstatus(Long id,Integer estatus);
    Optional<TipoReporte> findByNombreIgnoreCase(String nombre);
    List<TipoReporte> findByEstatusOrderByIdAsc(Integer estatus);
}

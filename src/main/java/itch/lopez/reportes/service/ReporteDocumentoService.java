package itch.lopez.reportes.service;
import itch.lopez.reportes.dto.ReporteDto;
public interface ReporteDocumentoService {
    byte[] generarPdf(ReporteDto reporte);
    byte[] generarGrafica(ReporteDto reporte);
    byte[] generarGraficaEventos(ReporteDto reporte,int pagina);
}

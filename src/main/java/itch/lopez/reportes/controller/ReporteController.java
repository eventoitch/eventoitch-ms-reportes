package itch.lopez.reportes.controller;
import java.util.*;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.format.annotation.DateTimeFormat;
import itch.lopez.reportes.dto.*;
import itch.lopez.reportes.service.ReporteService;
import itch.lopez.reportes.service.ReporteAutomaticoService;
import itch.lopez.reportes.service.ReporteDocumentoService;
@RestController @RequestMapping("/api/reportes") @AllArgsConstructor
public class ReporteController {
    private ReporteService reporteService;
    private ReporteDocumentoService reporteDocumentoService;
    private final ReporteAutomaticoService reporteAutomaticoService;

    @PostMapping("/evento/{idEvento}/pdf")
    public ResponseEntity<byte[]> generarReportePorEvento(@PathVariable("idEvento") long idEvento,
        @RequestHeader(value=HttpHeaders.AUTHORIZATION,required=false) String autorizacion,
        @RequestParam(value="idTipo",defaultValue="${reportes.eventos.id-tipo}") long idTipo,
        @RequestParam(value="descargar",defaultValue="true") boolean descargar) {
        return pdf(reporteAutomaticoService.generar(idEvento,idTipo,autorizacion),descargar,201);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> getReportePdf(@PathVariable("id") Long id,
        @RequestParam(value="descargar",defaultValue="false") boolean descargar) {
        var r=reporteService.getReporteById(id);
        return pdf(r,descargar,200);
    }
    @PostMapping("/generar/pdf")
    public ResponseEntity<byte[]> generarReportePdf(@Valid @RequestBody GenerarReporteRequestDto solicitud,
        @RequestParam(value="descargar",defaultValue="false") boolean descargar) {
        return pdf(reporteService.generarReporte(solicitud),descargar,201);
    }
    private ResponseEntity<byte[]> pdf(ReporteDto r,boolean descargar,int status) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION,(descargar?"attachment":"inline")+"; filename=\"reporte-"+r.getId()+".pdf\"")
            .header("X-Reporte-Id",r.getId().toString())
            .header(HttpHeaders.LOCATION,"/api/reportes/"+r.getId())
            .body(reporteDocumentoService.generarPdf(r));
    }
    @GetMapping("/{id}/grafica")
    public ResponseEntity<byte[]> getGrafica(@PathVariable("id") Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
            .body(reporteDocumentoService.generarGrafica(reporteService.getReporteById(id)));
    }
    @GetMapping("/{id}/grafica-eventos")
    public ResponseEntity<byte[]> getGraficaEventos(@PathVariable("id") Long id,
        @RequestParam(value="pagina",defaultValue="1") int pagina) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
            .body(reporteDocumentoService.generarGraficaEventos(reporteService.getReporteById(id),pagina));
    }
    @PostMapping("/generar")
    public ResponseEntity<?> generarReporte(@Valid @RequestBody GenerarReporteRequestDto r) {
        return ResponseEntity.status(201).body(reporteService.generarReporte(r));
    }
    @GetMapping("/{id}")
    public ResponseEntity<?> getReporteById(@PathVariable("id") Long id) { return ResponseEntity.ok(reporteService.getReporteById(id)); }
    @GetMapping
    public ResponseEntity<?> buscarReportes(@RequestParam(value="idTipo",required=false) Long idTipo,
        @RequestParam(value="fechaDesde",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @RequestParam(value="fechaHasta",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
        @RequestParam(value="estatus",defaultValue="1") Integer estatus) {
        var lista=reporteService.buscarReportes(idTipo,fechaDesde,fechaHasta,estatus);
        return ResponseEntity.ok(lista.isEmpty()?Map.of("mensaje","No hay reportes con los filtros indicados"):lista);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteReporte(@PathVariable("id") Long id) {
        reporteService.deleteReporte(id);return ResponseEntity.ok(Map.of("mensaje","Reporte eliminado correctamente"));
    }
    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<?> reactivarReporte(@PathVariable("id") Long id) {return ResponseEntity.ok(reporteService.reactivarReporte(id));}
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> manejarError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("mensaje",
                ex.getReason() == null ? "No se pudo completar la solicitud" : ex.getReason()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> validar(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(Map.of("mensaje", "Revisa los datos enviados", "errores", errores));
    }
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<?> formato(Exception ex) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", "Revisa el JSON y los parámetros enviados"));
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflicto(DataIntegrityViolationException ex) {
        return ResponseEntity.status(409).body(Map.of("mensaje", "Los datos entran en conflicto con un registro existente"));
    }
}

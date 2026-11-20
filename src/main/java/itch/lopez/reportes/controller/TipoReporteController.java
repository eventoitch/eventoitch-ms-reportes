package itch.lopez.reportes.controller;

import java.util.*;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import itch.lopez.reportes.dto.*;
import itch.lopez.reportes.service.*;

@RestController
@RequestMapping("/api/tipos-reporte")
@AllArgsConstructor
public class TipoReporteController {
    private TipoReporteService tipoReporteService;
    @PostMapping
    public ResponseEntity<?> createTipoReporte(@Valid @RequestBody TipoReporteRequestDto r) {
        return ResponseEntity.status(201).body(tipoReporteService.createTipoReporte(r));
    }
    @GetMapping
    public ResponseEntity<?> getAllTipoReporte(@RequestParam(value="estatus", defaultValue="1") Integer estatus) {
        var lista = tipoReporteService.getAllTipoReporte(estatus);
        return ResponseEntity.ok(lista.isEmpty() ? Map.of("mensaje", "No hay tipos con el estatus solicitado") : lista);
    }
    @GetMapping("/{id}")
    public ResponseEntity<?> getTipoReporteById(@PathVariable("id") Long id) { return ResponseEntity.ok(tipoReporteService.getTipoReporteById(id)); }
    @PutMapping("/{id}")
    public ResponseEntity<?> updateTipoReporte(@PathVariable("id") Long id, @Valid @RequestBody TipoReporteRequestDto r) {
        return ResponseEntity.ok(tipoReporteService.updateTipoReporte(id, r));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTipoReporte(@PathVariable("id") Long id) {
        tipoReporteService.deleteTipoReporte(id); return ResponseEntity.ok(Map.of("mensaje", "Tipo de reporte eliminado correctamente"));
    }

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

package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.Service.CaixaService;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/caixa")
public class CaixaController {
    private final CaixaService service;

    public CaixaController(CaixaService service) { this.service = service; }

    @GetMapping
    public CaixaService.Extrato consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.consultar(dataInicio, dataFim, page, size);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, String>> parametroInvalido() {
        return ResponseEntity.badRequest().body(Map.of("message", "Parâmetro inválido."));
    }
}

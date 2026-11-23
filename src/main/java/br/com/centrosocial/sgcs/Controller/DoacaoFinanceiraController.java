package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.Financeiro.DoacaoFinanceiraDTO.*;
import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira.*;
import br.com.centrosocial.sgcs.Service.DoacaoFinanceiraService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/doacoes-financeiras")
public class DoacaoFinanceiraController {
    private final DoacaoFinanceiraService service;

    public DoacaoFinanceiraController(DoacaoFinanceiraService service) { this.service = service; }

    @GetMapping
    public Pagina listar(@RequestParam(required = false) String busca,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) TipoDoador tipoDoador, @RequestParam(required = false) FormaRecebimento formaRecebimento,
            @RequestParam(required = false) Situacao situacao, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.listar(busca, dataInicio, dataFim, tipoDoador, formaRecebimento, situacao, page, size);
    }

    @GetMapping("/doadores")
    public List<Doador> buscarDoadores(@RequestParam TipoDoador tipo, @RequestParam(required = false) String busca) {
        return service.buscarDoadores(tipo, busca);
    }

    @GetMapping("/{id}")
    public Detalhe consultar(@PathVariable Long id) { return service.consultar(id); }

    @PostMapping
    public ResponseEntity<Detalhe> registrar(@Valid @RequestBody Cadastro dados,
            @RequestHeader(name = "Idempotency-Key", required = false) String chave, @AuthenticationPrincipal Jwt jwt) {
        var resultado = service.registrar(dados, chave, ator(jwt));
        return ResponseEntity.status(resultado.criado() ? HttpStatus.CREATED : HttpStatus.OK).body(resultado.detalhe());
    }

    @PostMapping("/{id}/estorno")
    public Detalhe estornar(@PathVariable Long id, @Valid @RequestBody Estorno dados, @AuthenticationPrincipal Jwt jwt) {
        return service.estornar(id, dados.justificativa(), ator(jwt));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class})
    ResponseEntity<java.util.Map<String, String>> parametroInvalido() {
        return ResponseEntity.badRequest().body(java.util.Map.of("message", "Parâmetro inválido ou ausente."));
    }

    private static Long ator(Jwt jwt) { return ((Number) jwt.getClaim("pessoaId")).longValue(); }
}

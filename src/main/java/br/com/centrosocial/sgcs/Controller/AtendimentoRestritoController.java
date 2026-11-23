package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoAtualizacaoRequest;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoCadastroRequest;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoResumoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoVersaoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AuditoriaAtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.PaginaResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.PessoaAtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentosPorPessoaResponse;
import br.com.centrosocial.sgcs.Service.AtendimentoRestritoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/atendimentos-restritos")
public class AtendimentoRestritoController {
    private final AtendimentoRestritoService service;

    public AtendimentoRestritoController(AtendimentoRestritoService service) {
        this.service = service;
    }

    @GetMapping
    public PaginaResponse<AtendimentoRestritoResumoResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return service.listar(busca, dataInicio, dataFim, page, size);
    }

    @GetMapping("/agrupados")
    public PaginaResponse<AtendimentosPorPessoaResponse> listarAgrupados(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return service.listarAgrupados(busca, dataInicio, dataFim, page, size);
    }

    @GetMapping("/pessoas/{pessoaId}/historico")
    public PaginaResponse<AtendimentoRestritoResumoResponse> listarHistorico(
            @PathVariable Long pessoaId,
            @RequestParam(defaultValue = "false") boolean antigosPrimeiro,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return service.listarHistorico(pessoaId, antigosPrimeiro, page, size);
    }

    @GetMapping("/pessoas")
    public List<PessoaAtendimentoRestritoResponse> buscarPessoas(
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "20") int limit) {
        return service.buscarPessoas(busca, limit);
    }

    @GetMapping("/{id}")
    public AtendimentoRestritoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/{id}/versoes")
    public List<AtendimentoRestritoVersaoResponse> listarVersoes(@PathVariable Long id) {
        return service.listarVersoes(id);
    }

    @GetMapping("/{id}/auditoria")
    public List<AuditoriaAtendimentoRestritoResponse> listarAuditoria(@PathVariable Long id) {
        return service.listarAuditoria(id);
    }

    @PostMapping
    public ResponseEntity<AtendimentoRestritoResponse> cadastrar(
            @Valid @RequestBody AtendimentoRestritoCadastroRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal Jwt jwt) {
        var result = service.cadastrar(request, idempotencyKey, usuarioId(jwt));
        return ResponseEntity.status(result.criado() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.atendimento());
    }

    @PutMapping("/{id}")
    public AtendimentoRestritoResponse atualizar(@PathVariable Long id,
                                                  @Valid @RequestBody AtendimentoRestritoAtualizacaoRequest request,
                                                  @AuthenticationPrincipal Jwt jwt) {
        return service.atualizar(id, request, usuarioId(jwt));
    }

    private Long usuarioId(Jwt jwt) {
        return ((Number) jwt.getClaim("pessoaId")).longValue();
    }
}

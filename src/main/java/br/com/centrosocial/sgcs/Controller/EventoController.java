package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.Agenda.EventoRequest;
import br.com.centrosocial.sgcs.DTO.Agenda.EventoResponse;
import br.com.centrosocial.sgcs.Models.Agenda.TipoEvento;
import br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento;
import br.com.centrosocial.sgcs.Service.EventoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {
    private final EventoService eventoService;

    public EventoController(EventoService eventoService) {
        this.eventoService = eventoService;
    }

    @GetMapping
    public List<EventoResponse> listar(@AuthenticationPrincipal Jwt jwt,
                                       @RequestParam(required = false) String busca,
                                       @RequestParam(required = false) TipoEvento tipo,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
                                       @RequestParam(required = false) Boolean status,
                                       @RequestParam(required = false) VisibilidadeEvento visibilidade) {
        return eventoService.listar(usuarioId(jwt), busca, tipo, dataInicio, dataFim, status, visibilidade);
    }

    @GetMapping("/{id}")
    public EventoResponse buscar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return eventoService.buscarPorId(id, usuarioId(jwt));
    }

    @PostMapping
    public ResponseEntity<EventoResponse> cadastrar(@Valid @RequestBody EventoRequest request,
                                                     @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventoService.cadastrar(request, usuarioId(jwt)));
    }

    @PutMapping("/{id}")
    public EventoResponse atualizar(@PathVariable Long id, @Valid @RequestBody EventoRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return eventoService.atualizar(id, request, usuarioId(jwt));
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        eventoService.inativar(id, usuarioId(jwt));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        eventoService.reativar(id, usuarioId(jwt));
        return ResponseEntity.noContent().build();
    }

    private Long usuarioId(Jwt jwt) {
        return ((Number) jwt.getClaim("pessoaId")).longValue();
    }
}

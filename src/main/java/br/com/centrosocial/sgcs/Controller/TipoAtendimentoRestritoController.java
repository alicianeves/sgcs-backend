package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.TipoAtendimentoRestritoRequest;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.TipoAtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.Service.TipoAtendimentoRestritoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-atendimento-restrito")
public class TipoAtendimentoRestritoController {
    private final TipoAtendimentoRestritoService service;

    public TipoAtendimentoRestritoController(TipoAtendimentoRestritoService service) {
        this.service = service;
    }

    @GetMapping
    public List<TipoAtendimentoRestritoResponse> listar(@RequestParam(required = false) String busca,
                                                        @RequestParam(required = false) Boolean status) {
        return service.listar(busca, status);
    }

    @GetMapping("/{id}")
    public TipoAtendimentoRestritoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<TipoAtendimentoRestritoResponse> cadastrar(
            @Valid @RequestBody TipoAtendimentoRestritoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cadastrar(request));
    }

    @PutMapping("/{id}")
    public TipoAtendimentoRestritoResponse atualizar(@PathVariable Long id,
                                                      @Valid @RequestBody TipoAtendimentoRestritoRequest request) {
        return service.atualizar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        service.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long id) {
        service.reativar(id);
        return ResponseEntity.noContent().build();
    }
}

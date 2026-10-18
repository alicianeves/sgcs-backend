package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.ProjetoReviver.OficinaRequest;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.OficinaResponse;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.OficinaResumoResponse;
import br.com.centrosocial.sgcs.Service.OficinaService;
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
@RequestMapping("/api/oficinas")
public class OficinaController {
    private final OficinaService oficinaService;

    public OficinaController(OficinaService oficinaService) {
        this.oficinaService = oficinaService;
    }

    @GetMapping
    public List<OficinaResumoResponse> listar(@RequestParam(required = false) String busca,
                                               @RequestParam(required = false) Boolean status,
                                               @RequestParam(required = false) Boolean participacaoObrigatoria) {
        return oficinaService.listar(busca, status, participacaoObrigatoria);
    }

    @GetMapping("/{id}")
    public OficinaResponse buscarPorId(@PathVariable Long id) {
        return oficinaService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<OficinaResponse> cadastrar(@Valid @RequestBody OficinaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(oficinaService.cadastrar(request));
    }

    @PutMapping("/{id}")
    public OficinaResponse atualizar(@PathVariable Long id, @Valid @RequestBody OficinaRequest request) {
        return oficinaService.atualizar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        oficinaService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long id) {
        oficinaService.reativar(id);
        return ResponseEntity.noContent().build();
    }
}

package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.ProjetoReviver.TurmaRequest;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.TurmaResponse;
import br.com.centrosocial.sgcs.Service.TurmaService;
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
@RequestMapping("/api/oficinas/{oficinaId}/turmas")
public class TurmaController {
    private final TurmaService turmaService;

    public TurmaController(TurmaService turmaService) {
        this.turmaService = turmaService;
    }

    @GetMapping
    public List<TurmaResponse> listar(@PathVariable Long oficinaId,
                                      @RequestParam(required = false) String busca,
                                      @RequestParam(required = false) Boolean status) {
        return turmaService.listar(oficinaId, busca, status);
    }

    @GetMapping("/{turmaId}")
    public TurmaResponse buscar(@PathVariable Long oficinaId, @PathVariable Long turmaId) {
        return turmaService.buscarPorId(oficinaId, turmaId);
    }

    @PostMapping
    public ResponseEntity<TurmaResponse> cadastrar(@PathVariable Long oficinaId,
                                                    @Valid @RequestBody TurmaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(turmaService.cadastrar(oficinaId, request));
    }

    @PutMapping("/{turmaId}")
    public TurmaResponse atualizar(@PathVariable Long oficinaId, @PathVariable Long turmaId,
                                   @Valid @RequestBody TurmaRequest request) {
        return turmaService.atualizar(oficinaId, turmaId, request);
    }

    @PatchMapping("/{turmaId}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long oficinaId, @PathVariable Long turmaId) {
        turmaService.inativar(oficinaId, turmaId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{turmaId}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long oficinaId, @PathVariable Long turmaId) {
        turmaService.reativar(oficinaId, turmaId);
        return ResponseEntity.noContent().build();
    }
}

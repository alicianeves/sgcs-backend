package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaAtualizacaoRequest;
import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaCadastroRequest;
import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaResponse;
import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaResumoResponse;
import br.com.centrosocial.sgcs.Service.DespesaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/despesas")
public class DespesaController {
    private final DespesaService despesaService;

    public DespesaController(DespesaService despesaService) {
        this.despesaService = despesaService;
    }

    @GetMapping
    public List<DespesaResumoResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) Long tipoDespesaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataVencimentoInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataVencimentoFim,
            @RequestParam(required = false) Boolean status) {
        return despesaService.listar(busca, tipoDespesaId, dataVencimentoInicio, dataVencimentoFim, status);
    }

    @GetMapping("/{id}")
    public DespesaResponse buscarPorId(@PathVariable Long id) {
        return despesaService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<DespesaResponse> cadastrar(@Valid @RequestBody DespesaCadastroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(despesaService.cadastrar(request));
    }

    @PutMapping("/{id}")
    public DespesaResponse atualizar(@PathVariable Long id,
                                     @Valid @RequestBody DespesaAtualizacaoRequest request) {
        return despesaService.atualizar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        despesaService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long id) {
        despesaService.reativar(id);
        return ResponseEntity.noContent().build();
    }
}

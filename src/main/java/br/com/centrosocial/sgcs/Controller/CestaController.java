package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaAtualizacaoRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaCadastroRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaResponse;
import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaResumoResponse;
import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.SubtipoCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;
import br.com.centrosocial.sgcs.Service.CestaService;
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
@RequestMapping("/api/cestas")
public class CestaController {
    private final CestaService cestaService;

    public CestaController(CestaService cestaService) {
        this.cestaService = cestaService;
    }

    @GetMapping
    public List<CestaResumoResponse> listar(@RequestParam(required = false) String busca,
                                            @RequestParam(required = false) ModalidadeCesta modalidade,
                                            @RequestParam(required = false) TamanhoCesta tamanho,
                                            @RequestParam(required = false) SubtipoCesta subtipo,
                                            @RequestParam(required = false) Boolean status) {
        return cestaService.listar(busca, modalidade, tamanho, subtipo, status);
    }

    @GetMapping("/{id}")
    public CestaResponse buscarPorId(@PathVariable Long id) {
        return cestaService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<CestaResponse> cadastrar(@Valid @RequestBody CestaCadastroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cestaService.cadastrar(request));
    }

    @PutMapping("/{id}")
    public CestaResponse atualizar(@PathVariable Long id, @Valid @RequestBody CestaAtualizacaoRequest request) {
        return cestaService.atualizar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        cestaService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long id) {
        cestaService.reativar(id);
        return ResponseEntity.noContent().build();
    }
}

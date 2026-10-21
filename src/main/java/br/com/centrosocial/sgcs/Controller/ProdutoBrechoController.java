package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.Brecho.ProdutoBrechoRequest;
import br.com.centrosocial.sgcs.DTO.Brecho.ProdutoBrechoResponse;
import br.com.centrosocial.sgcs.Models.Brecho.CategoriaProdutoBrecho;
import br.com.centrosocial.sgcs.Service.ProdutoBrechoService;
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
@RequestMapping("/api/brecho/produtos")
public class ProdutoBrechoController {
    private final ProdutoBrechoService produtoBrechoService;

    public ProdutoBrechoController(ProdutoBrechoService produtoBrechoService) {
        this.produtoBrechoService = produtoBrechoService;
    }

    @GetMapping
    public List<ProdutoBrechoResponse> listar(@RequestParam(required = false) String busca,
                                              @RequestParam(required = false) CategoriaProdutoBrecho categoria,
                                              @RequestParam(required = false) Boolean status,
                                              @RequestParam(required = false) Boolean disponivel) {
        return produtoBrechoService.listar(busca, categoria, status, disponivel);
    }

    @GetMapping("/{id}")
    public ProdutoBrechoResponse buscarPorId(@PathVariable Long id) {
        return produtoBrechoService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<ProdutoBrechoResponse> cadastrar(@Valid @RequestBody ProdutoBrechoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(produtoBrechoService.cadastrar(request));
    }

    @PutMapping("/{id}")
    public ProdutoBrechoResponse atualizar(@PathVariable Long id,
                                            @Valid @RequestBody ProdutoBrechoRequest request) {
        return produtoBrechoService.atualizar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        produtoBrechoService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable Long id) {
        produtoBrechoService.reativar(id);
        return ResponseEntity.noContent().build();
    }
}

package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.ProjetoReviver.TurmaResponse;
import br.com.centrosocial.sgcs.Service.TurmaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/turmas")
public class TurmaConsultaController {
    private final TurmaService turmaService;

    public TurmaConsultaController(TurmaService turmaService) {
        this.turmaService = turmaService;
    }

    @GetMapping
    public List<TurmaResponse> listar(@RequestParam(required = false) String busca,
                                      @RequestParam(required = false) Long oficinaId,
                                      @RequestParam(required = false) Boolean status) {
        return turmaService.listarTodas(busca, oficinaId, status);
    }

    @GetMapping("/{id}")
    public TurmaResponse buscar(@PathVariable Long id) {
        return turmaService.buscarPorId(id);
    }
}

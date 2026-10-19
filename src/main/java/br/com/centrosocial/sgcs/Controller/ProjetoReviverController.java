package br.com.centrosocial.sgcs.Controller;

import br.com.centrosocial.sgcs.DTO.ProjetoReviver.InstrutorResumoResponse;
import br.com.centrosocial.sgcs.Service.TurmaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projeto-reviver")
public class ProjetoReviverController {
    private final TurmaService turmaService;

    public ProjetoReviverController(TurmaService turmaService) {
        this.turmaService = turmaService;
    }

    @GetMapping("/instrutores")
    public List<InstrutorResumoResponse> listarInstrutores(@RequestParam(required = false) String busca) {
        return turmaService.listarInstrutores(busca);
    }
}

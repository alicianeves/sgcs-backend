package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.ProjetoReviver.OficinaRequest;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.OficinaResponse;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.OficinaResumoResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.ProjetoReviver.Oficina;
import br.com.centrosocial.sgcs.Repository.OficinaRepository;
import br.com.centrosocial.sgcs.Repository.TurmaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OficinaService {
    private final OficinaRepository oficinaRepository;
    private final TurmaRepository turmaRepository;
    private final TurmaService turmaService;

    public OficinaService(OficinaRepository oficinaRepository, TurmaRepository turmaRepository,
                          TurmaService turmaService) {
        this.oficinaRepository = oficinaRepository;
        this.turmaRepository = turmaRepository;
        this.turmaService = turmaService;
    }

    @Transactional(readOnly = true)
    public List<OficinaResumoResponse> listar(String busca, Boolean status, Boolean participacaoObrigatoria) {
        return oficinaRepository.buscar(normalizar(busca), status, participacaoObrigatoria)
                .stream().map(this::toResumo).toList();
    }

    @Transactional(readOnly = true)
    public OficinaResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public OficinaResponse cadastrar(OficinaRequest request) {
        String nome = request.nome().trim();
        validarNomeUnico(nome, null);

        Oficina oficina = new Oficina();
        oficina.setNome(nome);
        oficina.setDescricao(normalizar(request.descricao()));
        oficina.setParticipacaoObrigatoria(request.participacaoObrigatoria());
        oficina.setStatus(true);
        oficina.setDataCriacao(LocalDateTime.now());
        oficina.setDataInativacao(null);
        return toResponse(oficinaRepository.save(oficina));
    }

    @Transactional
    public OficinaResponse atualizar(Long id, OficinaRequest request) {
        Oficina oficina = buscar(id);
        String nome = request.nome().trim();
        validarNomeUnico(nome, id);

        oficina.setNome(nome);
        oficina.setDescricao(normalizar(request.descricao()));
        oficina.setParticipacaoObrigatoria(request.participacaoObrigatoria());
        return toResponse(oficinaRepository.save(oficina));
    }

    @Transactional
    public void inativar(Long id) {
        Oficina oficina = buscar(id);
        if (!oficina.isStatus()) return;

        // A validação de turmas ativas será conectada quando o domínio Turma existir.
        if (turmaRepository.existsByOficinaIdAndStatusTrue(id))
            throw new BusinessException("Inative as turmas ativas antes de inativar a oficina.");
        oficina.setStatus(false);
        oficina.setDataInativacao(LocalDateTime.now());
        oficinaRepository.save(oficina);
    }

    @Transactional
    public void reativar(Long id) {
        Oficina oficina = buscar(id);
        if (oficina.isStatus()) return;

        oficina.setStatus(true);
        oficina.setDataInativacao(null);
        oficinaRepository.save(oficina);
    }

    private Oficina buscar(Long id) {
        return oficinaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Oficina não encontrada."));
    }

    private void validarNomeUnico(String nome, Long id) {
        boolean existente = id == null
                ? oficinaRepository.existsByNomeIgnoreCase(nome)
                : oficinaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id);
        if (existente) throw new ConflictException("Nome de oficina já cadastrado.");
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private OficinaResumoResponse toResumo(Oficina oficina) {
        return new OficinaResumoResponse(oficina.getId(), oficina.getNome(), oficina.getDescricao(),
                oficina.isParticipacaoObrigatoria(), oficina.isStatus(), turmaRepository.countByOficinaId(oficina.getId()),
                oficina.getDataCriacao(), oficina.getDataInativacao());
    }

    private OficinaResponse toResponse(Oficina oficina) {
        return new OficinaResponse(oficina.getId(), oficina.getNome(), oficina.getDescricao(),
                oficina.isParticipacaoObrigatoria(), oficina.isStatus(), turmaRepository.countByOficinaId(oficina.getId()),
                oficina.getDataCriacao(), oficina.getDataInativacao(),
                turmaRepository.buscar(oficina.getId(), null, null).stream().map(turmaService::toResponse).toList());
    }
}

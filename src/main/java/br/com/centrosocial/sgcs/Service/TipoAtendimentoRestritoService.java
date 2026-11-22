package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.TipoAtendimentoRestritoRequest;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.TipoAtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.TipoAtendimentoRestrito;
import br.com.centrosocial.sgcs.Repository.TipoAtendimentoRestritoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class TipoAtendimentoRestritoService {
    private final TipoAtendimentoRestritoRepository repository;
    private final Clock institutionalClock;

    public TipoAtendimentoRestritoService(TipoAtendimentoRestritoRepository repository, Clock institutionalClock) {
        this.repository = repository;
        this.institutionalClock = institutionalClock;
    }

    @Transactional(readOnly = true)
    public List<TipoAtendimentoRestritoResponse> listar(String busca, Boolean status) {
        return repository.buscar(normalizarOpcional(busca), status).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TipoAtendimentoRestritoResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public TipoAtendimentoRestritoResponse cadastrar(TipoAtendimentoRestritoRequest request) {
        String nome = normalizarObrigatorio(request.nome());
        String chave = chave(nome);
        if (repository.findByChaveNormalizada(chave).isPresent()) {
            throw new ConflictException("Já existe um tipo de atendimento confidencial com este nome.");
        }

        TipoAtendimentoRestrito tipo = new TipoAtendimentoRestrito();
        preencher(tipo, request, nome, chave);
        tipo.setStatus(true);
        tipo.setDataCriacao(LocalDateTime.now(institutionalClock));
        return toResponse(repository.save(tipo));
    }

    @Transactional
    public TipoAtendimentoRestritoResponse atualizar(Long id, TipoAtendimentoRestritoRequest request) {
        TipoAtendimentoRestrito tipo = buscarEntidade(id);
        String nome = normalizarObrigatorio(request.nome());
        String chave = chave(nome);
        if (repository.existsByChaveNormalizadaAndIdNot(chave, id)) {
            throw new ConflictException("Já existe um tipo de atendimento confidencial com este nome.");
        }
        preencher(tipo, request, nome, chave);
        return toResponse(repository.save(tipo));
    }

    @Transactional
    public void inativar(Long id) {
        TipoAtendimentoRestrito tipo = buscarEntidade(id);
        if (tipo.isStatus()) {
            tipo.setStatus(false);
            tipo.setDataInativacao(LocalDateTime.now(institutionalClock));
            repository.save(tipo);
        }
    }

    @Transactional
    public void reativar(Long id) {
        TipoAtendimentoRestrito tipo = buscarEntidade(id);
        if (!tipo.isStatus()) {
            tipo.setStatus(true);
            tipo.setDataInativacao(null);
            repository.save(tipo);
        }
    }

    TipoAtendimentoRestrito buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de atendimento confidencial não encontrado."));
    }

    public TipoAtendimentoRestritoResponse toResponse(TipoAtendimentoRestrito tipo) {
        return new TipoAtendimentoRestritoResponse(tipo.getId(), tipo.getNome(), tipo.getDescricao(),
                tipo.isStatus(), tipo.getDataCriacao(), tipo.getDataInativacao());
    }

    private void preencher(TipoAtendimentoRestrito tipo, TipoAtendimentoRestritoRequest request,
                           String nome, String chaveNormalizada) {
        tipo.setNome(nome);
        tipo.setChaveNormalizada(chaveNormalizada);
        tipo.setDescricao(normalizarOpcional(request.descricao()));
    }

    private String normalizarObrigatorio(String value) {
        String normalized = normalizarOpcional(value);
        if (normalized == null) {
            throw new IllegalArgumentException("O nome é obrigatório.");
        }
        return normalized;
    }

    private String normalizarOpcional(String value) {
        if (value == null) return null;
        String normalized = value.trim().replaceAll("\\s+", " ");
        return normalized.isEmpty() ? null : normalized;
    }

    private String chave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }
}

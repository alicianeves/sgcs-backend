package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.Financeiro.TipoDespesaRequest;
import br.com.centrosocial.sgcs.DTO.Financeiro.TipoDespesaResponse;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Financeiro.TipoDespesa;
import br.com.centrosocial.sgcs.Repository.TipoDespesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TipoDespesaService {
    private final TipoDespesaRepository tipoDespesaRepository;

    public TipoDespesaService(TipoDespesaRepository tipoDespesaRepository) {
        this.tipoDespesaRepository = tipoDespesaRepository;
    }

    @Transactional(readOnly = true)
    public List<TipoDespesaResponse> listar(String busca, Boolean status) {
        String termo = normalizar(busca);
        return tipoDespesaRepository.buscar(termo, status).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TipoDespesaResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public TipoDespesaResponse cadastrar(TipoDespesaRequest request) {
        String nome = request.nome().trim();
        validarNomeUnico(nome, null);

        TipoDespesa tipoDespesa = new TipoDespesa();
        tipoDespesa.setNome(nome);
        tipoDespesa.setDescricao(normalizar(request.descricao()));
        tipoDespesa.setStatus(true);
        tipoDespesa.setDataCriacao(LocalDateTime.now());
        tipoDespesa.setDataInativacao(null);
        return toResponse(tipoDespesaRepository.save(tipoDespesa));
    }

    @Transactional
    public TipoDespesaResponse atualizar(Long id, TipoDespesaRequest request) {
        TipoDespesa tipoDespesa = buscar(id);
        String nome = request.nome().trim();
        validarNomeUnico(nome, id);

        tipoDespesa.setNome(nome);
        tipoDespesa.setDescricao(normalizar(request.descricao()));
        return toResponse(tipoDespesaRepository.save(tipoDespesa));
    }

    @Transactional
    public void inativar(Long id) {
        TipoDespesa tipoDespesa = buscar(id);
        if (!tipoDespesa.isStatus()) return;
        tipoDespesa.setStatus(false);
        tipoDespesa.setDataInativacao(LocalDateTime.now());
        tipoDespesaRepository.save(tipoDespesa);
    }

    @Transactional
    public void reativar(Long id) {
        TipoDespesa tipoDespesa = buscar(id);
        if (tipoDespesa.isStatus()) return;
        tipoDespesa.setStatus(true);
        tipoDespesa.setDataInativacao(null);
        tipoDespesaRepository.save(tipoDespesa);
    }

    private TipoDespesa buscar(Long id) {
        return tipoDespesaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de despesa não encontrado."));
    }

    private void validarNomeUnico(String nome, Long id) {
        boolean existente = id == null
                ? tipoDespesaRepository.existsByNomeIgnoreCase(nome)
                : tipoDespesaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id);
        if (existente) throw new ConflictException("Nome de tipo de despesa já cadastrado.");
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private TipoDespesaResponse toResponse(TipoDespesa tipoDespesa) {
        return new TipoDespesaResponse(tipoDespesa.getId(), tipoDespesa.getNome(), tipoDespesa.getDescricao(),
                tipoDespesa.isStatus(), tipoDespesa.getDataCriacao(), tipoDespesa.getDataInativacao());
    }
}

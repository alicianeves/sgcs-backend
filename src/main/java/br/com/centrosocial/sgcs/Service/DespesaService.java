package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaAtualizacaoRequest;
import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaCadastroRequest;
import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaResponse;
import br.com.centrosocial.sgcs.DTO.Financeiro.DespesaResumoResponse;
import br.com.centrosocial.sgcs.DTO.Financeiro.TipoDespesaVinculadoResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Financeiro.Despesa;
import br.com.centrosocial.sgcs.Models.Financeiro.TipoDespesa;
import br.com.centrosocial.sgcs.Repository.DespesaRepository;
import br.com.centrosocial.sgcs.Repository.TipoDespesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DespesaService {
    private final DespesaRepository despesaRepository;
    private final TipoDespesaRepository tipoDespesaRepository;

    public DespesaService(DespesaRepository despesaRepository, TipoDespesaRepository tipoDespesaRepository) {
        this.despesaRepository = despesaRepository;
        this.tipoDespesaRepository = tipoDespesaRepository;
    }

    @Transactional(readOnly = true)
    public List<DespesaResumoResponse> listar(String busca, Long tipoDespesaId, LocalDate dataInicio,
                                               LocalDate dataFim, Boolean status) {
        validarPeriodo(dataInicio, dataFim);
        return despesaRepository.buscar(normalizarOpcional(busca), tipoDespesaId, dataInicio, dataFim, status)
                .stream().map(this::toResumo).toList();
    }

    @Transactional(readOnly = true)
    public DespesaResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public DespesaResponse cadastrar(DespesaCadastroRequest request) {
        TipoDespesa tipoDespesa = buscarTipo(request.tipoDespesaId());
        validarTipoAtivo(tipoDespesa);

        Despesa despesa = new Despesa();
        aplicar(despesa, request.descricao(), tipoDespesa, request.valor(), request.dataVencimento(),
                request.observacoes());
        despesa.setStatus(true);
        despesa.setDataCriacao(LocalDateTime.now());
        despesa.setDataInativacao(null);
        return toResponse(despesaRepository.save(despesa));
    }

    @Transactional
    public DespesaResponse atualizar(Long id, DespesaAtualizacaoRequest request) {
        Despesa despesa = buscar(id);
        TipoDespesa tipoDespesa = buscarTipo(request.tipoDespesaId());
        boolean mudouTipo = !despesa.getTipoDespesa().getId().equals(tipoDespesa.getId());
        if (mudouTipo) validarTipoAtivo(tipoDespesa);

        aplicar(despesa, request.descricao(), tipoDespesa, request.valor(), request.dataVencimento(),
                request.observacoes());
        return toResponse(despesaRepository.save(despesa));
    }

    @Transactional
    public void inativar(Long id) {
        Despesa despesa = buscar(id);
        if (!despesa.isStatus()) return;
        despesa.setStatus(false);
        despesa.setDataInativacao(LocalDateTime.now());
        despesaRepository.save(despesa);
    }

    @Transactional
    public void reativar(Long id) {
        Despesa despesa = buscar(id);
        if (despesa.isStatus()) return;
        despesa.setStatus(true);
        despesa.setDataInativacao(null);
        despesaRepository.save(despesa);
    }

    private void aplicar(Despesa despesa, String descricao, TipoDespesa tipoDespesa, BigDecimal valor,
                         LocalDate dataVencimento, String observacoes) {
        despesa.setDescricao(normalizarTexto(descricao));
        despesa.setTipoDespesa(tipoDespesa);
        despesa.setValor(valor);
        despesa.setDataVencimento(dataVencimento);
        despesa.setObservacoes(normalizarOpcional(observacoes));
    }

    private Despesa buscar(Long id) {
        return despesaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Despesa não encontrada."));
    }

    private TipoDespesa buscarTipo(Long id) {
        return tipoDespesaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de despesa não encontrado."));
    }

    private void validarTipoAtivo(TipoDespesa tipoDespesa) {
        if (!tipoDespesa.isStatus()) {
            throw new BusinessException("Selecione um tipo de despesa ativo.");
        }
    }

    private void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final.");
        }
    }

    private String normalizarTexto(String valor) {
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : normalizarTexto(valor);
    }

    private TipoDespesaVinculadoResponse toTipo(TipoDespesa tipo) {
        return new TipoDespesaVinculadoResponse(tipo.getId(), tipo.getNome(), tipo.isStatus());
    }

    private DespesaResumoResponse toResumo(Despesa despesa) {
        return new DespesaResumoResponse(despesa.getId(), despesa.getDescricao(), toTipo(despesa.getTipoDespesa()),
                despesa.getValor(), despesa.getDataVencimento(), despesa.isStatus(), despesa.getDataCriacao(),
                despesa.getDataInativacao());
    }

    private DespesaResponse toResponse(Despesa despesa) {
        return new DespesaResponse(despesa.getId(), despesa.getDescricao(), toTipo(despesa.getTipoDespesa()),
                despesa.getValor(), despesa.getDataVencimento(), despesa.getObservacoes(), despesa.isStatus(),
                despesa.getDataCriacao(), despesa.getDataInativacao());
    }
}

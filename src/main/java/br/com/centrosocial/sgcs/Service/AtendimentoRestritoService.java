package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoAtualizacaoRequest;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoCadastroRequest;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoResumoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentoRestritoVersaoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AuditoriaAtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.PaginaResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.PessoaAtendimentoRestritoResponse;
import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentosPorPessoaResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestrito;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestritoVersao;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AuditoriaAtendimentoRestrito;
import br.com.centrosocial.sgcs.Models.Familia.Familia;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Repository.AtendimentoRestritoRepository;
import br.com.centrosocial.sgcs.Repository.AtendimentoRestritoVersaoRepository;
import br.com.centrosocial.sgcs.Repository.AuditoriaAtendimentoRestritoRepository;
import br.com.centrosocial.sgcs.Repository.FisicaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class AtendimentoRestritoService {
    private static final int MAX_PAGE_SIZE = 100;

    private final AtendimentoRestritoRepository repository;
    private final AtendimentoRestritoVersaoRepository versaoRepository;
    private final AuditoriaAtendimentoRestritoRepository auditoriaRepository;
    private final FisicaRepository fisicaRepository;
    private final ConfidentialDataCryptoService cryptoService;
    private final Clock institutionalClock;

    public AtendimentoRestritoService(AtendimentoRestritoRepository repository,
                                      AtendimentoRestritoVersaoRepository versaoRepository,
                                      AuditoriaAtendimentoRestritoRepository auditoriaRepository,
                                      FisicaRepository fisicaRepository,
                                      ConfidentialDataCryptoService cryptoService,
                                      Clock institutionalClock) {
        this.repository = repository;
        this.versaoRepository = versaoRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.fisicaRepository = fisicaRepository;
        this.cryptoService = cryptoService;
        this.institutionalClock = institutionalClock;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<AtendimentoRestritoResumoResponse> listar(String busca,
                                                                    LocalDate dataInicio, LocalDate dataFim,
                                                                    int page, int size) {
        validarPaginacao(page, size);
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime inicio = dataInicio == null ? null : dataInicio.atStartOfDay();
        LocalDateTime fimExclusivo = dataFim == null ? null : dataFim.plusDays(1).atStartOfDay();
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("dataHoraAtendimento"), Sort.Order.desc("id")));
        Page<AtendimentoRestritoResumoResponse> result = repository
                .buscar(normalizarBusca(busca), inicio, fimExclusivo, pageable)
                .map(this::toResumo);
        return PaginaResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<AtendimentosPorPessoaResponse> listarAgrupados(
            String busca, LocalDate dataInicio, LocalDate dataFim, int page, int size) {
        validarPaginacao(page, size);
        validarPeriodo(dataInicio, dataFim);
        return PaginaResponse.from(repository.buscarAgrupados(normalizarBusca(busca),
                dataInicio == null ? null : dataInicio.atStartOfDay(),
                dataFim == null ? null : dataFim.plusDays(1).atStartOfDay(), PageRequest.of(page, size)));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<AtendimentoRestritoResumoResponse> listarHistorico(
            Long pessoaId, boolean antigosPrimeiro, int page, int size) {
        validarPaginacao(page, size);
        if (!fisicaRepository.existsById(pessoaId)) {
            throw new ResourceNotFoundException("Pessoa Física não encontrada.");
        }
        Sort.Direction direcao = antigosPrimeiro ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(page, size, Sort.by(direcao, "dataHoraAtendimento", "id"));
        return PaginaResponse.from(repository.buscarHistorico(pessoaId, pageable).map(this::toResumo));
    }

    private void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final.");
        }
    }

    @Transactional(readOnly = true)
    public List<PessoaAtendimentoRestritoResponse> buscarPessoas(String busca, int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("O limite deve estar entre 1 e 100.");
        }
        String termo = normalizarBusca(busca);
        String documento = termo == null ? null : termo.replaceAll("\\D", "");
        if (documento != null && documento.isEmpty()) documento = null;
        return fisicaRepository.buscarElegiveisAtendimentoRestrito(termo, documento,
                        PageRequest.of(0, limit)).getContent().stream().map(this::toPessoa).toList();
    }

    @Transactional(readOnly = true)
    public AtendimentoRestritoResponse buscarPorId(Long id) {
        return toResponse(buscarDetalhado(id));
    }

    @Transactional(readOnly = true)
    public List<AtendimentoRestritoVersaoResponse> listarVersoes(Long id) {
        AtendimentoRestrito atendimento = buscarDetalhado(id);
        return versaoRepository.buscarVersoes(id).stream()
                .map(versao -> toVersaoResponse(atendimento, versao)).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditoriaAtendimentoRestritoResponse> listarAuditoria(Long id) {
        buscarDetalhado(id);
        return auditoriaRepository.buscarPorAtendimento(id).stream().map(this::toAuditoriaResponse).toList();
    }

    @Transactional
    public CadastroResult cadastrar(AtendimentoRestritoCadastroRequest request,
                                     String idempotencyKey,
                                     Long atorId) {
        String key = validarChaveIdempotencia(idempotencyKey);
        Fisica ator = fisicaRepository.buscarPorIdComBloqueio(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
        String relato = normalizarRelato(request.relato());
        String observacoes = normalizarOpcional(request.observacoes());
        LocalDateTime dataHora = LocalDateTime.of(request.data(), request.horario());
        String resumo = cryptoService.resumoIdempotencia(canonico(request, relato, observacoes, dataHora));

        var existente = repository.findByAutorOriginalIdAndChaveIdempotencia(atorId, key);
        if (existente.isPresent()) {
            if (!cryptoService.resumosIguais(existente.get().getResumoRequisicao(), resumo)
                    && !correspondeAoReenvioLegado(existente.get(), request, relato, observacoes, dataHora)) {
                throw new ConflictException("A chave de idempotência já foi usada com dados diferentes.");
            }
            return new CadastroResult(toResponse(buscarDetalhado(existente.get().getId())), false);
        }

        validarInicio(dataHora);
        Fisica pessoa = buscarPessoaAtiva(request.pessoaId());
        Familia familia = pessoa.getFamilia();
        if (familia == null) {
            throw new BusinessException("A Pessoa Física deve estar vinculada a uma família.");
        }
        if (request.familiaId() != null && !request.familiaId().equals(familia.getId())) {
            throw new BusinessException("A família informada não corresponde ao vínculo da Pessoa Física.");
        }
        AtendimentoRestrito atendimento = new AtendimentoRestrito();
        atendimento.setContextoCriptografico(UUID.randomUUID().toString());
        atendimento.setPessoa(pessoa);
        atendimento.setDataHoraAtendimento(dataHora);
        atendimento.setAutorOriginal(ator);
        atendimento.setDataCriacao(LocalDateTime.now(institutionalClock));
        atendimento.setChaveIdempotencia(key);
        atendimento.setResumoRequisicao(resumo);
        atendimento.setRelatoCriptografado(cryptoService.criptografar(
                atendimento.getContextoCriptografico(), "relato", 0, relato));
        atendimento.setObservacoesCriptografadas(cryptoService.criptografar(
                atendimento.getContextoCriptografico(), "observacoes", 0, observacoes));
        AtendimentoRestrito saved = repository.saveAndFlush(atendimento);
        salvarVersao(saved, ator, "Registro inicial");
        return new CadastroResult(toResponse(saved), true);
    }

    @Transactional
    public AtendimentoRestritoResponse atualizar(Long id,
                                                  AtendimentoRestritoAtualizacaoRequest request,
                                                  Long atorId) {
        AtendimentoRestrito atendimento = buscarDetalhado(id);
        if (!request.versao().equals(atendimento.getVersao())) {
            throw new ConflictException("Este atendimento foi alterado por outra pessoa. Recarregue os dados.");
        }
        Fisica ator = fisicaRepository.findById(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
        LocalDateTime dataHora = LocalDateTime.of(request.data(), request.horario());
        LocalDateTime original = atendimento.getDataHoraAtendimento();
        if (dataHora.truncatedTo(ChronoUnit.MINUTES).equals(original.truncatedTo(ChronoUnit.MINUTES))) {
            dataHora = original;
        } else {
            validarInicio(dataHora);
        }
        String relato = normalizarRelato(request.relato());
        String observacoes = normalizarOpcional(request.observacoes());
        long proximaVersao = atendimento.getVersao() + 1;

        atendimento.setDataHoraAtendimento(dataHora);
        atendimento.setRelatoCriptografado(cryptoService.criptografar(
                atendimento.getContextoCriptografico(), "relato", proximaVersao, relato));
        atendimento.setObservacoesCriptografadas(cryptoService.criptografar(
                atendimento.getContextoCriptografico(), "observacoes", proximaVersao, observacoes));
        atendimento.setAtualizadoPor(ator);
        atendimento.setDataAtualizacao(LocalDateTime.now(institutionalClock));
        try {
            AtendimentoRestrito saved = repository.saveAndFlush(atendimento);
            salvarVersao(saved, ator, normalizarMotivo(request.motivoAlteracao()));
            return toResponse(saved);
        } catch (ObjectOptimisticLockingFailureException exception) {
            throw new ConflictException("Este atendimento foi alterado por outra pessoa. Recarregue os dados.");
        }
    }

    AtendimentoRestrito buscarDetalhado(Long id) {
        return repository.buscarDetalhado(id)
                .orElseThrow(() -> new ResourceNotFoundException("Atendimento confidencial não encontrado."));
    }

    private Fisica buscarPessoaAtiva(Long id) {
        Fisica pessoa = fisicaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pessoa Física não encontrada."));
        if (!pessoa.isStatus()) {
            throw new BusinessException("Somente Pessoas Físicas ativas podem receber novos atendimentos.");
        }
        return pessoa;
    }

    private void validarInicio(LocalDateTime inicio) {
        LocalDateTime agora = LocalDateTime.now(institutionalClock).truncatedTo(ChronoUnit.MINUTES);
        if (inicio.toLocalDate().isBefore(agora.toLocalDate())) {
            throw new BusinessException("A data do atendimento não pode ser anterior à data atual.");
        }
        if (inicio.truncatedTo(ChronoUnit.MINUTES).isBefore(agora)) {
            throw new BusinessException("O horário do atendimento não pode ser anterior ao horário atual.");
        }
    }

    private String validarChaveIdempotencia(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("O cabeçalho Idempotency-Key é obrigatório.");
        }
        String normalized = value.trim();
        if (normalized.length() > 128 || normalized.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("O cabeçalho Idempotency-Key é inválido.");
        }
        return normalized;
    }

    private void validarPaginacao(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("A página não pode ser negativa.");
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("O tamanho da página deve estar entre 1 e 100.");
        }
    }

    private String canonico(AtendimentoRestritoCadastroRequest request, String relato,
                            String observacoes, LocalDateTime dataHora) {
        return "v2|" + request.pessoaId() + "|" + request.familiaId() + "|" + dataHora + "|"
                + componenteCanonico(relato) + "|" + componenteCanonico(observacoes);
    }

    private boolean correspondeAoReenvioLegado(AtendimentoRestrito atendimento,
                                                 AtendimentoRestritoCadastroRequest request,
                                                 String relato, String observacoes, LocalDateTime dataHora) {
        if (request.familiaId() != null || atendimento.getTipo() == null) return false;
        var inicial = versaoRepository.findByAtendimentoIdAndNumeroVersao(atendimento.getId(), 0L);
        if (inicial.isEmpty() || inicial.get().getTipo() == null) return false;
        String canonicoLegado = request.pessoaId() + "|" + inicial.get().getTipo().getId() + "|" + dataHora + "|"
                + componenteCanonico(relato) + "|" + componenteCanonico(observacoes);
        return cryptoService.resumosIguais(atendimento.getResumoRequisicao(),
                cryptoService.resumoIdempotencia(canonicoLegado));
    }

    private String componenteCanonico(String value) {
        return value == null ? "-1:" : value.length() + ":" + value;
    }

    private String normalizarRelato(String value) {
        String normalized = value == null ? null : value.strip();
        if (normalized == null || normalized.isEmpty()) {
            throw new IllegalArgumentException("O relato é obrigatório.");
        }
        return normalized;
    }

    private String normalizarMotivo(String value) {
        String normalized = value == null ? null : value.trim().replaceAll("\\s+", " ");
        if (normalized == null || normalized.isEmpty()) {
            throw new IllegalArgumentException("O motivo da alteração é obrigatório.");
        }
        return normalized;
    }

    private String normalizarOpcional(String value) {
        if (value == null) return null;
        String normalized = value.strip();
        return normalized.isEmpty() ? null : normalized;
    }

    private String normalizarBusca(String value) {
        if (value == null) return null;
        String normalized = value.trim().replaceAll("\\s+", " ");
        return normalized.isEmpty() ? null : normalized;
    }

    private AtendimentoRestritoResumoResponse toResumo(AtendimentoRestrito atendimento) {
        return new AtendimentoRestritoResumoResponse(atendimento.getId(), toPessoa(atendimento.getPessoa()),
                atendimento.getDataHoraAtendimento().toLocalDate(),
                atendimento.getDataHoraAtendimento().toLocalTime(), atendimento.getAutorOriginal().getId(),
                atendimento.getAutorOriginal().getNome(), atendimento.getVersao(), atendimento.getDataCriacao(),
                atendimento.getDataAtualizacao());
    }

    private AtendimentoRestritoResponse toResponse(AtendimentoRestrito atendimento) {
        long versao = atendimento.getVersao() == null ? 0 : atendimento.getVersao();
        return new AtendimentoRestritoResponse(atendimento.getId(), toPessoa(atendimento.getPessoa()),
                atendimento.getDataHoraAtendimento().toLocalDate(),
                atendimento.getDataHoraAtendimento().toLocalTime(),
                cryptoService.descriptografar(atendimento.getContextoCriptografico(), "relato", versao,
                        atendimento.getRelatoCriptografado()),
                cryptoService.descriptografar(atendimento.getContextoCriptografico(), "observacoes", versao,
                        atendimento.getObservacoesCriptografadas()),
                atendimento.getAutorOriginal().getId(), atendimento.getAutorOriginal().getNome(),
                atendimento.getAtualizadoPor() == null ? null : atendimento.getAtualizadoPor().getId(),
                atendimento.getAtualizadoPor() == null ? null : atendimento.getAtualizadoPor().getNome(),
                versao, atendimento.getDataCriacao(), atendimento.getDataAtualizacao());
    }

    private void salvarVersao(AtendimentoRestrito atendimento, Fisica autor, String motivo) {
        AtendimentoRestritoVersao versao = new AtendimentoRestritoVersao();
        versao.setAtendimento(atendimento);
        versao.setNumeroVersao(atendimento.getVersao());
        versao.setTipo(atendimento.getTipo());
        versao.setDataHoraAtendimento(atendimento.getDataHoraAtendimento());
        versao.setRelatoCriptografado(atendimento.getRelatoCriptografado());
        versao.setObservacoesCriptografadas(atendimento.getObservacoesCriptografadas());
        versao.setAlteradoPor(autor);
        versao.setDataAlteracao(atendimento.getDataAtualizacao() == null
                ? atendimento.getDataCriacao() : atendimento.getDataAtualizacao());
        versao.setMotivoAlteracao(motivo);
        versaoRepository.save(versao);
    }

    private AtendimentoRestritoVersaoResponse toVersaoResponse(AtendimentoRestrito atendimento,
                                                                AtendimentoRestritoVersao versao) {
        return new AtendimentoRestritoVersaoResponse(versao.getNumeroVersao(),
                versao.getDataHoraAtendimento().toLocalDate(),
                versao.getDataHoraAtendimento().toLocalTime(),
                cryptoService.descriptografar(atendimento.getContextoCriptografico(), "relato",
                        versao.getNumeroVersao(), versao.getRelatoCriptografado()),
                cryptoService.descriptografar(atendimento.getContextoCriptografico(), "observacoes",
                        versao.getNumeroVersao(), versao.getObservacoesCriptografadas()),
                versao.getAlteradoPor().getId(), versao.getAlteradoPor().getNome(),
                versao.getDataAlteracao(), versao.getMotivoAlteracao());
    }

    private AuditoriaAtendimentoRestritoResponse toAuditoriaResponse(AuditoriaAtendimentoRestrito auditoria) {
        return new AuditoriaAtendimentoRestritoResponse(auditoria.getId(),
                auditoria.getAtendimento() == null ? null : auditoria.getAtendimento().getId(),
                auditoria.getAtor().getId(), auditoria.getAtor().getNome(), auditoria.getOperacao(),
                auditoria.getResultado(), auditoria.getDataHora(), auditoria.getCorrelacao(),
                auditoria.getCodigoResultado(), auditoria.getQuantidadeResultados());
    }

    private PessoaAtendimentoRestritoResponse toPessoa(Fisica pessoa) {
        Familia familia = pessoa.getFamilia();
        return new PessoaAtendimentoRestritoResponse(pessoa.getId(), pessoa.getNome(), mascararCpf(pessoa.getCpf()),
                pessoa.getDataNascimento(), familia == null ? null : familia.getId(),
                familia == null ? null : familia.getNome());
    }

    private String mascararCpf(String cpf) {
        if (cpf == null) return null;
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != 11) return "***.***.***-**";
        return "***." + digits.substring(3, 6) + "." + digits.substring(6, 9) + "-**";
    }

    public record CadastroResult(AtendimentoRestritoResponse atendimento, boolean criado) { }
}

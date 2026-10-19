package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.ProjetoReviver.InstrutorResumoResponse;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.TurmaRequest;
import br.com.centrosocial.sgcs.DTO.ProjetoReviver.TurmaResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Models.Pessoa.TipoCadastro;
import br.com.centrosocial.sgcs.Models.ProjetoReviver.Oficina;
import br.com.centrosocial.sgcs.Models.ProjetoReviver.Turma;
import br.com.centrosocial.sgcs.Repository.FisicaRepository;
import br.com.centrosocial.sgcs.Repository.OficinaRepository;
import br.com.centrosocial.sgcs.Repository.TurmaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TurmaService {
    private final TurmaRepository turmaRepository;
    private final OficinaRepository oficinaRepository;
    private final FisicaRepository fisicaRepository;

    public TurmaService(TurmaRepository turmaRepository, OficinaRepository oficinaRepository,
                        FisicaRepository fisicaRepository) {
        this.turmaRepository = turmaRepository;
        this.oficinaRepository = oficinaRepository;
        this.fisicaRepository = fisicaRepository;
    }

    @Transactional(readOnly = true)
    public List<TurmaResponse> listar(Long oficinaId, String busca, Boolean status) {
        buscarOficina(oficinaId);
        return turmaRepository.buscar(oficinaId, normalizar(busca), status).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TurmaResponse> listarTodas(String busca, Long oficinaId, Boolean status) {
        return turmaRepository.buscarTodas(normalizar(busca), oficinaId, status).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TurmaResponse buscarPorId(Long oficinaId, Long turmaId) {
        return toResponse(buscarTurma(oficinaId, turmaId));
    }

    @Transactional(readOnly = true)
    public TurmaResponse buscarPorId(Long turmaId) {
        return toResponse(turmaRepository.findById(turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma não encontrada.")));
    }

    @Transactional(readOnly = true)
    public List<InstrutorResumoResponse> listarInstrutores(String busca) {
        return fisicaRepository.buscarInstrutoresAtivos(Perfil.PROFESSOR_INSTRUTOR, normalizar(busca))
                .stream().map(f -> new InstrutorResumoResponse(f.getId(), f.getNome())).toList();
    }

    @Transactional
    public TurmaResponse cadastrar(Long oficinaId, TurmaRequest request) {
        Oficina oficina = buscarOficina(oficinaId);
        if (!oficina.isStatus()) throw new BusinessException("Não é possível cadastrar turma em uma oficina inativa.");
        validarHorario(request);
        validarIdentificacao(oficinaId, request.identificacao(), null);
        Fisica instrutor = buscarInstrutorElegivel(request.instrutorId());
        validarConflito(instrutor.getId(), request, null);

        Turma turma = new Turma();
        turma.setOficina(oficina);
        preencher(turma, request, instrutor);
        turma.setStatus(true);
        turma.setDataCriacao(LocalDateTime.now());
        turma.setDataInativacao(null);
        return toResponse(turmaRepository.save(turma));
    }

    @Transactional
    public TurmaResponse atualizar(Long oficinaId, Long turmaId, TurmaRequest request) {
        Turma turma = buscarTurma(oficinaId, turmaId);
        validarHorario(request);
        validarIdentificacao(oficinaId, request.identificacao(), turmaId);
        Fisica instrutor = buscarInstrutorElegivel(request.instrutorId());
        if (turma.isStatus()) validarConflito(instrutor.getId(), request, turmaId);
        preencher(turma, request, instrutor);
        return toResponse(turmaRepository.save(turma));
    }

    @Transactional
    public void inativar(Long oficinaId, Long turmaId) {
        Turma turma = buscarTurma(oficinaId, turmaId);
        if (!turma.isStatus()) return;
        turma.setStatus(false);
        turma.setDataInativacao(LocalDateTime.now());
        turmaRepository.save(turma);
    }

    @Transactional
    public void reativar(Long oficinaId, Long turmaId) {
        Turma turma = buscarTurma(oficinaId, turmaId);
        if (turma.isStatus()) return;
        if (!turma.getOficina().isStatus())
            throw new BusinessException("Reative a oficina antes de reativar esta turma.");
        Fisica instrutor = buscarInstrutorElegivel(turma.getInstrutor().getId());
        TurmaRequest dados = new TurmaRequest(turma.getIdentificacao(), turma.getDiaSemana(),
                turma.getHorarioInicio(), turma.getHorarioFim(), instrutor.getId());
        validarConflito(instrutor.getId(), dados, turmaId);
        turma.setStatus(true);
        turma.setDataInativacao(null);
        turmaRepository.save(turma);
    }

    private void preencher(Turma turma, TurmaRequest request, Fisica instrutor) {
        turma.setIdentificacao(request.identificacao().trim());
        turma.setDiaSemana(request.diaSemana());
        turma.setHorarioInicio(request.horarioInicio());
        turma.setHorarioFim(request.horarioFim());
        turma.setInstrutor(instrutor);
    }

    private void validarHorario(TurmaRequest request) {
        if (!request.horarioFim().isAfter(request.horarioInicio()))
            throw new BusinessException("O horário final deve ser posterior ao horário inicial.");
    }

    private void validarIdentificacao(Long oficinaId, String identificacao, Long turmaId) {
        String valor = identificacao.trim();
        boolean existe = turmaId == null
                ? turmaRepository.existsByOficinaIdAndIdentificacaoIgnoreCase(oficinaId, valor)
                : turmaRepository.existsByOficinaIdAndIdentificacaoIgnoreCaseAndIdNot(oficinaId, valor, turmaId);
        if (existe) throw new ConflictException("Identificação de turma já cadastrada nesta oficina.");
    }

    private void validarConflito(Long instrutorId, TurmaRequest request, Long turmaId) {
        if (turmaRepository.existeConflito(instrutorId, request.diaSemana(), request.horarioInicio(),
                request.horarioFim(), turmaId))
            throw new BusinessException("O instrutor já possui uma turma ativa neste dia e horário.");
    }

    private Fisica buscarInstrutorElegivel(Long id) {
        return fisicaRepository.findById(id)
                .filter(Fisica::isStatus)
                .filter(f -> f.getTipoCadastro() == TipoCadastro.PESSOA)
                .filter(f -> f.getUsuario() != null && f.getPerfil() == Perfil.PROFESSOR_INSTRUTOR)
                .orElseThrow(() -> new BusinessException("Selecione um professor/instrutor ativo com acesso ao sistema."));
    }

    private Oficina buscarOficina(Long id) {
        return oficinaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Oficina não encontrada."));
    }

    private Turma buscarTurma(Long oficinaId, Long turmaId) {
        return turmaRepository.findByIdAndOficinaId(turmaId, oficinaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma não encontrada."));
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public TurmaResponse toResponse(Turma turma) {
        return new TurmaResponse(turma.getId(), turma.getOficina().getId(), turma.getOficina().getNome(),
                turma.getIdentificacao(), turma.getDiaSemana(), turma.getHorarioInicio(), turma.getHorarioFim(),
                turma.getInstrutor().getId(), turma.getInstrutor().getNome(), null, turma.isStatus(),
                turma.getDataCriacao(), turma.getDataInativacao());
    }
}

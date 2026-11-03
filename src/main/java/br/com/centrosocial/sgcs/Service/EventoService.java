package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.Agenda.EventoRequest;
import br.com.centrosocial.sgcs.DTO.Agenda.EventoResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Agenda.Evento;
import br.com.centrosocial.sgcs.Models.Agenda.TipoEvento;
import br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Repository.EventoRepository;
import br.com.centrosocial.sgcs.Repository.EventoTituloLockRepository;
import br.com.centrosocial.sgcs.Repository.FisicaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
public class EventoService {
    private final EventoRepository eventoRepository;
    private final EventoTituloLockRepository eventoTituloLockRepository;
    private final FisicaRepository fisicaRepository;
    private final Clock institutionalClock;

    public EventoService(EventoRepository eventoRepository, EventoTituloLockRepository eventoTituloLockRepository,
                         FisicaRepository fisicaRepository, Clock institutionalClock) {
        this.eventoRepository = eventoRepository;
        this.eventoTituloLockRepository = eventoTituloLockRepository;
        this.fisicaRepository = fisicaRepository;
        this.institutionalClock = institutionalClock;
    }

    @Transactional(readOnly = true)
    public List<EventoResponse> listar(Long usuarioId, String busca, TipoEvento tipo, LocalDate dataInicio,
                                       LocalDate dataFim, Boolean status, VisibilidadeEvento visibilidade) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final.");
        }
        String termo = normalizarOpcional(busca);
        return eventoRepository.buscarVisiveis(usuarioId, termo, tipo, dataInicio, dataFim, status, visibilidade)
                .stream().map(evento -> toResponse(evento, usuarioId)).toList();
    }

    @Transactional(readOnly = true)
    public EventoResponse buscarPorId(Long id, Long usuarioId) {
        return toResponse(buscarVisivel(id, usuarioId), usuarioId);
    }

    @Transactional
    public EventoResponse cadastrar(EventoRequest request, Long usuarioId) {
        Periodo periodo = normalizarPeriodo(request);
        validarPeriodo(periodo);
        validarInicioNaoPassado(periodo);
        Fisica proprietario = fisicaRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
        String tituloNormalizado = normalizarTitulo(request.titulo());
        bloquearTitulo(usuarioId, tituloNormalizado);
        validarConflito(usuarioId, tituloNormalizado, periodo, null);
        Evento evento = new Evento();
        preencher(evento, request, periodo);
        evento.setProprietario(proprietario);
        evento.setStatus(true);
        evento.setDataCriacao(agora());
        evento.setDataInativacao(null);
        return toResponse(eventoRepository.save(evento), usuarioId);
    }

    @Transactional
    public EventoResponse atualizar(Long id, EventoRequest request, Long usuarioId) {
        Evento evento = buscarProprio(id, usuarioId);
        Periodo periodo = normalizarPeriodo(request);
        validarPeriodo(periodo);
        if (!mesmoPeriodo(evento, periodo)) validarInicioNaoPassado(periodo);
        if (evento.isStatus()) {
            String tituloNormalizado = normalizarTitulo(request.titulo());
            bloquearTitulo(usuarioId, tituloNormalizado);
            validarConflito(usuarioId, tituloNormalizado, periodo, evento.getId());
        }
        preencher(evento, request, periodo);
        return toResponse(eventoRepository.save(evento), usuarioId);
    }

    @Transactional
    public void inativar(Long id, Long usuarioId) {
        Evento evento = buscarProprio(id, usuarioId);
        if (!evento.isStatus()) return;
        evento.setStatus(false);
        evento.setDataInativacao(agora());
        eventoRepository.save(evento);
    }

    @Transactional
    public void reativar(Long id, Long usuarioId) {
        Evento evento = buscarProprio(id, usuarioId);
        if (evento.isStatus()) return;
        Periodo periodo = periodoDoEvento(evento);
        bloquearTitulo(usuarioId, evento.getTituloNormalizado());
        validarConflito(usuarioId, evento.getTituloNormalizado(), periodo, evento.getId());
        evento.setStatus(true);
        evento.setDataInativacao(null);
        eventoRepository.save(evento);
    }

    private Periodo normalizarPeriodo(EventoRequest request) {
        LocalDate dataFim = request.dataFim() == null ? request.dataInicio() : request.dataFim();
        LocalTime horarioInicio = request.diaInteiro() ? null : request.horarioInicio();
        LocalTime horarioFim = request.diaInteiro() ? null : request.horarioFim();
        return new Periodo(request.dataInicio(), horarioInicio, dataFim, horarioFim, request.diaInteiro());
    }

    private void validarPeriodo(Periodo periodo) {
        if (periodo.dataFim().isBefore(periodo.dataInicio())) {
            throw new BusinessException("A data de término não pode ser anterior à data de início.");
        }
        if (periodo.horarioInicio() == null && periodo.horarioFim() != null) {
            throw new BusinessException("Informe o horário de início antes do horário de término.");
        }
        if (periodo.horarioInicio() != null && periodo.horarioFim() == null
                && !periodo.dataFim().equals(periodo.dataInicio())) {
            throw new BusinessException("Informe o horário de término para eventos com data final diferente.");
        }
        if (periodo.horarioInicio() != null && periodo.horarioFim() != null) {
            LocalDateTime inicio = LocalDateTime.of(periodo.dataInicio(), periodo.horarioInicio());
            LocalDateTime fim = LocalDateTime.of(periodo.dataFim(), periodo.horarioFim());
            if (!fim.isAfter(inicio)) {
                throw new BusinessException("O horário de término deve ser posterior ao horário de início.");
            }
        }
    }

    private void validarInicioNaoPassado(Periodo periodo) {
        LocalDateTime agora = agora();
        if (periodo.dataInicio().isBefore(agora.toLocalDate())) {
            throw new BusinessException("A data de início não pode ser anterior à data atual.");
        }
        if (periodo.dataInicio().equals(agora.toLocalDate()) && periodo.horarioInicio() != null
                && !periodo.horarioInicio().isAfter(agora.toLocalTime())) {
            throw new BusinessException("O horário de início deve ser posterior ao horário atual.");
        }
    }

    private boolean mesmoPeriodo(Evento evento, Periodo periodo) {
        return evento.getDataInicio().equals(periodo.dataInicio())
                && evento.getDataFim().equals(periodo.dataFim())
                && java.util.Objects.equals(evento.getHorarioInicio(), periodo.horarioInicio())
                && java.util.Objects.equals(evento.getHorarioFim(), periodo.horarioFim())
                && evento.isDiaInteiro() == periodo.diaInteiro();
    }

    private void preencher(Evento evento, EventoRequest request, Periodo periodo) {
        String titulo = normalizarTexto(request.titulo());
        evento.setTitulo(titulo);
        evento.setTituloNormalizado(normalizarTitulo(titulo));
        evento.setTipo(request.tipo());
        evento.setPublicoAlvo(normalizarOpcional(request.publicoAlvo()));
        evento.setDataInicio(periodo.dataInicio());
        evento.setDataFim(periodo.dataFim());
        evento.setDiaInteiro(periodo.diaInteiro());
        evento.setHorarioInicio(periodo.horarioInicio());
        evento.setHorarioFim(periodo.horarioFim());
        evento.setLocal(normalizarOpcional(request.local()));
        evento.setDescricao(normalizarOpcional(request.descricao()));
        evento.setVisibilidade(request.visibilidade());
    }

    private Evento buscarVisivel(Long id, Long usuarioId) {
        return eventoRepository.findVisivelById(id, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado."));
    }

    private Evento buscarProprio(Long id, Long usuarioId) {
        return eventoRepository.findProprioById(id, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado."));
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : normalizarTexto(valor);
    }

    private String normalizarTexto(String valor) {
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String normalizarTitulo(String titulo) {
        return normalizarTexto(titulo).toLowerCase(Locale.ROOT);
    }

    private void bloquearTitulo(Long proprietarioId, String tituloNormalizado) {
        eventoTituloLockRepository.garantir(proprietarioId, tituloNormalizado);
        eventoTituloLockRepository.bloquear(proprietarioId, tituloNormalizado)
                .orElseThrow(() -> new IllegalStateException("Não foi possível bloquear o título do evento."));
    }

    private void validarConflito(Long proprietarioId, String tituloNormalizado, Periodo periodo, Long ignorarId) {
        boolean conflito = eventoRepository.findAtivosParaConflito(proprietarioId, tituloNormalizado, ignorarId)
                .stream().map(this::periodoDoEvento).anyMatch(existente -> sobrepoe(periodo, existente));
        if (conflito) {
            throw new ConflictException("Já existe um evento ativo com este título no período informado.");
        }
    }

    private boolean sobrepoe(Periodo primeiro, Periodo segundo) {
        if (primeiro.horarioInicio() == null || segundo.horarioInicio() == null) {
            return !primeiro.dataFim().isBefore(segundo.dataInicio())
                    && !segundo.dataFim().isBefore(primeiro.dataInicio());
        }
        LocalDateTime inicioPrimeiro = LocalDateTime.of(primeiro.dataInicio(), primeiro.horarioInicio());
        LocalDateTime inicioSegundo = LocalDateTime.of(segundo.dataInicio(), segundo.horarioInicio());
        if (primeiro.horarioFim() == null || segundo.horarioFim() == null) {
            return inicioPrimeiro.equals(inicioSegundo);
        }
        LocalDateTime fimPrimeiro = LocalDateTime.of(primeiro.dataFim(), primeiro.horarioFim());
        LocalDateTime fimSegundo = LocalDateTime.of(segundo.dataFim(), segundo.horarioFim());
        return inicioPrimeiro.isBefore(fimSegundo) && inicioSegundo.isBefore(fimPrimeiro);
    }

    private Periodo periodoDoEvento(Evento evento) {
        return new Periodo(evento.getDataInicio(), evento.getHorarioInicio(), evento.getDataFim(),
                evento.getHorarioFim(), evento.isDiaInteiro());
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(institutionalClock).truncatedTo(ChronoUnit.MINUTES);
    }

    private EventoResponse toResponse(Evento evento, Long usuarioId) {
        return new EventoResponse(evento.getId(), evento.getTitulo(), evento.getTipo(), evento.getPublicoAlvo(),
                evento.getDataInicio(), evento.getHorarioInicio(), evento.getDataFim(), evento.getHorarioFim(),
                evento.isDiaInteiro(), evento.getLocal(),
                evento.getDescricao(), evento.getVisibilidade(), evento.getProprietario().getId(),
                evento.getProprietario().getNome(), evento.getProprietario().getId().equals(usuarioId),
                evento.isStatus(), evento.getDataCriacao(), evento.getDataInativacao());
    }

    private record Periodo(LocalDate dataInicio, LocalTime horarioInicio, LocalDate dataFim,
                           LocalTime horarioFim, boolean diaInteiro) {
    }
}

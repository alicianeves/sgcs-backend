package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.Agenda.EventoRequest;
import br.com.centrosocial.sgcs.DTO.Agenda.EventoResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Agenda.Evento;
import br.com.centrosocial.sgcs.Models.Agenda.TipoEvento;
import br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Repository.EventoRepository;
import br.com.centrosocial.sgcs.Repository.FisicaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventoService {
    private final EventoRepository eventoRepository;
    private final FisicaRepository fisicaRepository;

    public EventoService(EventoRepository eventoRepository, FisicaRepository fisicaRepository) {
        this.eventoRepository = eventoRepository;
        this.fisicaRepository = fisicaRepository;
    }

    @Transactional(readOnly = true)
    public List<EventoResponse> listar(Long usuarioId, String busca, TipoEvento tipo, LocalDate dataInicio,
                                       LocalDate dataFim, Boolean status, VisibilidadeEvento visibilidade) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final.");
        }
        String termo = normalizar(busca);
        return eventoRepository.buscarVisiveis(usuarioId, termo, tipo, dataInicio, dataFim, status, visibilidade)
                .stream().map(evento -> toResponse(evento, usuarioId)).toList();
    }

    @Transactional(readOnly = true)
    public EventoResponse buscarPorId(Long id, Long usuarioId) {
        return toResponse(buscarVisivel(id, usuarioId), usuarioId);
    }

    @Transactional
    public EventoResponse cadastrar(EventoRequest request, Long usuarioId) {
        validar(request);
        Fisica proprietario = fisicaRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
        Evento evento = new Evento();
        preencher(evento, request);
        evento.setProprietario(proprietario);
        evento.setStatus(true);
        evento.setDataCriacao(LocalDateTime.now());
        evento.setDataInativacao(null);
        return toResponse(eventoRepository.save(evento), usuarioId);
    }

    @Transactional
    public EventoResponse atualizar(Long id, EventoRequest request, Long usuarioId) {
        validar(request);
        Evento evento = buscarProprio(id, usuarioId);
        preencher(evento, request);
        return toResponse(eventoRepository.save(evento), usuarioId);
    }

    @Transactional
    public void inativar(Long id, Long usuarioId) {
        Evento evento = buscarProprio(id, usuarioId);
        if (!evento.isStatus()) return;
        evento.setStatus(false);
        evento.setDataInativacao(LocalDateTime.now());
        eventoRepository.save(evento);
    }

    @Transactional
    public void reativar(Long id, Long usuarioId) {
        Evento evento = buscarProprio(id, usuarioId);
        if (evento.isStatus()) return;
        evento.setStatus(true);
        evento.setDataInativacao(null);
        eventoRepository.save(evento);
    }

    private void validar(EventoRequest request) {
        if (request.diaInteiro()) return;
        if (request.horarioInicio() == null || request.horarioFim() == null) {
            throw new BusinessException("Informe os horários de início e fim ou marque o evento como dia todo.");
        }
        LocalDateTime inicio = LocalDateTime.of(request.dataInicio(), request.horarioInicio());
        LocalDateTime fim = LocalDateTime.of(request.dataFim(), request.horarioFim());
        if (!fim.isAfter(inicio)) {
            throw new BusinessException("O fim do evento deve ser posterior ao início.");
        }
    }

    private void preencher(Evento evento, EventoRequest request) {
        evento.setTitulo(request.titulo().trim());
        evento.setTipo(request.tipo());
        evento.setPublicoAlvo(normalizar(request.publicoAlvo()));
        evento.setDataInicio(request.dataInicio());
        evento.setDataFim(request.diaInteiro() ? request.dataInicio() : request.dataFim());
        evento.setDiaInteiro(request.diaInteiro());
        evento.setHorarioInicio(request.diaInteiro() ? null : request.horarioInicio());
        evento.setHorarioFim(request.diaInteiro() ? null : request.horarioFim());
        evento.setLocal(normalizar(request.local()));
        evento.setDescricao(normalizar(request.descricao()));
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

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private EventoResponse toResponse(Evento evento, Long usuarioId) {
        return new EventoResponse(evento.getId(), evento.getTitulo(), evento.getTipo(), evento.getPublicoAlvo(),
                evento.getDataInicio(), evento.getHorarioInicio(), evento.getDataFim(), evento.getHorarioFim(),
                evento.isDiaInteiro(), evento.getLocal(),
                evento.getDescricao(), evento.getVisibilidade(), evento.getProprietario().getId(),
                evento.getProprietario().getNome(), evento.getProprietario().getId().equals(usuarioId),
                evento.isStatus(), evento.getDataCriacao(), evento.getDataInativacao());
    }
}

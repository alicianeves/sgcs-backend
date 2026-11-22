package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestrito;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AuditoriaAtendimentoRestrito;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.OperacaoAuditoriaRestrita;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.ResultadoAuditoriaRestrita;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Repository.AtendimentoRestritoRepository;
import br.com.centrosocial.sgcs.Repository.AuditoriaAtendimentoRestritoRepository;
import br.com.centrosocial.sgcs.Repository.FisicaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class AuditoriaAtendimentoRestritoService {
    private final AuditoriaAtendimentoRestritoRepository auditoriaRepository;
    private final AtendimentoRestritoRepository atendimentoRepository;
    private final FisicaRepository fisicaRepository;
    private final Clock institutionalClock;

    public AuditoriaAtendimentoRestritoService(AuditoriaAtendimentoRestritoRepository auditoriaRepository,
                                               AtendimentoRestritoRepository atendimentoRepository,
                                               FisicaRepository fisicaRepository,
                                               Clock institutionalClock) {
        this.auditoriaRepository = auditoriaRepository;
        this.atendimentoRepository = atendimentoRepository;
        this.fisicaRepository = fisicaRepository;
        this.institutionalClock = institutionalClock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(Long atorId,
                          Long atendimentoId,
                          OperacaoAuditoriaRestrita operacao,
                          ResultadoAuditoriaRestrita resultado,
                          String correlacao,
                          String codigoResultado,
                          Integer quantidadeResultados) {
        Fisica ator = fisicaRepository.findById(atorId).orElse(null);
        if (ator == null) return;

        AtendimentoRestrito atendimento = atendimentoId == null
                ? null : atendimentoRepository.findById(atendimentoId).orElse(null);
        AuditoriaAtendimentoRestrito auditoria = new AuditoriaAtendimentoRestrito();
        auditoria.setAtor(ator);
        auditoria.setAtendimento(atendimento);
        auditoria.setOperacao(operacao);
        auditoria.setResultado(resultado);
        auditoria.setDataHora(LocalDateTime.now(institutionalClock));
        auditoria.setCorrelacao(correlacao);
        auditoria.setCodigoResultado(codigoResultado);
        auditoria.setQuantidadeResultados(quantidadeResultados);
        auditoriaRepository.save(auditoria);
    }
}

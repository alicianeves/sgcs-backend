package br.com.centrosocial.sgcs.DTO.Financeiro;

import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira.FormaRecebimento;
import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira.Situacao;
import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira.TipoDoador;
import br.com.centrosocial.sgcs.Models.Financeiro.Movimento.Natureza;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;

public final class DoacaoFinanceiraDTO {
    private DoacaoFinanceiraDTO() { }

    public record Cadastro(
            @NotNull TipoDoador tipoDoador,
            @Positive Long doadorId,
            @NotBlank @Pattern(regexp = "[0-9]{1,10}(\\.[0-9]{1,2})?", message = "Informe um valor com até duas casas decimais.") String valor,
            @NotNull LocalDate dataRecebimento,
            @NotNull FormaRecebimento formaRecebimento,
            @Size(max = 150) String descricaoForma,
            @Size(max = 1000) String observacoes) { }

    public record Estorno(@NotBlank @Size(max = 1000) String justificativa) { }
    public record Doador(Long id, String nome, TipoDoador tipo, boolean ativo) { }
    public record Responsavel(Long id, String nome) { }
    public record Resumo(Long id, TipoDoador tipoDoador, Doador doador, String valor, LocalDate dataRecebimento,
            FormaRecebimento formaRecebimento, String descricaoForma, Situacao situacao) { }
    public record Lancamento(Long id, Long caixaId, String caixaNome, Natureza natureza, String valor,
            LocalDate dataMovimentacao, LocalDateTime dataCriacao, Responsavel registradoPor,
            Long movimentoOriginalId, String justificativa) { }
    public record Detalhe(Resumo doacao, String observacoes, Responsavel registradoPor, LocalDateTime dataCriacao,
            Lancamento entrada, Lancamento estorno) { }
    public record Registro(Detalhe detalhe, boolean criado) { }

    public record Pagina(List<Resumo> conteudo, int pagina, int tamanho, long totalElementos, int totalPaginas) {
        public static Pagina de(Page<Resumo> page) {
            return new Pagina(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }
}

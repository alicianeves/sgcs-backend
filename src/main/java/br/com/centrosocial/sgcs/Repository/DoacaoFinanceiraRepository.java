package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira;
import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira.*;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Models.Pessoa.Juridica;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DoacaoFinanceiraRepository extends JpaRepository<DoacaoFinanceira, Long> {
    String FILTROS = """
            from DoacaoFinanceira d
            left join Fisica f on f.id = d.doador.id
            left join Juridica j on j.id = d.doador.id
            where (:busca is null or lower(coalesce(f.nome, j.razaoSocial)) like :busca escape '!')
              and (:inicio is null or d.dataRecebimento >= :inicio)
              and (:fim is null or d.dataRecebimento <= :fim)
              and (:tipo is null or d.tipoDoador = :tipo)
              and (:forma is null or d.formaRecebimento = :forma)
              and (:situacao is null or d.situacao = :situacao)
            """;

    @Query(value = "select d " + FILTROS + "order by d.dataRecebimento desc, d.id desc",
            countQuery = "select count(d) " + FILTROS)
    Page<DoacaoFinanceira> buscar(String busca, LocalDate inicio, LocalDate fim, TipoDoador tipo,
            FormaRecebimento forma, Situacao situacao, Pageable pageable);

    Optional<DoacaoFinanceira> findByRegistradoPorIdAndChaveIdempotencia(Long registradoPorId, String chaveIdempotencia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DoacaoFinanceira d where d.id = :id")
    Optional<DoacaoFinanceira> buscarComBloqueio(Long id);

    @Query("select f from Fisica f where lower(f.nome) like :busca escape '!' order by lower(f.nome), f.id")
    List<Fisica> buscarFisicas(String busca, Pageable pageable);

    @Query("select j from Juridica j where lower(j.razaoSocial) like :busca escape '!' order by lower(j.razaoSocial), j.id")
    List<Juridica> buscarJuridicas(String busca, Pageable pageable);
}

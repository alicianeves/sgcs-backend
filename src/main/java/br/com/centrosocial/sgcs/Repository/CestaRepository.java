package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.CestaBasica.Cesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.SubtipoCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CestaRepository extends JpaRepository<Cesta, Long> {
    @Query("""
            select distinct c from Cesta c
            where (:busca is null or lower(c.identificacao) like lower(concat('%', :busca, '%')))
              and (:modalidade is null or c.modalidade = :modalidade)
              and (:tamanho is null or c.tamanho = :tamanho)
              and (:subtipo is null or c.subtipo = :subtipo)
              and (:status is null or c.status = :status)
            order by lower(c.identificacao), c.id
            """)
    List<Cesta> buscar(@Param("busca") String busca,
                       @Param("modalidade") ModalidadeCesta modalidade,
                       @Param("tamanho") TamanhoCesta tamanho,
                       @Param("subtipo") SubtipoCesta subtipo,
                       @Param("status") Boolean status);

    Optional<Cesta> findByChaveClassificacaoAndStatusTrue(String chaveClassificacao);
}


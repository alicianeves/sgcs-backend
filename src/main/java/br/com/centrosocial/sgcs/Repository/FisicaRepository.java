package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;

public interface FisicaRepository extends JpaRepository<Fisica, Long> {
    boolean existsByCpf(String cpf);
    boolean existsByUsuario(String usuario);
    boolean existsByCpfAndIdNot(String cpf, Long id);
    boolean existsByUsuarioAndIdNot(String usuario, Long id);
    Optional<Fisica> findByUsuarioAndStatusTrue(String usuario);
    boolean existsByUsuarioIsNotNull();
    List<Fisica> findAllByFamiliaIdOrderByNome(Long familiaId);
    @Query("""
            select f from Fisica f
            where f.status = :status
              and (:busca is null or lower(f.nome) like lower(concat('%', :busca, '%'))
                   or (:documento is not null and f.cpf like concat('%', :documento, '%')))
            """)
    List<Fisica> buscar(@Param("busca") String busca, @Param("documento") String documento,
                        @Param("status") boolean status);

    @Query("""
            select f from Fisica f
            where f.status = true
              and f.usuario is not null
              and f.perfil = :perfil
              and (:busca is null or lower(f.nome) like lower(concat('%', :busca, '%')))
            order by lower(f.nome), f.id
            """)
    List<Fisica> buscarInstrutoresAtivos(@Param("perfil") Perfil perfil, @Param("busca") String busca);

    @Query(value = """
            select f from Fisica f
            join fetch f.familia familia
            where f.status = true
              and (:busca is null or lower(f.nome) like lower(concat('%', :busca, '%'))
                   or (:documento is not null and f.cpf like concat('%', :documento, '%')))
            order by lower(f.nome), f.id
            """,
            countQuery = """
            select count(f) from Fisica f
            join f.familia
            where f.status = true
              and (:busca is null or lower(f.nome) like lower(concat('%', :busca, '%'))
                   or (:documento is not null and f.cpf like concat('%', :documento, '%')))
            """)
    Page<Fisica> buscarElegiveisAtendimentoRestrito(@Param("busca") String busca,
                                                     @Param("documento") String documento,
                                                     Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Fisica f where f.id = :id")
    Optional<Fisica> buscarPorIdComBloqueio(@Param("id") Long id);
}

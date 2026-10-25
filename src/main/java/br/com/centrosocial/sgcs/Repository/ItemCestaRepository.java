package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.CestaBasica.ItemCesta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemCestaRepository extends JpaRepository<ItemCesta, Long> {
}

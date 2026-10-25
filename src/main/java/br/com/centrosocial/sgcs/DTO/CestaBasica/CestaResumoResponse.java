package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;

import java.time.LocalDateTime;

public record CestaResumoResponse(
        Long id,
        String identificacao,
        ModalidadeCesta modalidade,
        TamanhoCesta tamanho,
        Integer totalUnidadesPrevistas,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}


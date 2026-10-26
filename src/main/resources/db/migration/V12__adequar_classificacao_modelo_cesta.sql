DELIMITER //

CREATE PROCEDURE validar_classificacoes_ativas_cesta()
BEGIN
    DECLARE conflitos TEXT DEFAULT NULL;
    DECLARE mensagem VARCHAR(128);

    SELECT GROUP_CONCAT(CONCAT(classificacao, ' IDs=', ids) SEPARATOR '; ')
      INTO conflitos
      FROM (
          SELECT CASE
                     WHEN modalidade = 'MENSAL' THEN CONCAT('MENSAL:', tamanho)
                     ELSE 'EMERGENCIAL:PADRAO'
                 END AS classificacao,
                 GROUP_CONCAT(id ORDER BY id) AS ids
            FROM cesta_basica
           WHERE status = TRUE
           GROUP BY CASE
                        WHEN modalidade = 'MENSAL' THEN CONCAT('MENSAL:', tamanho)
                        ELSE 'EMERGENCIAL:PADRAO'
                    END
          HAVING COUNT(*) > 1
      ) duplicados;

    IF conflitos IS NOT NULL THEN
        SET mensagem = LEFT(CONCAT('Modelos ativos duplicados: ', conflitos), 128);
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = mensagem;
    END IF;
END//

DELIMITER ;

CALL validar_classificacoes_ativas_cesta();
DROP PROCEDURE validar_classificacoes_ativas_cesta;

ALTER TABLE cesta_basica
    ADD COLUMN identificacao_anterior VARCHAR(150) NULL AFTER identificacao,
    ADD COLUMN subtipo VARCHAR(20) NULL AFTER tamanho;

UPDATE cesta_basica
   SET identificacao_anterior = identificacao,
       subtipo = CASE WHEN modalidade = 'EMERGENCIAL' THEN 'PADRAO' ELSE NULL END;

ALTER TABLE cesta_basica
    DROP INDEX uk_cesta_basica_chave_identificacao,
    CHANGE COLUMN chave_identificacao chave_classificacao VARCHAR(40) NOT NULL;

UPDATE cesta_basica
   SET identificacao = CASE
                           WHEN modalidade = 'MENSAL' AND tamanho = 'P' THEN 'Cesta P'
                           WHEN modalidade = 'MENSAL' AND tamanho = 'M' THEN 'Cesta M'
                           WHEN modalidade = 'MENSAL' AND tamanho = 'G' THEN 'Cesta G'
                           WHEN modalidade = 'EMERGENCIAL' AND subtipo = 'DUAS_PESSOAS'
                               THEN 'Cesta Emergencial 2 Pessoas'
                           ELSE 'Cesta Emergencial'
                       END,
       chave_classificacao = CASE
                                 WHEN modalidade = 'MENSAL' THEN CONCAT('MENSAL:', tamanho)
                                 ELSE CONCAT('EMERGENCIAL:', subtipo)
                             END;

ALTER TABLE cesta_basica
    DROP CHECK ck_cesta_basica_modalidade_tamanho,
    ADD CONSTRAINT ck_cesta_basica_subtipo
        CHECK (subtipo IS NULL OR subtipo IN ('PADRAO', 'DUAS_PESSOAS')),
    ADD CONSTRAINT ck_cesta_basica_classificacao
        CHECK (
            (modalidade = 'MENSAL' AND tamanho IS NOT NULL AND subtipo IS NULL)
            OR
            (modalidade = 'EMERGENCIAL' AND tamanho IS NULL AND subtipo IS NOT NULL)
        ),
    ADD COLUMN classificacao_ativa VARCHAR(40)
        GENERATED ALWAYS AS (CASE WHEN status = TRUE THEN chave_classificacao ELSE NULL END) STORED,
    ADD CONSTRAINT uk_cesta_basica_classificacao_ativa UNIQUE (classificacao_ativa);

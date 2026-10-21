ALTER TABLE produto DROP INDEX uk_produto_nome;

ALTER TABLE produto
    ADD COLUMN categoria VARCHAR(30),
    ADD COLUMN tipo_embalagem VARCHAR(30),
    ADD COLUMN embalagem_outra VARCHAR(100),
    ADD COLUMN quantidade DECIMAL(12, 3),
    ADD COLUMN unidade_medida VARCHAR(20),
    ADD COLUMN chave_identificacao VARCHAR(500);

UPDATE produto
SET chave_identificacao = CONCAT('LEGADO:', LPAD(CAST(id AS CHAR), 20, '0'));

ALTER TABLE produto
    MODIFY COLUMN chave_identificacao VARCHAR(500) NOT NULL,
    ADD CONSTRAINT uk_produto_chave_identificacao UNIQUE (chave_identificacao);

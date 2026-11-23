CREATE TABLE caixa (
    id BIGINT NOT NULL,
    nome VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_caixa_institucional CHECK (id = 1)
);

INSERT INTO caixa (id, nome) VALUES (1, 'Caixa institucional');

CREATE TABLE doacao_financeira (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tipo_doador VARCHAR(15) NOT NULL,
    doador_id BIGINT NULL,
    valor DECIMAL(12,2) NOT NULL,
    data_recebimento DATE NOT NULL,
    forma_recebimento VARCHAR(30) NOT NULL,
    descricao_forma VARCHAR(150) NULL,
    observacoes VARCHAR(1000) NULL,
    situacao VARCHAR(15) NOT NULL,
    registrado_por_id BIGINT NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    chave_idempotencia VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    resumo_requisicao CHAR(64) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_doacao_idempotencia UNIQUE (registrado_por_id, chave_idempotencia),
    CONSTRAINT uk_doacao_id_valor UNIQUE (id, valor),
    CONSTRAINT fk_doacao_doador FOREIGN KEY (doador_id) REFERENCES pessoa (id),
    CONSTRAINT fk_doacao_registrador FOREIGN KEY (registrado_por_id) REFERENCES fisica (id),
    CONSTRAINT ck_doacao_valor CHECK (valor > 0),
    CONSTRAINT ck_doacao_doador CHECK (
        (tipo_doador = 'ANONIMA' AND doador_id IS NULL)
        OR (tipo_doador IN ('FISICA', 'JURIDICA') AND doador_id IS NOT NULL)
    ),
    CONSTRAINT ck_doacao_forma CHECK (
        (forma_recebimento = 'OUTRA' AND descricao_forma IS NOT NULL AND LENGTH(TRIM(descricao_forma)) > 0)
        OR (forma_recebimento IN ('PIX', 'DINHEIRO', 'TRANSFERENCIA_BANCARIA') AND descricao_forma IS NULL)
    ),
    CONSTRAINT ck_doacao_situacao CHECK (situacao IN ('CONFIRMADA', 'ESTORNADA')),
    INDEX idx_doacao_recebimento (data_recebimento, id)
);

CREATE TABLE movimento (
    id BIGINT NOT NULL AUTO_INCREMENT,
    caixa_id BIGINT NOT NULL,
    doacao_id BIGINT NOT NULL,
    natureza VARCHAR(20) NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    data_movimentacao DATE NOT NULL,
    registrado_por_id BIGINT NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    movimento_original_id BIGINT NULL,
    justificativa VARCHAR(1000) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_movimento_doacao_natureza UNIQUE (doacao_id, natureza),
    CONSTRAINT uk_movimento_id_doacao UNIQUE (id, doacao_id),
    CONSTRAINT uk_movimento_estorno UNIQUE (movimento_original_id),
    CONSTRAINT fk_movimento_caixa FOREIGN KEY (caixa_id) REFERENCES caixa (id),
    CONSTRAINT fk_movimento_doacao_valor FOREIGN KEY (doacao_id, valor) REFERENCES doacao_financeira (id, valor),
    CONSTRAINT fk_movimento_responsavel FOREIGN KEY (registrado_por_id) REFERENCES fisica (id),
    CONSTRAINT fk_movimento_original FOREIGN KEY (movimento_original_id, doacao_id) REFERENCES movimento (id, doacao_id),
    CONSTRAINT ck_movimento_valor CHECK (valor > 0),
    CONSTRAINT ck_movimento_natureza CHECK (
        (natureza = 'ENTRADA_DOACAO' AND movimento_original_id IS NULL AND justificativa IS NULL)
        OR (natureza = 'ESTORNO_DOACAO' AND movimento_original_id IS NOT NULL
            AND justificativa IS NOT NULL AND LENGTH(TRIM(justificativa)) > 0)
    ),
    INDEX idx_movimento_caixa_data (caixa_id, data_movimentacao, id)
);

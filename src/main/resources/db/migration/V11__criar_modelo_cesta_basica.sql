CREATE TABLE cesta_basica (
    id BIGINT NOT NULL AUTO_INCREMENT,
    identificacao VARCHAR(150) NOT NULL,
    chave_identificacao VARCHAR(150) NOT NULL,
    modalidade VARCHAR(20) NOT NULL,
    tamanho VARCHAR(1),
    descricao VARCHAR(500),
    observacoes VARCHAR(1000),
    status BOOLEAN NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_cesta_basica_chave_identificacao UNIQUE (chave_identificacao),
    CONSTRAINT ck_cesta_basica_modalidade CHECK (modalidade IN ('MENSAL', 'EMERGENCIAL')),
    CONSTRAINT ck_cesta_basica_tamanho CHECK (tamanho IS NULL OR tamanho IN ('P', 'M', 'G')),
    CONSTRAINT ck_cesta_basica_modalidade_tamanho CHECK (
        (modalidade = 'MENSAL' AND tamanho IS NOT NULL)
        OR (modalidade = 'EMERGENCIAL' AND tamanho IS NULL)
    )
);

CREATE TABLE item_cesta_basica (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cesta_id BIGINT NOT NULL,
    produto_id BIGINT NOT NULL,
    quantidade_prevista INT NOT NULL,
    condicionado_disponibilidade BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_item_cesta_basica_produto UNIQUE (cesta_id, produto_id),
    CONSTRAINT ck_item_cesta_quantidade CHECK (quantidade_prevista > 0),
    CONSTRAINT fk_item_cesta_cesta FOREIGN KEY (cesta_id) REFERENCES cesta_basica (id),
    CONSTRAINT fk_item_cesta_produto FOREIGN KEY (produto_id) REFERENCES produto (id)
);


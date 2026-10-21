CREATE TABLE IF NOT EXISTS produto (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(150) NOT NULL,
    descricao VARCHAR(500),
    status BIT(1) NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_produto_nome UNIQUE (nome)
);

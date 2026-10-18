CREATE TABLE IF NOT EXISTS oficina (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(150) NOT NULL,
    descricao VARCHAR(500),
    participacao_obrigatoria BIT(1) NOT NULL,
    status BIT(1) NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_oficina_nome UNIQUE (nome)
);

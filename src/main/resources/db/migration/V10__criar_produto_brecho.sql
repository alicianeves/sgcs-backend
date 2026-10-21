CREATE TABLE produto_brecho (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(150) NOT NULL,
    categoria VARCHAR(30) NOT NULL,
    quantidade_recebida INT NOT NULL,
    tamanho VARCHAR(50),
    estado_conservacao VARCHAR(20),
    descricao VARCHAR(500),
    valor_sugerido DECIMAL(12, 2),
    status BIT(1) NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT ck_produto_brecho_quantidade_recebida CHECK (quantidade_recebida > 0),
    CONSTRAINT ck_produto_brecho_valor_sugerido CHECK (valor_sugerido IS NULL OR valor_sugerido > 0)
);

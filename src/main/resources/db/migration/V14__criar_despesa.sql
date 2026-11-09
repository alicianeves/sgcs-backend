CREATE TABLE despesa (
    id BIGINT NOT NULL AUTO_INCREMENT,
    descricao VARCHAR(150) NOT NULL,
    tipo_despesa_id BIGINT NOT NULL,
    valor DECIMAL(12, 2) NOT NULL,
    data_vencimento DATE NOT NULL,
    observacoes VARCHAR(1000),
    status BIT NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    CONSTRAINT pk_despesa PRIMARY KEY (id),
    CONSTRAINT fk_despesa_tipo_despesa FOREIGN KEY (tipo_despesa_id) REFERENCES tipo_despesa (id),
    CONSTRAINT ck_despesa_valor_positivo CHECK (valor > 0)
);

CREATE INDEX idx_despesa_tipo_status_vencimento
    ON despesa (tipo_despesa_id, status, data_vencimento);

CREATE INDEX idx_despesa_vencimento
    ON despesa (data_vencimento);

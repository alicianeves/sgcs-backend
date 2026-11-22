CREATE TABLE tipo_atendimento_restrito (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    chave_normalizada VARCHAR(100) NOT NULL,
    descricao VARCHAR(500),
    status BIT NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    CONSTRAINT pk_tipo_atendimento_restrito PRIMARY KEY (id),
    CONSTRAINT uk_tipo_atendimento_restrito_chave UNIQUE (chave_normalizada)
);

CREATE INDEX idx_tipo_atendimento_restrito_status_nome
    ON tipo_atendimento_restrito (status, nome);

CREATE TABLE atendimento_restrito (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contexto_criptografico CHAR(36) NOT NULL,
    fisica_id BIGINT NOT NULL,
    tipo_id BIGINT NOT NULL,
    data_hora_atendimento DATETIME(6) NOT NULL,
    relato_criptografado LONGTEXT NOT NULL,
    observacoes_criptografadas LONGTEXT,
    autor_original_id BIGINT NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    atualizado_por_id BIGINT,
    data_atualizacao DATETIME(6),
    versao BIGINT NOT NULL DEFAULT 0,
    chave_idempotencia VARCHAR(128) NOT NULL,
    resumo_requisicao CHAR(64) NOT NULL,
    CONSTRAINT pk_atendimento_restrito PRIMARY KEY (id),
    CONSTRAINT uk_atendimento_restrito_contexto UNIQUE (contexto_criptografico),
    CONSTRAINT uk_atendimento_restrito_idempotencia UNIQUE (autor_original_id, chave_idempotencia),
    CONSTRAINT fk_atendimento_restrito_fisica FOREIGN KEY (fisica_id) REFERENCES fisica (id),
    CONSTRAINT fk_atendimento_restrito_tipo FOREIGN KEY (tipo_id) REFERENCES tipo_atendimento_restrito (id),
    CONSTRAINT fk_atendimento_restrito_autor FOREIGN KEY (autor_original_id) REFERENCES fisica (id),
    CONSTRAINT fk_atendimento_restrito_atualizador FOREIGN KEY (atualizado_por_id) REFERENCES fisica (id)
);

CREATE INDEX idx_atendimento_restrito_pessoa_data
    ON atendimento_restrito (fisica_id, data_hora_atendimento, id);

CREATE INDEX idx_atendimento_restrito_tipo_data
    ON atendimento_restrito (tipo_id, data_hora_atendimento, id);

CREATE INDEX idx_atendimento_restrito_data
    ON atendimento_restrito (data_hora_atendimento, id);

CREATE TABLE atendimento_restrito_versao (
    id BIGINT NOT NULL AUTO_INCREMENT,
    atendimento_id BIGINT NOT NULL,
    numero_versao BIGINT NOT NULL,
    tipo_id BIGINT NOT NULL,
    data_hora_atendimento DATETIME(6) NOT NULL,
    relato_criptografado LONGTEXT NOT NULL,
    observacoes_criptografadas LONGTEXT,
    alterado_por_id BIGINT NOT NULL,
    data_alteracao DATETIME(6) NOT NULL,
    motivo_alteracao VARCHAR(500) NOT NULL,
    CONSTRAINT pk_atendimento_restrito_versao PRIMARY KEY (id),
    CONSTRAINT uk_atendimento_restrito_versao UNIQUE (atendimento_id, numero_versao),
    CONSTRAINT fk_atendimento_restrito_versao_atendimento FOREIGN KEY (atendimento_id) REFERENCES atendimento_restrito (id),
    CONSTRAINT fk_atendimento_restrito_versao_tipo FOREIGN KEY (tipo_id) REFERENCES tipo_atendimento_restrito (id),
    CONSTRAINT fk_atendimento_restrito_versao_autor FOREIGN KEY (alterado_por_id) REFERENCES fisica (id)
);

CREATE INDEX idx_atendimento_restrito_versao_data
    ON atendimento_restrito_versao (atendimento_id, numero_versao DESC);

CREATE TABLE auditoria_atendimento_restrito (
    id BIGINT NOT NULL AUTO_INCREMENT,
    atendimento_id BIGINT,
    ator_id BIGINT NOT NULL,
    operacao VARCHAR(50) NOT NULL,
    resultado VARCHAR(20) NOT NULL,
    data_hora DATETIME(6) NOT NULL,
    correlacao CHAR(36) NOT NULL,
    codigo_resultado VARCHAR(80),
    quantidade_resultados INT,
    CONSTRAINT pk_auditoria_atendimento_restrito PRIMARY KEY (id),
    CONSTRAINT fk_auditoria_atendimento FOREIGN KEY (atendimento_id) REFERENCES atendimento_restrito (id),
    CONSTRAINT fk_auditoria_atendimento_ator FOREIGN KEY (ator_id) REFERENCES fisica (id)
);

CREATE INDEX idx_auditoria_atendimento_restrito_atendimento
    ON auditoria_atendimento_restrito (atendimento_id, data_hora DESC);

CREATE INDEX idx_auditoria_atendimento_restrito_ator
    ON auditoria_atendimento_restrito (ator_id, data_hora DESC);

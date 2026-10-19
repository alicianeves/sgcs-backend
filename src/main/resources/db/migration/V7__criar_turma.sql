CREATE TABLE IF NOT EXISTS turma (
    id BIGINT NOT NULL AUTO_INCREMENT,
    oficina_id BIGINT NOT NULL,
    identificacao VARCHAR(150) NOT NULL,
    dia_semana VARCHAR(20) NOT NULL,
    horario_inicio TIME NOT NULL,
    horario_fim TIME NOT NULL,
    instrutor_id BIGINT NOT NULL,
    status BIT(1) NOT NULL,
    data_criacao DATETIME(6) NOT NULL,
    data_inativacao DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_turma_oficina_identificacao UNIQUE (oficina_id, identificacao),
    CONSTRAINT fk_turma_oficina FOREIGN KEY (oficina_id) REFERENCES oficina (id),
    CONSTRAINT fk_turma_instrutor FOREIGN KEY (instrutor_id) REFERENCES fisica (id)
);

CREATE INDEX idx_turma_oficina_status ON turma (oficina_id, status);
CREATE INDEX idx_turma_instrutor_agenda ON turma (instrutor_id, dia_semana, status);

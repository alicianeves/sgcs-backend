ALTER TABLE evento
    ADD COLUMN titulo_normalizado VARCHAR(150) NULL AFTER titulo;

UPDATE evento
SET titulo = REGEXP_REPLACE(TRIM(titulo), '[[:space:]]+', ' '),
    titulo_normalizado = LOWER(REGEXP_REPLACE(TRIM(titulo), '[[:space:]]+', ' '));

ALTER TABLE evento
    MODIFY COLUMN titulo_normalizado VARCHAR(150) NOT NULL,
    ADD INDEX idx_evento_conflito (
        proprietario_id,
        status,
        titulo_normalizado,
        data_inicio,
        data_fim
    );

CREATE TABLE evento_titulo_lock (
    proprietario_id BIGINT NOT NULL,
    titulo_normalizado VARCHAR(150) NOT NULL,
    PRIMARY KEY (proprietario_id, titulo_normalizado),
    CONSTRAINT fk_evento_titulo_lock_proprietario
        FOREIGN KEY (proprietario_id) REFERENCES fisica (id)
);

INSERT INTO evento_titulo_lock (proprietario_id, titulo_normalizado)
SELECT DISTINCT proprietario_id, titulo_normalizado
FROM evento;

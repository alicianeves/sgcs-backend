ALTER TABLE evento
    ADD COLUMN data_inicio DATE NULL AFTER publico_alvo,
    ADD COLUMN horario_inicio TIME NULL AFTER data_inicio,
    ADD COLUMN data_fim DATE NULL AFTER horario_inicio,
    ADD COLUMN horario_fim TIME NULL AFTER data_fim;

UPDATE evento
SET data_inicio = data_evento,
    data_fim = data_evento,
    horario_inicio = CASE WHEN dia_inteiro = 1 THEN NULL ELSE horario END,
    horario_fim = CASE
        WHEN dia_inteiro = 1 THEN NULL
        WHEN horario < '23:00:00' THEN ADDTIME(horario, '01:00:00')
        ELSE '23:59:59'
    END;

ALTER TABLE evento
    MODIFY COLUMN data_inicio DATE NOT NULL,
    MODIFY COLUMN data_fim DATE NOT NULL;

DROP INDEX idx_evento_data ON evento;

ALTER TABLE evento
    DROP COLUMN data_evento,
    DROP COLUMN horario,
    ADD INDEX idx_evento_periodo (data_inicio, data_fim);

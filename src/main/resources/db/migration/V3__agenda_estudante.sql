-- =========================================================
-- Agenda academica do estudante (RF01 a RF18)
-- Cada registro pertence a um usuario (RNF04): as consultas sempre filtram por usuario_id.
-- =========================================================

-- RF01: o estudante faz login com o e-mail, que pode ter mais de 60 caracteres
ALTER TABLE usuario ALTER COLUMN login TYPE VARCHAR(150);

-- RF02 / RF03: disciplinas cadastradas pelo proprio estudante
CREATE TABLE agenda_disciplina (
    id                  BIGSERIAL PRIMARY KEY,
    usuario_id          BIGINT        NOT NULL REFERENCES usuario(id),
    nome                VARCHAR(150)  NOT NULL,
    professor           VARCHAR(150)  NOT NULL,
    carga_horaria       INTEGER       NOT NULL CHECK (carga_horaria > 0),            -- RN01 (em horas)
    data_inicio         DATE          NOT NULL,
    data_fim            DATE          NOT NULL,
    frequencia_minima   NUMERIC(5,2)  NOT NULL DEFAULT 75
                        CHECK (frequencia_minima > 0 AND frequencia_minima <= 100),     -- RN03
    contagem_frequencia VARCHAR(15)   NOT NULL DEFAULT 'POR_HORA_AULA',              -- RN04
    duracao_hora_aula   INTEGER       NOT NULL DEFAULT 60
                        CHECK (duracao_hora_aula BETWEEN 1 AND 240),                   -- minutos
    nota_maxima         NUMERIC(6,2)  NOT NULL DEFAULT 10 CHECK (nota_maxima > 0),     -- RN05
    media_aprovacao     NUMERIC(6,2)  NOT NULL DEFAULT 6 CHECK (media_aprovacao >= 0),
    data_cadastro       TIMESTAMP     NOT NULL DEFAULT NOW(),
    CHECK (data_fim >= data_inicio),
    CHECK (media_aprovacao <= nota_maxima)
);
CREATE INDEX idx_agenda_disciplina_usuario ON agenda_disciplina(usuario_id);

-- RF03: dias da semana e horarios das aulas
CREATE TABLE agenda_horario (
    id              BIGSERIAL PRIMARY KEY,
    disciplina_id   BIGINT      NOT NULL REFERENCES agenda_disciplina(id) ON DELETE CASCADE,
    dia_semana      VARCHAR(10) NOT NULL,
    hora_inicio     TIME        NOT NULL,
    hora_fim        TIME        NOT NULL,
    CHECK (hora_fim > hora_inicio)
);
CREATE INDEX idx_agenda_horario_disciplina ON agenda_horario(disciplina_id);

-- RF06: feriados, recessos e dias sem aula (valem para todas as disciplinas do estudante)
CREATE TABLE agenda_dia_sem_aula (
    id              BIGSERIAL PRIMARY KEY,
    usuario_id      BIGINT       NOT NULL REFERENCES usuario(id),
    tipo            VARCHAR(15)  NOT NULL,   -- FERIADO / RECESSO / SEM_AULA
    descricao       VARCHAR(200) NOT NULL,
    data_inicio     DATE         NOT NULL,
    data_fim        DATE         NOT NULL,
    CHECK (data_fim >= data_inicio)
);
CREATE INDEX idx_agenda_dia_sem_aula_usuario ON agenda_dia_sem_aula(usuario_id);

-- RF08: alteracoes no cronograma (cancelamentos e reposicoes)
CREATE TABLE agenda_alteracao (
    id              BIGSERIAL PRIMARY KEY,
    disciplina_id   BIGINT       NOT NULL REFERENCES agenda_disciplina(id) ON DELETE CASCADE,
    tipo            VARCHAR(15)  NOT NULL,   -- CANCELAMENTO / REPOSICAO
    data            DATE         NOT NULL,
    hora_inicio     TIME         NOT NULL,
    hora_fim        TIME         NOT NULL,
    motivo          VARCHAR(300),
    data_cadastro   TIMESTAMP    NOT NULL DEFAULT NOW(),
    CHECK (hora_fim > hora_inicio),
    UNIQUE (disciplina_id, tipo, data, hora_inicio)
);

-- RF09: presenca ou falta em cada aula (identificada por data + hora de inicio)
CREATE TABLE agenda_presenca (
    id              BIGSERIAL PRIMARY KEY,
    disciplina_id   BIGINT      NOT NULL REFERENCES agenda_disciplina(id) ON DELETE CASCADE,
    data            DATE        NOT NULL,
    hora_inicio     TIME        NOT NULL,
    presente        BOOLEAN     NOT NULL,
    data_registro   TIMESTAMP   NOT NULL DEFAULT NOW(),
    UNIQUE (disciplina_id, data, hora_inicio)
);

-- RF13 a RF16: provas, avaliacoes, trabalhos e atividades (com nota opcional)
CREATE TABLE agenda_atividade (
    id              BIGSERIAL PRIMARY KEY,
    disciplina_id   BIGINT        NOT NULL REFERENCES agenda_disciplina(id) ON DELETE CASCADE,
    tipo            VARCHAR(15)   NOT NULL,   -- PROVA / AVALIACAO / TRABALHO / ATIVIDADE
    titulo          VARCHAR(150)  NOT NULL,
    descricao       VARCHAR(1000),
    data_entrega    DATE          NOT NULL,   -- RN06
    status          VARCHAR(10)   NOT NULL,   -- PENDENTE / CONCLUIDA
    nota            NUMERIC(6,2)  CHECK (nota >= 0),
    peso            NUMERIC(6,2)  NOT NULL DEFAULT 1 CHECK (peso > 0),
    data_conclusao  TIMESTAMP,
    data_cadastro   TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_agenda_atividade_disciplina ON agenda_atividade(disciplina_id);

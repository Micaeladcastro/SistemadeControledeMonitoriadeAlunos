-- Banco proprio do ms-autenticacao: somente identidade e acesso.
-- docente_id / discente_id sao REFERENCIAS (sem FK) aos cadastros que vivem nos
-- microservicos ms-docente e ms-discente (cada microservico tem o seu banco).
CREATE TABLE usuario (
    id              BIGSERIAL PRIMARY KEY,
    login           VARCHAR(60)  NOT NULL UNIQUE,
    senha           VARCHAR(100) NOT NULL,
    nome            VARCHAR(150) NOT NULL,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    docente_id      BIGINT,
    discente_id     BIGINT,
    data_cadastro   TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Um usuario pode acumular mais de um perfil
CREATE TABLE usuario_perfil (
    usuario_id  BIGINT      NOT NULL REFERENCES usuario(id),
    perfil      VARCHAR(20) NOT NULL,
    PRIMARY KEY (usuario_id, perfil)
);

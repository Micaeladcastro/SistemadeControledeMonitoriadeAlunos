package br.ucsal.monitoria.gateway.orquestrador;

/**
 * Cadastros cujo login e criado/sincronizado no ms-autenticacao pelo orquestrador.
 * Regra do monolito: login = matricula, e o login acompanha o status do cadastro.
 */
public enum TipoCadastro {
    DOCENTE("docente", "/api/docentes", "COLABORADOR", "docenteId"),
    DISCENTE("discente", "/api/discentes", "USUARIO", "discenteId");

    /** chave em app.servicos.* com o nome do microservico no Eureka */
    final String chaveServico;
    final String caminho;
    final String perfil;
    final String campoId;

    TipoCadastro(String chaveServico, String caminho, String perfil, String campoId) {
        this.chaveServico = chaveServico;
        this.caminho = caminho;
        this.perfil = perfil;
        this.campoId = campoId;
    }
}

package br.ucsal.monitoria.relatoriogerencial.exception;

/** Outro microservico necessario para a operacao nao respondeu. Retorna HTTP 503. */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String servico, Throwable causa) {
        super("O servico " + servico + " esta indisponivel no momento. Tente novamente.", causa);
    }
}

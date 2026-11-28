package br.ucsal.monitoria.centroacademico.exception;

public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String servico, Throwable causa) {
        super("O servico " + servico + " esta indisponivel no momento. Tente novamente.", causa);
    }
}

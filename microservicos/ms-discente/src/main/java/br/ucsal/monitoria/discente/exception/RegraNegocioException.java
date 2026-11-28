package br.ucsal.monitoria.discente.exception;

/** Violacao de uma regra de negocio. Retorna HTTP 422. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}

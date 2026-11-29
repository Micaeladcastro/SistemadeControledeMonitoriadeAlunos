package br.ucsal.monitoria.curso.exception;

/** Violacao de uma regra de negocio. Retorna HTTP 422. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}

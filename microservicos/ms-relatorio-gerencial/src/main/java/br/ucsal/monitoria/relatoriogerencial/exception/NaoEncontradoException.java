package br.ucsal.monitoria.relatoriogerencial.exception;

/** Registro inexistente. Retorna HTTP 404. */
public class NaoEncontradoException extends RuntimeException {

    public NaoEncontradoException(String recurso, Object id) {
        super(recurso + " nao encontrado(a): " + id);
    }
}

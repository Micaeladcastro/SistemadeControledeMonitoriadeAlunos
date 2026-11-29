package monitoria;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Padroniza os erros no mesmo formato do monolito: {status, erro, mensagem, campos?}.
 * 400 = validacao, 404 = nao encontrado, 409 = restricao do banco, 422 = regra de negocio.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ErroResponse(int status, String erro, String mensagem, Map<String, String> campos) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError f : e.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(f.getField(), f.getDefaultMessage());
        }
        return resposta(HttpStatus.BAD_REQUEST, "Dados invalidos", campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoInvalido(HttpMessageNotReadableException e) {
        return resposta(HttpStatus.BAD_REQUEST, "Corpo da requisicao ausente ou mal formatado (confira datas, horas e enums)", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> tipoInvalido(MethodArgumentTypeMismatchException e) {
        return resposta(HttpStatus.BAD_REQUEST, "Valor invalido para o parametro " + e.getName(), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> integridade(DataIntegrityViolationException e) {
        return resposta(HttpStatus.CONFLICT, "Violacao de restricao do banco de dados (registro duplicado ou vinculado)", null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErroResponse> status(ResponseStatusException e) {
        HttpStatusCode code = e.getStatusCode();
        String msg = e.getReason() != null ? e.getReason() : "Erro";
        return resposta(code, msg, null);
    }

    private ResponseEntity<ErroResponse> resposta(HttpStatusCode code, String mensagem, Map<String, String> campos) {
        HttpStatus hs = HttpStatus.resolve(code.value());
        String erro = hs != null ? hs.getReasonPhrase() : "Erro";
        // Content-Type explicito: o PDF do relatorio tem Accept diferente de JSON
        return ResponseEntity.status(code)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErroResponse(code.value(), erro, mensagem, campos));
    }
}

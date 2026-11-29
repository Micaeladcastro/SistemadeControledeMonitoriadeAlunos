package br.ucsal.monitoria.discente.client;

import br.ucsal.monitoria.discente.dto.CursoResumoDto;
import br.ucsal.monitoria.discente.exception.NaoEncontradoException;
import br.ucsal.monitoria.discente.exception.ServicoIndisponivelException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Chamadas ao ms-curso, localizado pelo Service Discovery (Eureka). */
@Component
public class CursoClient {

    private static final Logger log = LoggerFactory.getLogger(CursoClient.class);

    private final RestClient restClient;

    public CursoClient(RestClient.Builder builder, @Value("${app.servicos.curso-url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    /** Busca um curso. Lanca 404 se ele nao existir e 503 se o ms-curso nao responder. */
    public CursoResumoDto buscar(Long id) {
        try {
            return restClient.get().uri("/api/cursos/{id}", id).retrieve().body(CursoResumoDto.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new NaoEncontradoException("Curso", id);
            }
            throw new ServicoIndisponivelException("ms-curso", e);
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("ms-curso", e);
        }
    }

    /** Todos os cursos por id; vazio se o ms-curso estiver fora do ar (a listagem usa as copias do cadastro). */
    public Map<Long, CursoResumoDto> todosPorId() {
        try {
            List<CursoResumoDto> lista = restClient.get().uri("/api/cursos").retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return lista == null ? Map.of()
                    : lista.stream().collect(Collectors.toMap(CursoResumoDto::id, c -> c, (a, b) -> a));
        } catch (RestClientException | IllegalStateException e) {
            log.warn("ms-curso indisponivel; usando os dados guardados no cadastro do discente: {}", e.getMessage());
            return Map.of();
        }
    }
}

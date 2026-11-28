package br.ucsal.monitoria.docente.client;

import br.ucsal.monitoria.docente.dto.CentroAcademicoResumoDto;
import br.ucsal.monitoria.docente.exception.NaoEncontradoException;
import br.ucsal.monitoria.docente.exception.ServicoIndisponivelException;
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
import java.util.function.Function;
import java.util.stream.Collectors;

/** Chamadas ao ms-centro-academico, localizado pelo Service Discovery (Eureka). */
@Component
public class CentroAcademicoClient {

    private static final Logger log = LoggerFactory.getLogger(CentroAcademicoClient.class);

    private final RestClient restClient;

    public CentroAcademicoClient(RestClient.Builder builder, @Value("${app.servicos.centro-academico-url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    /** Busca um CA. Lanca 404 se ele nao existir e 503 se o ms-centro-academico nao responder. */
    public CentroAcademicoResumoDto buscar(Long id) {
        try {
            return restClient.get().uri("/api/centros-academicos/{id}", id).retrieve()
                    .body(CentroAcademicoResumoDto.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new NaoEncontradoException("Centro Academico", id);
            }
            throw new ServicoIndisponivelException("ms-centro-academico", e);
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("ms-centro-academico", e);
        }
    }

    /**
     * Todos os CAs indexados por id (a resposta ja traz a sigla da IES), para montar as listagens com dados atuais.
     * Se o ms-centro-academico estiver fora do ar, devolve um mapa vazio e a listagem usa as copias do cadastro.
     */
    public Map<Long, CentroAcademicoResumoDto> todosPorId() {
        try {
            List<CentroAcademicoResumoDto> lista = restClient.get().uri("/api/centros-academicos").retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return lista == null ? Map.of()
                    : lista.stream().collect(Collectors.toMap(CentroAcademicoResumoDto::id, Function.identity(), (a, b) -> a));
        } catch (RestClientException | IllegalStateException e) {
            log.warn("ms-centro-academico indisponivel; usando as siglas guardadas no cadastro: {}", e.getMessage());
            return Map.of();
        }
    }
}

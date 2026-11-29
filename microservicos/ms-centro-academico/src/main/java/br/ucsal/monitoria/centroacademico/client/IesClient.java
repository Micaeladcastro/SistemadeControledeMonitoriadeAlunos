package br.ucsal.monitoria.centroacademico.client;

import br.ucsal.monitoria.centroacademico.dto.IesResumoDto;
import br.ucsal.monitoria.centroacademico.exception.NaoEncontradoException;
import br.ucsal.monitoria.centroacademico.exception.ServicoIndisponivelException;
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

@Component
public class IesClient {

    private static final Logger log = LoggerFactory.getLogger(IesClient.class);

    private final RestClient restClient;

    public IesClient(RestClient.Builder builder, @Value("${app.servicos.ies-url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    public IesResumoDto buscar(Long iesId) {
        try {
            return restClient.get().uri("/api/ies/{id}", iesId).retrieve().body(IesResumoDto.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new NaoEncontradoException("IES", iesId);
            }
            throw new ServicoIndisponivelException("ms-ies", e);
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("ms-ies", e);
        }
    }

    public Map<Long, String> siglasPorId() {
        try {
            List<IesResumoDto> lista = restClient.get().uri("/api/ies").retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return lista == null ? Map.of()
                    : lista.stream().collect(Collectors.toMap(IesResumoDto::id, IesResumoDto::sigla, (a, b) -> a));
        } catch (RestClientException | IllegalStateException e) {
            log.warn("ms-ies indisponivel; usando a sigla guardada no cadastro do CA: {}", e.getMessage());
            return Map.of();
        }
    }
}

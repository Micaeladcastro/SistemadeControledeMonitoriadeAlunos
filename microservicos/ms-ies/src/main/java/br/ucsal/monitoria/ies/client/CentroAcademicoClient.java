package br.ucsal.monitoria.ies.client;

import br.ucsal.monitoria.ies.exception.ServicoIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class CentroAcademicoClient {

    private final RestClient restClient;

    public CentroAcademicoClient(RestClient.Builder builder,
                                 @Value("${app.servicos.centro-academico-url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    public boolean existeCentroAcademicoNaIes(Long iesId) {
        try {
            List<Map<String, Object>> lista = restClient.get()
                    .uri("/api/centros-academicos?iesId={id}", iesId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return lista != null && !lista.isEmpty();
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("ms-centro-academico", e);
        }
    }
}

package br.ucsal.monitoria.disciplina.client;

import br.ucsal.monitoria.disciplina.exception.ServicoIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** Consulta o ms-monitoria para saber se uma disciplina ja tem monitorias (regra de exclusao). */
@Component
public class MonitoriaClient {

    private final RestClient restClient;

    public MonitoriaClient(RestClient.Builder builder, @Value("${app.servicos.monitoria-url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    /** GET /api/monitorias?disciplinaId={id} no ms-monitoria. */
    public boolean existeMonitoria(Long disciplinaId) {
        try {
            List<Map<String, Object>> lista = restClient.get().uri("/api/monitorias?disciplinaId={id}", disciplinaId)
                    .retrieve().body(new ParameterizedTypeReference<>() {
                    });
            return lista != null && !lista.isEmpty();
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("ms-monitoria", e);
        }
    }
}

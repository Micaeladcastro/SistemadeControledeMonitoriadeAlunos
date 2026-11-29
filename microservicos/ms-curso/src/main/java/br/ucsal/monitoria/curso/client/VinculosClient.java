package br.ucsal.monitoria.curso.client;

import br.ucsal.monitoria.curso.exception.ServicoIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Consulta os servicos que guardam registros vinculados a um curso (disciplinas e discentes).
 * Usado na regra "so exclui curso sem historico".
 */
@Component
public class VinculosClient {

    private final RestClient disciplinaClient;
    private final RestClient discenteClient;

    public VinculosClient(RestClient.Builder builder,
                          @Value("${app.servicos.disciplina-url}") String disciplinaUrl,
                          @Value("${app.servicos.discente-url}") String discenteUrl) {
        this.disciplinaClient = builder.clone().baseUrl(disciplinaUrl).build();
        this.discenteClient = builder.clone().baseUrl(discenteUrl).build();
    }

    /** GET /api/disciplinas?cursoId={id} no ms-disciplina. */
    public boolean existeDisciplina(Long cursoId) {
        return existe(disciplinaClient, "/api/disciplinas?cursoId={id}", cursoId, "ms-disciplina");
    }

    /** GET /api/discentes?cursoId={id} no ms-discente. */
    public boolean existeDiscente(Long cursoId) {
        return existe(discenteClient, "/api/discentes?cursoId={id}", cursoId, "ms-discente");
    }

    private boolean existe(RestClient client, String uri, Long id, String servico) {
        try {
            List<Map<String, Object>> lista = client.get().uri(uri, id).retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return lista != null && !lista.isEmpty();
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException(servico, e);
        }
    }
}

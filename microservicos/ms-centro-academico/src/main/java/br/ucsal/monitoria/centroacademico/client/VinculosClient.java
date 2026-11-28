package br.ucsal.monitoria.centroacademico.client;

import br.ucsal.monitoria.centroacademico.exception.ServicoIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class VinculosClient {

    private final RestClient cursoClient;
    private final RestClient docenteClient;

    public VinculosClient(RestClient.Builder builder,
                          @Value("${app.servicos.curso-url}") String cursoUrl,
                          @Value("${app.servicos.docente-url}") String docenteUrl) {
        this.cursoClient = builder.clone().baseUrl(cursoUrl).build();
        this.docenteClient = builder.clone().baseUrl(docenteUrl).build();
    }

    public boolean existeCurso(Long centroAcademicoId) {
        return existe(cursoClient, "/api/cursos?centroAcademicoId={id}", centroAcademicoId, "ms-curso");
    }

    public boolean existeDocente(Long centroAcademicoId) {
        return existe(docenteClient, "/api/docentes?centroAcademicoId={id}", centroAcademicoId, "ms-docente");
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

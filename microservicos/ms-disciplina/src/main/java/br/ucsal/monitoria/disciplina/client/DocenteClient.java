package br.ucsal.monitoria.disciplina.client;

import br.ucsal.monitoria.disciplina.dto.DocenteResumoDto;
import br.ucsal.monitoria.disciplina.exception.AcessoNegadoException;
import br.ucsal.monitoria.disciplina.exception.ServicoIndisponivelException;
import br.ucsal.monitoria.disciplina.model.Status;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Chamadas ao ms-docente, localizado pelo Service Discovery (Eureka). */
@Component
public class DocenteClient {

    private final RestClient restClient;

    public DocenteClient(RestClient.Builder builder, @Value("${app.servicos.docente-url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    /**
     * Cadastro de docente do usuario logado (GET /api/docentes/me, com o token repassado).
     * Lanca 403 se o usuario nao for docente ou se o cadastro estiver inativo.
     */
    public DocenteResumoDto docenteLogado() {
        DocenteResumoDto docente;
        try {
            docente = restClient.get().uri("/api/docentes/me").retrieve().body(DocenteResumoDto.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND || e.getStatusCode() == HttpStatus.FORBIDDEN) {
                throw new AcessoNegadoException("O usuario logado nao possui cadastro de docente");
            }
            throw new ServicoIndisponivelException("ms-docente", e);
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException("ms-docente", e);
        }
        if (docente == null) {
            throw new AcessoNegadoException("O usuario logado nao possui cadastro de docente");
        }
        if (docente.status() != Status.ATIVO) {
            throw new AcessoNegadoException("Cadastro de docente inativo");
        }
        return docente;
    }
}

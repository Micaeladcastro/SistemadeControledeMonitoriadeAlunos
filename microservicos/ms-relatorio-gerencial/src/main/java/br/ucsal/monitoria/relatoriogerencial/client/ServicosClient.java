package br.ucsal.monitoria.relatoriogerencial.client;

import br.ucsal.monitoria.relatoriogerencial.exception.AcessoNegadoException;
import br.ucsal.monitoria.relatoriogerencial.exception.ServicoIndisponivelException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Consulta os outros microservicos pelo NOME (resolvido no Eureka pelo @LoadBalanced), repassando o token.
 * Cada servico continua aplicando as proprias regras de acesso.
 */
@Component
public class ServicosClient {

    private final RestClient restClient;

    public ServicosClient(RestClient.Builder builder) {
        this.restClient = builder.clone().build();
    }

    /** GET http://{servico}{uri} que devolve uma lista JSON. */
    public List<Map<String, Object>> lista(String servico, String uri, Object... variaveis) {
        try {
            List<Map<String, Object>> lista = restClient.get().uri("http://" + servico + uri, variaveis).retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return lista == null ? List.of() : lista;
        } catch (HttpClientErrorException e) {
            throw traduzir(servico, e);
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException(servico, e);
        }
    }

    /** GET http://{servico}{uri} que devolve um objeto JSON. */
    public Map<String, Object> objeto(String servico, String uri, Object... variaveis) {
        try {
            return restClient.get().uri("http://" + servico + uri, variaveis).retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (HttpClientErrorException e) {
            throw traduzir(servico, e);
        } catch (RestClientException | IllegalStateException e) {
            throw new ServicoIndisponivelException(servico, e);
        }
    }

    private RuntimeException traduzir(String servico, HttpClientErrorException e) {
        if (e.getStatusCode() == HttpStatus.FORBIDDEN || e.getStatusCode() == HttpStatus.NOT_FOUND) {
            return new AcessoNegadoException("Acesso negado aos dados do " + servico);
        }
        return new ServicoIndisponivelException(servico, e);
    }
}

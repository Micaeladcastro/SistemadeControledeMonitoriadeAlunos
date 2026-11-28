package relatorio;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.client.RestTemplate;
@SpringBootApplication public class RelatorioApplication { public static void main(String[] args) { SpringApplication.run(RelatorioApplication.class,args); } @Bean @LoadBalanced RestTemplate restTemplate() { return new RestTemplate(); } }
package monitoria;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.client.RestTemplate;
@SpringBootApplication public class MonitoriaApplication { public static void main(String[] args) { SpringApplication.run(MonitoriaApplication.class,args); } @Bean @LoadBalanced RestTemplate restTemplate() { return new RestTemplate(); } }
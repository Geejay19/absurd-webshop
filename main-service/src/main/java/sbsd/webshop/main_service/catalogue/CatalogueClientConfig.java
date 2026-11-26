package sbsd.webshop.main_service.catalogue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.client.HttpGraphQlClient;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class CatalogueClientConfig {

    // This is the Product Service's own, internal address — NOT the gateway.
    // Service-to-service calls go direct, on the internal network; only
    // traffic from outside the system goes through the gateway on 8080.
    @Bean
    HttpGraphQlClient productGraphQlClient(@Value("${catalogue.base-url}") String baseUrl) {
        WebClient webClient = WebClient.create(baseUrl);
        return HttpGraphQlClient.builder(webClient).build();
    }
}

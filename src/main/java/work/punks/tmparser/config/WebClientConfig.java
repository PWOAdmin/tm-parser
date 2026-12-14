package work.punks.tmparser.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class WebClientConfig {
    @Value("${technomedia.search-endpoint}")
    private String endpoint;

    @Bean
    public RestClient technomediaRestClient() {
        return RestClient.builder()
                .baseUrl(endpoint)
                .build();
    }
}

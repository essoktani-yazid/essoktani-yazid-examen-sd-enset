package ma.enset.banque.transfer;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Component
class BeneficiaryDirectory {
    private final RestClient client;

    BeneficiaryDirectory(@LoadBalanced RestClient.Builder builder) {
        client = builder.baseUrl("http://beneficiary-service").build();
    }

    void requireBeneficiary(UUID id) {
        try {
            client.get().uri("/api/beneficiaries/{id}", id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound error) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Bénéficiaire introuvable.");
        } catch (RestClientException | IllegalStateException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le service des bénéficiaires est indisponible.", error);
        }
    }
}

@Configuration(proxyBeanMethods = false)
class DirectoryClientConfiguration {
    @Bean
    @LoadBalanced
    RestClient.Builder directoryClient() {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(3000);
        requestFactory.setReadTimeout(3000);
        return RestClient.builder().requestFactory(requestFactory);
    }
}

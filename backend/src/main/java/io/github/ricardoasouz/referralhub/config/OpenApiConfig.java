package io.github.ricardoasouz.referralhub.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/** OpenAPI document served at /v3/api-docs, with Swagger UI at /swagger-ui.html. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI referralHubOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Referral Hub API")
                .version("v1")
                .description("Outpatient referral intake (JSON and XML), triage and waiting-time reporting. "
                        + "Synthetic data only."));
    }
}

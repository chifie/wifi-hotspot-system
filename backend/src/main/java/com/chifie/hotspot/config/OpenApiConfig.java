package com.chifie.hotspot.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds the Authorize button to Swagger UI at /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI hotspotApi() {
		return new OpenAPI()
				.info(new Info().title("WiFi Hotspot API").version("v1"))
				.components(new Components()
						.addSecuritySchemes("admin", new SecurityScheme()
								.type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))
						.addSecuritySchemes("gateway", new SecurityScheme()
								.type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER)
								.name(GatewayApiKeyFilter.HEADER)))
				.addSecurityItem(new SecurityRequirement().addList("admin"))
				.addSecurityItem(new SecurityRequirement().addList("gateway"));
	}

}

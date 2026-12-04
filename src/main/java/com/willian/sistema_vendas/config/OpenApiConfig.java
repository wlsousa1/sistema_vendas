package com.willian.sistema_vendas.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * Documentação Swagger: http://localhost:8080/swagger-ui.html
 * O botão "Authorize" pede e-mail e senha (HTTP Basic), aplicados a todos os endpoints.
 */
@Configuration
@OpenAPIDefinition(
		info = @Info(
				title = "API Sistema de Vendas",
				version = "1.0.0",
				description = "API REST para controle de vendas: usuários (ADMIN e VENDEDOR), produtos com estoque "
						+ "e vendas com itens, baixa e devolução de estoque.\n\n"
						+ "**Usuários de teste:** admin@vendas.com / admin123 (ADMIN) · "
						+ "joao@vendas.com / vendedor123 (VENDEDOR) · maria@vendas.com / vendedor123 (VENDEDOR)",
				contact = @Contact(name = "Willian Sousa")),
		security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(
		name = "basicAuth",
		type = SecuritySchemeType.HTTP,
		scheme = "basic",
		description = "Use o e-mail como usuário e a senha cadastrada.")
public class OpenApiConfig {
}

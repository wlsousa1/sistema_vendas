package com.willian.sistema_vendas.config;

import java.io.IOException;
import java.time.Instant;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Autenticação HTTP Basic com os usuários do banco e autorização por perfil.
 *
 * Permissões:
 * - Swagger e console do H2: livres.
 * - GET /usuarios/me: qualquer usuário autenticado (vê os próprios dados).
 * - /usuarios/**: somente ADMIN.
 * - GET /produtos/**: ADMIN e VENDEDOR. Cadastrar/alterar/excluir produto: somente ADMIN.
 * - /vendas/**: ADMIN e VENDEDOR (o vendedor só mexe nas próprias). DELETE /vendas/{id}: somente ADMIN.
 */
@Configuration
public class SecurityConfig {

	private static final String ADMIN = "ADMIN";
	private static final String VENDEDOR = "VENDEDOR";

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
				// API REST sem sessão e sem formulário: CSRF não se aplica
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				// O console do H2 é aberto dentro de um <frame>
				.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
						.requestMatchers("/h2-console/**").permitAll()
						.requestMatchers("/error").permitAll()

						.requestMatchers(HttpMethod.GET, "/usuarios/me").authenticated()
						.requestMatchers("/usuarios/**").hasRole(ADMIN)

						.requestMatchers(HttpMethod.GET, "/produtos/**").hasAnyRole(ADMIN, VENDEDOR)
						.requestMatchers("/produtos/**").hasRole(ADMIN)

						.requestMatchers(HttpMethod.DELETE, "/vendas/**").hasRole(ADMIN)
						.requestMatchers("/vendas/**").hasAnyRole(ADMIN, VENDEDOR)

						.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(naoAutenticado()))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(naoAutenticado())
						.accessDeniedHandler(acessoNegado()));

		return http.build();
	}

	/** BCrypt: a senha é guardada como hash, nunca em texto puro. */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/** 401: sem credenciais, e-mail/senha errados ou usuário desativado. */
	private AuthenticationEntryPoint naoAutenticado() {
		return (request, response, exception) -> {
			response.setHeader("WWW-Authenticate", "Basic realm=\"sistema_vendas\"");
			escreverErro(response, request, HttpStatus.UNAUTHORIZED, "Não autenticado",
					"Informe e-mail e senha válidos (HTTP Basic) para acessar este recurso.");
		};
	}

	/** 403: autenticado, mas o perfil não tem permissão para a operação. */
	private AccessDeniedHandler acessoNegado() {
		return (request, response, exception) -> escreverErro(response, request, HttpStatus.FORBIDDEN,
				"Acesso negado", "O seu perfil não tem permissão para realizar esta operação.");
	}

	private static void escreverErro(HttpServletResponse response, HttpServletRequest request, HttpStatus status,
			String erro, String mensagem) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		String json = """
				{"timestamp":"%s","status":%d,"erro":"%s","mensagem":"%s","caminho":"%s"}"""
				.formatted(Instant.now(), status.value(), erro, mensagem, request.getRequestURI().replace("\"", ""));
		response.getWriter().write(json);
	}
}

package br.com.thisilva.alertachuva.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Aceita a variável DATABASE_URL no formato que Neon, Render, Supabase e Heroku entregam
 * ({@code postgresql://usuario:senha@host/banco?sslmode=require}) e a converte para o
 * formato JDBC que o Spring espera. Assim dá para colar a string do provedor sem editar.
 * Se a URL já começar com "jdbc:", nada muda.
 */
public class UrlBancoNeon implements EnvironmentPostProcessor {

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
		Map<String, Object> props = converter(env.getProperty("DATABASE_URL"), env.getProperty("DATABASE_USER"),
				env.getProperty("DATABASE_PASSWORD"));
		if (!props.isEmpty()) {
			env.getPropertySources().addFirst(new MapPropertySource("databaseUrlConvertida", props));
		}
	}

	static Map<String, Object> converter(String url, String usuario, String senha) {
		if (url == null || !(url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
			return Map.of();
		}
		URI uri = URI.create(url.trim());
		StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
		if (uri.getPort() > 0) {
			jdbc.append(':').append(uri.getPort());
		}
		jdbc.append(uri.getRawPath());
		if (uri.getRawQuery() != null) {
			// channel_binding é do libpq; o driver JDBC não conhece esse parâmetro
			String query = Arrays.stream(uri.getRawQuery().split("&"))
				.filter(p -> !p.startsWith("channel_binding="))
				.collect(Collectors.joining("&"));
			if (!query.isEmpty()) {
				jdbc.append('?').append(query);
			}
		}

		Map<String, Object> props = new LinkedHashMap<>();
		props.put("spring.datasource.url", jdbc.toString());

		String[] credenciais = uri.getRawUserInfo() == null ? new String[0] : uri.getRawUserInfo().split(":", 2);
		String user = temTexto(usuario) ? usuario : credenciais.length > 0 ? decodificar(credenciais[0]) : null;
		String pass = temTexto(senha) ? senha : credenciais.length > 1 ? decodificar(credenciais[1]) : null;
		if (user != null) {
			props.put("spring.datasource.username", user);
		}
		if (pass != null) {
			props.put("spring.datasource.password", pass);
		}
		return props;
	}

	private static boolean temTexto(String s) {
		return s != null && !s.isBlank();
	}

	private static String decodificar(String s) {
		return URLDecoder.decode(s, StandardCharsets.UTF_8);
	}

}

package br.com.thisilva.alertachuva.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class UrlBancoNeonTest {

	@Test
	void converteStringDoNeonComCredenciaisNaUrl() {
		Map<String, Object> p = UrlBancoNeon.converter(
				"postgresql://neondb_owner:s3nh%40forte@ep-abc-123.us-west-2.aws.neon.tech/neondb?sslmode=require&channel_binding=require",
				null, null);

		assertThat(p).containsEntry("spring.datasource.url",
				"jdbc:postgresql://ep-abc-123.us-west-2.aws.neon.tech/neondb?sslmode=require")
			.containsEntry("spring.datasource.username", "neondb_owner")
			.containsEntry("spring.datasource.password", "s3nh@forte");
	}

	@Test
	void variaveisSeparadasTemPrioridadeEPortaEhMantida() {
		Map<String, Object> p = UrlBancoNeon.converter("postgres://x:y@banco:6543/app", "alerta", "segredo");

		assertThat(p).containsEntry("spring.datasource.url", "jdbc:postgresql://banco:6543/app")
			.containsEntry("spring.datasource.username", "alerta")
			.containsEntry("spring.datasource.password", "segredo");
	}

	@Test
	void urlJdbcOuAusenteNaoMudaNada() {
		assertThat(UrlBancoNeon.converter("jdbc:postgresql://h/db", "u", "p")).isEmpty();
		assertThat(UrlBancoNeon.converter(null, null, null)).isEmpty();
	}

}

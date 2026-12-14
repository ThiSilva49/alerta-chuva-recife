package br.com.thisilva.alertachuva.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	public static final ZoneId FUSO_RECIFE = ZoneId.of("America/Recife");

	private final AlertaProperties props;

	public WebConfig(AlertaProperties props) {
		this.props = props;
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/**")
			.allowedOrigins(props.corsOrigens().toArray(String[]::new))
			.allowedMethods("GET");
	}

	@Bean
	Clock relogio() {
		return Clock.system(FUSO_RECIFE);
	}

}

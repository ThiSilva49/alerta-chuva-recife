package br.com.thisilva.alertachuva;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class AlertaChuvaApplication {

	public static void main(String[] args) {
		SpringApplication.run(AlertaChuvaApplication.class, args);
	}

}

package br.com.marketplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling; //novo -daniel

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class MarketplaceApplication {

	/**
	 * As entidades usam LocalDateTime, que o Spring Data MongoDB converte para
	 * instante (ISODate) pelo fuso da JVM. Fixar o fuso evita que o mesmo dado
	 * apareça com horários diferentes no ambiente local e no deploy (UTC).
	 */
	static final String FUSO_HORARIO = "America/Sao_Paulo";

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone(FUSO_HORARIO));
		SpringApplication.run(MarketplaceApplication.class, args);
	}

}

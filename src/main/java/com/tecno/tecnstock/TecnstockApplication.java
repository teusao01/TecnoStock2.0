package com.tecno.tecnstock;

import com.tecno.tecnstock.util.DataHora;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class TecnstockApplication {

	public static void main(String[] args) {
		// O servidor e o Neon rodam em UTC: fixa o fuso de Brasília para que as datas gravadas
		// e exibidas sejam o horário real da operação (antes ficavam 3 horas adiantadas).
		TimeZone.setDefault(TimeZone.getTimeZone(DataHora.FUSO));
		SpringApplication.run(TecnstockApplication.class, args);
	}
}

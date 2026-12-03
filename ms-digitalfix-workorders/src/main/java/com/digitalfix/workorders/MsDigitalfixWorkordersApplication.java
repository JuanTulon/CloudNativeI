package com.digitalfix.workorders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsDigitalfixWorkordersApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsDigitalfixWorkordersApplication.class, args);
	}

}

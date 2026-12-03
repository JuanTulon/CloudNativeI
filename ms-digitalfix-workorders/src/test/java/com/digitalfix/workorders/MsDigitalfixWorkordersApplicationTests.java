package com.digitalfix.workorders;

import com.digitalfix.workorders.service.OrdenTrabajoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class MsDigitalfixWorkordersApplicationTests {

	@Autowired
	private OrdenTrabajoService ordenTrabajoService;

	@Test
	void contextLoads() {
	}

	@Test
	void listsWorkordersWithoutOptionalFilters() {
		assertNotNull(ordenTrabajoService.obtenerTodas(null, null, null));
	}

}

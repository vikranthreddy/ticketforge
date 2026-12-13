package com.tf.event_catalog_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfig.class)
class EventCatalogServiceApplicationTests {

	/** Also proves that the migrations run and that the entities match the schema. */
	@Test
	void contextLoads() {
	}

}

package com.example.helloworld;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class HelloworldApplicationTests {

	@Autowired
	MockMvc mvc;

	@Test
	void helloWorld() throws Exception {
		mvc.perform(get("/")).andExpect(status().isOk())
			.andExpect(content().string("Hello World from Spring Boot!"));
	}

	@Test
	void messageIsSavedToDatabase() throws Exception {
		mvc.perform(post("/api/messages").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"hi\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.content").value("hi"));
		mvc.perform(get("/api/messages")).andExpect(jsonPath("$[0].content").value("hi"));
	}
}

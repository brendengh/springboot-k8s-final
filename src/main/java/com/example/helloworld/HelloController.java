package com.example.helloworld;

import java.sql.DatabaseMetaData;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

	private final JdbcTemplate jdbc;

	public HelloController(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@GetMapping("/")
	public String hello() {
		return "Hello World from Spring Boot!";
	}

	/** Proves the app is connected to a database: shows which one and its version. */
	@GetMapping("/db")
	public Map<String, Object> db() {
		Map<String, Object> info = new LinkedHashMap<>();
		jdbc.execute((ConnectionCallback<Void>) con -> {
			DatabaseMetaData meta = con.getMetaData();
			info.put("product", meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion());
			info.put("url", meta.getURL());
			info.put("user", meta.getUserName());
			return null;
		});
		info.put("messages", jdbc.queryForObject("SELECT COUNT(*) FROM messages", Long.class));
		return info;
	}
}

package com.example.helloworld;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

	private final MessageRepository repo;

	public MessageController(MessageRepository repo) {
		this.repo = repo;
	}

	@GetMapping
	public List<Message> all() {
		return repo.findAll();
	}

	@GetMapping("/{id}")
	public ResponseEntity<Message> one(@PathVariable long id) {
		return ResponseEntity.of(repo.findById(id));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Message create(@RequestBody Map<String, String> body) {
		return repo.save(body.getOrDefault("content", ""));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		return repo.delete(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
	}
}

package com.example.helloworld;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class MessageRepository {

	private static final RowMapper<Message> ROW = (rs, n) -> new Message(rs.getLong("id"),
			rs.getString("content"), rs.getTimestamp("created_at").toLocalDateTime());

	private final JdbcTemplate jdbc;

	public MessageRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public List<Message> findAll() {
		return jdbc.query("SELECT id, content, created_at FROM messages ORDER BY id", ROW);
	}

	public Optional<Message> findById(long id) {
		return jdbc.query("SELECT id, content, created_at FROM messages WHERE id = ?", ROW, id)
			.stream().findFirst();
	}

	public Message save(String content) {
		LocalDateTime now = LocalDateTime.now().withNano(0);
		GeneratedKeyHolder keys = new GeneratedKeyHolder();
		jdbc.update(con -> {
			PreparedStatement ps = con.prepareStatement(
					"INSERT INTO messages (content, created_at) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, content);
			ps.setTimestamp(2, Timestamp.valueOf(now));
			return ps;
		}, keys);
		return new Message(keys.getKey().longValue(), content, now);
	}

	public boolean delete(long id) {
		return jdbc.update("DELETE FROM messages WHERE id = ?", id) == 1;
	}
}

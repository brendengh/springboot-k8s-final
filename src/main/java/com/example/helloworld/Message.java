package com.example.helloworld;

import java.time.LocalDateTime;

public record Message(Long id, String content, LocalDateTime createdAt) {
}

package com.aiexam.auth;

public record User(String id, String username, String passwordHash, Role role) {
}

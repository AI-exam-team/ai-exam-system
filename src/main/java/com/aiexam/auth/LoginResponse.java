package com.aiexam.auth;

public record LoginResponse(String token, String role, String userId) {
}

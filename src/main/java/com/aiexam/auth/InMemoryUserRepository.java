package com.aiexam.auth;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

/**
 * T2 阶段的用户存储实现。
 * 账号来自配置（测试 profile 提供），密码只存 BCrypt 散列。
 * 后续接入 users 表与 JDBC 实现时替换本类，不改调用方。
 */
@Repository
public class InMemoryUserRepository implements UserRepository {

    private final Map<String, User> byId = new HashMap<>();
    private final Map<String, User> byUsername = new HashMap<>();

    public InMemoryUserRepository(
            @Value("${app.auth.bootstrap.teacher-username:}") String teacherUsername,
            @Value("${app.auth.bootstrap.teacher-password:}") String teacherPassword,
            @Value("${app.auth.bootstrap.student-username:}") String studentUsername,
            @Value("${app.auth.bootstrap.student-password:}") String studentPassword,
            PasswordEncoder passwordEncoder) {
        addIfPresent(teacherUsername, teacherPassword, Role.TEACHER, "t-1", passwordEncoder);
        addIfPresent(studentUsername, studentPassword, Role.STUDENT, "s-1", passwordEncoder);
    }

    private void addIfPresent(String username, String password, Role role, String id, PasswordEncoder encoder) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return;
        }
        User user = new User(id, username, encoder.encode(password), role);
        byId.put(user.id(), user);
        byUsername.put(user.username(), user);
    }

    @Override
    public Optional<User> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(byUsername.get(username));
    }
}

package com.aiexam.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * T2 登录与 JWT 鉴权验收测试（Issue #42）。
 *
 * <p>覆盖 E42-1～E42-5。接口路径：
 * <ul>
 *   <li>登录：POST /api/v1/auth/login</li>
 *   <li>qbank 接口：GET /api/v1/papers/{id}</li>
 *   <li>教师接口：GET /api/v1/papers/{id}/answer-sheets</li>
 *   <li>exam 接口：GET /api/v1/exams/{paperId}</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIT {

    private static final String PAPER_ID = "paper-1";
    private static final String OTHER_TEACHER_PAPER_ID = "paper-owned-by-teacher-2";

    @Autowired
    private MockMvc mockMvc;

    private String teacherToken;
    private String studentToken;

    @BeforeEach
    void loginTokens() throws Exception {
        teacherToken = login("teacher1", "Passw0rd!");
        studentToken = login("student1", "Passw0rd!");
    }

    private String login(String username, String password) throws Exception {
        var result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andReturn();
        String body = result.getResponse().getContentAsString();
        if (result.getResponse().getStatus() != 200) {
            throw new AssertionError("login failed status=" + result.getResponse().getStatus() + " body=" + body);
        }
        return JsonPath.read(body, "$.token");
    }

    /** E42-1 登录成功返回 JWT，角色正确。 */
    @Test
    void loginSuccess() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"teacher1\",\"password\":\"Passw0rd!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("TEACHER"));
    }

    /** E42-2 无 token / 失效 token 返回 401 UNAUTHORIZED。 */
    @Test
    void missingOrInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/papers/{id}", PAPER_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/papers/{id}", PAPER_ID)
                        .header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    /** E42-3 学生访问教师接口、教师访问非本人试卷返回 403 FORBIDDEN。 */
    @Test
    void forbiddenAccess() throws Exception {
        mockMvc.perform(get("/api/v1/papers/{id}/answer-sheets", PAPER_ID)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/papers/{id}/answer-sheets", OTHER_TEACHER_PAPER_ID)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    /** E42-4 请求体伪造 createdBy / studentId 被忽略，身份取自 JWT。 */
    @Test
    void identitySpoofReject() throws Exception {
        mockMvc.perform(post("/api/v1/papers/{id}/publish", PAPER_ID)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"createdBy\":\"teacher1\",\"studentId\":\"student1\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    /** E42-5 跨模块接口携带 JWT 联调通过，缺失 token 一律 401。 */
    @Test
    void crossModuleToken() throws Exception {
        mockMvc.perform(get("/api/v1/papers/{id}", PAPER_ID)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status == 401) {
                        throw new AssertionError("有效 JWT 不应返回 401");
                    }
                });

        mockMvc.perform(get("/api/v1/exams/{paperId}", PAPER_ID)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status == 401) {
                        throw new AssertionError("有效 JWT 不应返回 401");
                    }
                });

        mockMvc.perform(get("/api/v1/exams/{paperId}", PAPER_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}

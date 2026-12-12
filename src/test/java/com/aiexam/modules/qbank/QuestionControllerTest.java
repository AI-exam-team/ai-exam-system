package com.aiexam.modules.qbank;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller 切片测试（ADR-005 §7）：@WebMvcTest + @MockitoBean + @ActiveProfiles("dev")。
 * 覆盖 AC-2（模糊词 409）、AC-3（分值不符 409）的 HTTP 层错误码契约。
 */
@WebMvcTest(
        controllers = QuestionController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@ActiveProfiles("dev")
class QuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionService questionService;

    private User teacher() {
        return new User("t-1", "teacher1", "hash", Role.TEACHER);
    }

    @Test
    void create_vagueDescription_returns409() throws Exception {
        when(questionService.createQuestion(any(), anyString()))
                .thenThrow(new QuestionValidationException(
                        HttpStatus.CONFLICT, "RUBRIC_DESCRIPTION_VAGUE",
                        "评分点描述包含不可判定表述，请改写为可判定的单一要点"));

        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr("authUser", teacher())
                        .contentType("application/json")
                        .content("{\"type\":\"SHORT_ANSWER\",\"stem\":\"s\",\"referenceAnswer\":\"r\",\"totalScore\":10,\"rubric\":[{\"description\":\"答出核心概念以及其他合理观点\",\"score\":10}]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RUBRIC_DESCRIPTION_VAGUE"));
    }

    @Test
    void create_scoreMismatch_returns409() throws Exception {
        when(questionService.createQuestion(any(), anyString()))
                .thenThrow(new QuestionValidationException(
                        HttpStatus.CONFLICT, "RUBRIC_SCORE_MISMATCH",
                        "评分点分值之和与题目总分不一致"));

        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr("authUser", teacher())
                        .contentType("application/json")
                        .content("{\"type\":\"SHORT_ANSWER\",\"stem\":\"s\",\"referenceAnswer\":\"r\",\"totalScore\":10,\"rubric\":[{\"description\":\"答出概念\",\"score\":4},{\"description\":\"给出示例\",\"score\":4}]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RUBRIC_SCORE_MISMATCH"));
    }
}

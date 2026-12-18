package com.aiexam.modules.qbank.it;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import com.aiexam.common.exception.GlobalExceptionHandler;
import com.aiexam.modules.qbank.controller.PaperController; // 确保 Controller 已按正确包名新建
import com.aiexam.modules.qbank.dto.request.PaperCreateReq;
import com.aiexam.modules.qbank.dto.response.PaperItemResp;
import com.aiexam.modules.qbank.dto.response.PaperResp;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.service.QbankService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean; // Boot 4 的新注解
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaperController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class PaperControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean // 修复：改用 Boot 4 的注解
    private QbankService qbankService;

    @Autowired
    private ObjectMapper objectMapper;

    private final User teacherUser = new User("teacher-001", "name", "pwd", Role.TEACHER);

    // ---------- T4-AC4：正常组卷 DRAFT，返回 201 ----------
    @Test
    void createDraftPaper_valid_shouldReturn201() throws Exception {
        PaperCreateReq req = new PaperCreateReq();
        req.setTitle("第 1 次阶段测验");
        req.setQuestionIds(List.of("q-uuid-001", "q-uuid-002"));

        PaperItemResp item = new PaperItemResp();
        item.setQuestionId("q-uuid-001");
        item.setSortOrder(1); // 确保字段名与 DTO 一致
        item.setScore(10);
        item.setStemSnapshot("题干快照");

        PaperResp resp = new PaperResp();
        resp.setId("paper-uuid-001");
        resp.setTitle(req.getTitle());
        resp.setStatus("DRAFT");
        resp.setTotalScore(10);
        resp.setItems(List.of(item));

        when(qbankService.createDraftPaper(eq("teacher-001"), any(PaperCreateReq.class)))
                .thenReturn(resp);

        mockMvc.perform(post("/api/v1/papers")
                        // 修复：使用 RequestAttribute 注入 User 对象，而不是 principal()
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.items[0].stemSnapshot").value("题干快照"));
    }

    // ---------- T4 异常：引用非 ACTIVE 题目 -> 409 ----------
    @Test
    void createDraftPaper_questionNotActive_shouldReturn409() throws Exception {
        when(qbankService.createDraftPaper(eq("teacher-001"), any(PaperCreateReq.class)))
                .thenThrow(new BusinessConflictException("QUESTION_NOT_ACTIVE"));

        String body = """
                {
                  "title": "非法组卷",
                  "questionIds": ["q-draft-009"]
                }
                """;

        mockMvc.perform(post("/api/v1/papers")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUESTION_NOT_ACTIVE"));
    }
}

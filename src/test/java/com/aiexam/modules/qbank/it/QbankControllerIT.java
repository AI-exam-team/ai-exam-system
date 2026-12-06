package com.aiexam.modules.qbank.it;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import com.aiexam.modules.qbank.controller.QbankController;
import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.RubricItemReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import com.aiexam.modules.qbank.entity.enums.QuestionType;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.service.QbankService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean; // 修改点：改为 @MockBean 兼容 Boot 3.3
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QbankController.class)
public class QbankControllerIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean // 修改点：改为 @MockBean
    private QbankService qbankService;

    // 随便补一个字符串作为第三个参数（passwordHash）
    private final User teacherUser = new User("t1", "teacherName", "password", Role.TEACHER);
    private final User studentUser = new User("s1", "stuName", "password", Role.STUDENT);

    @Test
    void createQuestion_teacher_shouldCreated() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setDescription("评分点");
        item.setScore(new BigDecimal("10"));
        req.setRubrics(List.of(item));

        when(qbankService.createQuestion(any(),any())).thenReturn("q-001");
        
        mockMvc.perform(post("/api/v1/questions") // 路径正确
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated()); // 修改点：期望 201
    }

    @Test
    void createQuestion_student_should403() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");
        
        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, studentUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    // 补充 AC-2 测试用例
    @Test
    void createQuestion_vagueDescription_should409() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");
        
        when(qbankService.createQuestion(any(), any())).thenThrow(new BusinessConflictException("RUBRIC_DESCRIPTION_VAGUE"));

        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    // 补充 AC-3 测试用例
    @Test
    void createQuestion_scoreMismatch_should409() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");

        when(qbankService.createQuestion(any(), any())).thenThrow(new BusinessConflictException("RUBRIC_SCORE_MISMATCH"));

        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    @Test
    void activateQuestion_teacher_shouldOk() throws Exception {
        QuestionResp resp = new QuestionResp();
        resp.setId("q-001");
        resp.setStatus(QuestionStatus.ACTIVE);
        resp.setType(QuestionType.SHORT_ANSWER);
        resp.setCreatedAt(LocalDateTime.now());
        resp.setUpdatedAt(LocalDateTime.now());

        when(qbankService.activateQuestion(any(),any())).thenReturn(resp);

        mockMvc.perform(put("/api/v1/questions/q-001/activate")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser))
                .andExpect(status().isOk());
    }
}

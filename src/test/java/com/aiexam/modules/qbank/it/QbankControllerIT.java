package com.aiexam.modules.qbank.it;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.JwtService;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import com.aiexam.auth.UserRepository;
import com.aiexam.common.exception.GlobalExceptionHandler;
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
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles; // 👈 新增引入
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
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("dev") // 👈 关键：强制激活 dev 环境，加载 QbankController
public class QbankControllerIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private QbankService qbankService;
    @MockBean
    private JwtService jwtService; 
    @MockBean
    private UserRepository userRepository; 

    private final User teacherUser = new User("t1", "teacherName", "pwd", Role.TEACHER);
    private final User studentUser = new User("s1", "stuName", "pwd", Role.STUDENT);

    @Test
    void createQuestion_teacher_shouldCreated() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setDescription("评分点");
        item.setScore(new BigDecimal("10"));
        req.setRubrics(List.of(item));

        when(qbankService.createQuestion(any(), any())).thenReturn("q-001");

        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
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

    @Test
    void createQuestion_vagueDescription_should409() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");

        when(qbankService.createQuestion(any(), any()))
                .thenThrow(new BusinessConflictException("RUBRIC_DESCRIPTION_VAGUE"));

        mockMvc.perform(post("/api/v1/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    @Test
    void createQuestion_scoreMismatch_should409() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");

        when(qbankService.createQuestion(any(), any()))
                .thenThrow(new BusinessConflictException("RUBRIC_SCORE_MISMATCH"));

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

        when(qbankService.activateQuestion(any(), any())).thenReturn(resp);

        mockMvc.perform(put("/api/v1/questions/q-001/activate")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser))
                .andExpect(status().isOk());
    }
}

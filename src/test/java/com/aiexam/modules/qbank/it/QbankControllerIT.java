package com.aiexam.modules.qbank.it;

import com.aiexam.common.security.JwtAuthenticationFilter;
import com.aiexam.common.security.Role;
import com.aiexam.common.security.User;
import com.aiexam.modules.qbank.controller.QbankController;
import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.RubricItemReq;
import com.aiexam.modules.qbank.service.QbankService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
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

    @MockitoBean
    private QbankService qbankService;

    // 模拟教师用户
    private final User teacherUser = new User("t1", "teacherName", Role.TEACHER);
    private final User studentUser = new User("s1", "stuName", Role.STUDENT);

    @Test
    void createQuestion_teacher_shouldOk() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setDescription("评分点");
        item.setScore(new BigDecimal("10"));
        req.setRubrics(List.of(item));

        when(qbankService.createQuestion(any())).thenReturn("q-001");

        mockMvc.perform(post("/api/qbank/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void createQuestion_student_should403() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("测试题");
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setDescription("评分点");
        item.setScore(new BigDecimal("10"));
        req.setRubrics(List.of(item));

        mockMvc.perform(post("/api/qbank/questions")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, studentUser)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void activateQuestion_teacher_shouldOk() throws Exception {
        doNothing().when(qbankService).activateQuestion("q-001");
        mockMvc.perform(post("/api/qbank/questions/q-001/activate")
                        .requestAttr(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE, teacherUser))
                .andExpect(status().isOk());
    }
}

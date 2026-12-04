package com.aiexam.modules.qbank;

// ============================================================================
// 归属任务：T3  Issue-40  建题 + 主观题评分点
// 分支：feature/issue-40-question-rubic
// 仓库路径：src/test/java/com/aiexam/modules/qbank/QuestionControllerIT.java
//
// 测试策略：Controller 切片测试（@WebMvcTest）+ Mockito mock Service。
// 不加载 JPA / 数据源，CI 无需 MySQL 即可跑通（当前 CI 只有 `mvn -B verify`，
// 未配置数据库服务）。Service 层的纯业务规则另用普通单元测试覆盖。
//
// ★ 提交前必须按本仓库实际代码核对的 4 处（见文末注释）：
//   1. 控制器类名：本类假设题目控制器为 QuestionController；
//      若仓库把题目/试卷合并在 PaperController 或 QbankController，请改 @WebMvcTest。
//   2. Service 接口名与方法签名：以 com.aiexam.modules.qbank.service 下实际接口为准。
//   3. 业务冲突异常类：本类假设为 BusinessConflictException；以 web 包全局处理器实际捕获的异常为准。
//   4. DTO 字段名（尤其评分点是 order 还是 sortOrder）：与 request DTO 保持一致。
// ============================================================================

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.service.QbankService;
import com.aiexam.web.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QuestionController.class)
@Import(GlobalExceptionHandler.class)          // 让 409 异常映射生效；否则冲突会变成 500
@AutoConfigureMockMvc(addFilters = false)      // 关闭 JWT 过滤器，测试内用 principal 模拟身份
class QuestionControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private QbankService qbankService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String TEACHER = "teacher-001";

    // ---------- T3-AC1：正常新建题目，返回 201 ----------
    @Test
    void createQuestion_valid_shouldReturn201() throws Exception {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setType("SHORT_ANSWER");
        req.setStem("简述 Spring 事务的传播行为");
        req.setReferenceAnswer("要点一：传播行为定义……");
        req.setTotalScore(10);
        req.setRubric(List.of(
                buildRubric("说明事务传播的含义", 6, 1),
                buildRubric("列举常见传播行为", 4, 2)
        ));

        QuestionResp resp = new QuestionResp();
        resp.setId("q-uuid-001");
        resp.setType(com.aiexam.modules.qbank.entity.enums.QuestionType.SHORT_ANSWER);
        resp.setStem(req.getStem());
        resp.setReferenceAnswer(req.getReferenceAnswer());
        resp.setTotalScore(10);
        resp.setStatus(com.aiexam.modules.qbank.entity.enums.QuestionStatus.DRAFT);
        resp.setCreatedBy(TEACHER);

        when(qbankService.createQuestion(eq(TEACHER), any(QuestionCreateReq.class)))
                .thenReturn(resp);

        mockMvc.perform(post("/api/v1/questions")
                        .principal(() -> TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("q-uuid-001"))
                .andExpect(jsonPath("$.totalScore").value(10));
    }

    // ---------- T3-AC2：评分点分值之和 != 题目总分 -> 409 RUBRIC_SCORE_MISMATCH ----------
    @Test
    void createQuestion_scoreMismatch_shouldReturn409() throws Exception {
        when(qbankService.createQuestion(eq(TEACHER), any(QuestionCreateReq.class)))
                .thenThrow(new com.aiexam.modules.qbank.exception.BusinessConflictException(
                        "RUBRIC_SCORE_MISMATCH"));

        String body = """
                {
                  "type": "SHORT_ANSWER",
                  "stem": "题干",
                  "referenceAnswer": "参考答案",
                  "totalScore": 10,
                  "rubric": [
                    {"description": "要点A", "score": 3, "sortOrder": 1},
                    {"description": "要点B", "score": 3, "sortOrder": 2}
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/questions")
                        .principal(() -> TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RUBRIC_SCORE_MISMATCH"));
    }

    // ---------- T3-AC3：评分点描述命中禁用词 -> 409 RUBRIC_DESCRIPTION_VAGUE ----------
    @Test
    void createQuestion_vagueDescription_shouldReturn409() throws Exception {
        when(qbankService.createQuestion(eq(TEACHER), any(QuestionCreateReq.class)))
                .thenThrow(new com.aiexam.modules.qbank.exception.BusinessConflictException(
                        "RUBRIC_DESCRIPTION_VAGUE"));

        String body = """
                {
                  "type": "ESSAY",
                  "stem": "论述题题干",
                  "referenceAnswer": "参考答案",
                  "totalScore": 20,
                  "rubric": [
                    {"description": "观点清晰以及其他合理酌情给分", "score": 20, "sortOrder": 1}
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/questions")
                        .principal(() -> TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RUBRIC_DESCRIPTION_VAGUE"));
    }

    // ---------- T3-AC4：查询本人题目列表 -> 200，返回数组 ----------
    @Test
    void listMyQuestions_active_shouldReturn200() throws Exception {
        QuestionResp q = new QuestionResp();
        q.setId("q-uuid-002");
        q.setTotalScore(5);
        when(qbankService.listMyQuestion(eq(TEACHER), eq("ACTIVE")))
                .thenReturn(List.of(q));

        mockMvc.perform(get("/api/v1/questions")
                        .principal(() -> TEACHER)
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("q-uuid-002"));
    }

    private QuestionCreateReq.RubricItemReq buildRubric(String description, int score, int order) {
        QuestionCreateReq.RubricItemReq r = new QuestionCreateReq.RubricItemReq();
        r.setDescription(description);
        r.setScore(score);
        r.setSortOrder(order);
        return r;
    }
}

// ============================================================================
// 对齐核对清单（提交 PR 前逐条确认）：
// [ ] @WebMvcTest(...) 中的控制器类名与仓库实际题目控制器一致。
// [ ] QbankService 的全限定名、createQuestion/updateQuestion/listMyQuestion 签名一致；
//     若 Service 按题目/试卷拆分（如 QuestionService / PaperService），把 @MockBean 换成对应接口。
// [ ] BusinessConflictException 的包路径与全局处理器 GlobalExceptionHandler 捕获的冲突异常一致；
//     409 响应体字段名（code / message）与 web 包 ApiError 结构一致（上例用 $.code）。
// [ ] 评分点 DTO 字段：contract 写的是 order，数据库列是 sort_order；以 request DTO 实际字段为准，
//     测试 JSON 与 buildRubric 里的字段名必须与之相同，否则会被参数校验拦成 400。
// [ ] 若 Spring Boot 版本 >= 3.4，@MockBean 已标记废弃，可替换为 @MockitoBean（org.springframework.test.context.bean.override.mockito.MockitoBean）。
// ============================================================================

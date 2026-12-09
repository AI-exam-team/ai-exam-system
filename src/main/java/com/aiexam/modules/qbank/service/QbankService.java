package com.aiexam.modules.qbank.service;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.dto.request.PaperCreateReq; // 👈 新增
import com.aiexam.modules.qbank.dto.response.PaperResp;    // 👈 新增

public interface QbankService {
    String createQuestion(QuestionCreateReq req, String teacherId);

    void updateQuestion(String id, QuestionUpdateReq req, String teacherId);

    QuestionResp activateQuestion(String id, String teacherId);

    // 👇 新增 T4 组卷接口
    /**
     * 组卷并保存为 DRAFT 状态
     * @param teacherId 教师ID（取自JWT）
     * @param req 组卷请求体
     * @return 试卷视图
     */
    PaperResp createDraftPaper(String teacherId, PaperCreateReq req);
}

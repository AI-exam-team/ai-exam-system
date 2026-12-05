package com.aiexam.modules.qbank.service;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;

public interface QbankService {
    /**
     * 创建题目，返回题目id
     */
    String createQuestion(QuestionCreateReq req, String teacherId);

    /**
     * 更新题目
     */
    void updateQuestion(String id, QuestionUpdateReq req, String teacherId);

    /**
     * Issue#40 题目激活命令
     * @param id 题目id
     * @param teacherId 当前操作教师id，用于校验createdBy
     * @return 题目视图，契约要求返回id,type,stem,referenceAnswer,totalScore,status,createdAt,updatedAt
     */
    QuestionResp activateQuestion(String id, String teacherId);
}

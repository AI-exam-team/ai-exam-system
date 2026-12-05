package com.aiexam.modules.qbank.service;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;

public interface QbankService {
    String createQuestion(QuestionCreateReq req);
    void updateQuestion(String id, QuestionUpdateReq req);
    void activateQuestion(String id);
}

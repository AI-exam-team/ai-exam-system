package com.exam.qbank.service;

import com.exam.qbank.dto.request.QuestionCreateReq;
import com.exam.qbank.dto.request.QuestionUpdateReq;
import com.exam.qbank.dto.response.QuestionResp;
import java.util.List;

public interface QbankService {
    //==== T3 Issue‑40 接口 ====
    QuestionResp createQuestion(String creatorSubject, QuestionCreateReq req);
    QuestionResp updateQuestion(String creatorSubject, String qId, QuestionUpdateReq req);
    List<QuestionResp> listMyQuestion(String creatorSubject, String status);
}

package com.exam.qbank.controller;

import com.exam.qbank.dto.request.QuestionCreateReq;
import com.exam.qbank.dto.request.QuestionUpdateReq;
import com.exam.qbank.dto.response.QuestionResp;
import com.exam.qbank.service.QbankService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class QbankController {
    private final QbankService qbankService;

    //T3：新建题目
    @PostMapping("/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionResp createQuestion(Principal principal, @Valid @RequestBody QuestionCreateReq req){
        return qbankService.createQuestion(principal.getName(), req);
    }

    //T3：修改题目
    @PutMapping("/questions/{id}")
    public QuestionResp updateQuestion(Principal principal, @PathVariable String id, @Valid @RequestBody QuestionUpdateReq req){
        return qbankService.updateQuestion(principal.getName(), id, req);
    }

    //T3：查询我的题目
    @GetMapping("/questions")
    public List<QuestionResp> listMyQuestion(Principal principal, @RequestParam(defaultValue = "ACTIVE") String status){
        return qbankService.listMyQuestion(principal.getName(), status);
    }
}

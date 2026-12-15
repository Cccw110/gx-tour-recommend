package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.dto.Requests;
import com.gx.tour.service.AiGuideService;
import com.gx.tour.vo.AiGuideVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 导游接口（游客可访问，模拟问答无需登录）
 */
@RestController
@RequestMapping("/api/ai")
public class AiGuideController {

    private final AiGuideService aiGuideService;

    public AiGuideController(AiGuideService aiGuideService) {
        this.aiGuideService = aiGuideService;
    }

    /** 提问：可指定 spotId 或 routeId，均为空时按通用导游回答 */
    @PostMapping("/guide")
    public R<AiGuideVO> guide(@Valid @RequestBody Requests.AiGuideAsk req) {
        return R.ok(aiGuideService.answer(req.spotId(), req.routeId(), req.question()));
    }
}

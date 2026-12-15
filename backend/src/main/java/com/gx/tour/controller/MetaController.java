package com.gx.tour.controller;

import com.gx.tour.common.R;
import com.gx.tour.entity.ThemeTag;
import com.gx.tour.service.MetaService;
import com.gx.tour.vo.CityVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 基础元数据接口：地市、主题标签
 */
@RestController
@RequestMapping("/api")
public class MetaController {

    private final MetaService metaService;

    public MetaController(MetaService metaService) {
        this.metaService = metaService;
    }

    @GetMapping("/cities")
    public R<List<CityVO>> cities() {
        return R.ok(metaService.cities());
    }

    @GetMapping("/tags")
    public R<List<ThemeTag>> tags() {
        return R.ok(metaService.tags());
    }
}

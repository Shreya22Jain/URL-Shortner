package org.example.analytics.controller;

import org.example.analytics.dto.StatsResponse;
import org.example.analytics.service.ClickAggregationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/stats")
public class StatsController {

    private final ClickAggregationService aggregationService;

    public StatsController(ClickAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @GetMapping("/{code}")
    public StatsResponse stats(@PathVariable String code) {
        return aggregationService.getStats(code);
    }
}

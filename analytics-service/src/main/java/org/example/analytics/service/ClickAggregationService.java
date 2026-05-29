package org.example.analytics.service;

import org.example.analytics.dto.StatsResponse;
import org.example.common.model.ClickEventEntity;
import org.example.common.repository.ClickEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClickAggregationService {

    private final ClickEventRepository repository;

    public ClickAggregationService(ClickEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public StatsResponse getStats(String shortCode) {
        long count = repository.countByShortCode(shortCode);
        List<StatsResponse.ClickSummary> recent = repository
                .findTop10ByShortCodeOrderByClickedAtDesc(shortCode)
                .stream()
                .map(this::toSummary)
                .toList();
        return new StatsResponse(shortCode, count, recent);
    }

    @Transactional
    public void saveBatch(List<ClickEventEntity> events) {
        repository.saveAll(events);
    }

    private StatsResponse.ClickSummary toSummary(ClickEventEntity entity) {
        return new StatsResponse.ClickSummary(
                entity.getClickedAt(),
                entity.getClientIp(),
                entity.getUserAgent(),
                entity.getReferrer()
        );
    }
}

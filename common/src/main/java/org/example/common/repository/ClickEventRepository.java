package org.example.common.repository;

import org.example.common.model.ClickEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClickEventRepository extends JpaRepository<ClickEventEntity, Long> {

    long countByShortCode(String shortCode);

    List<ClickEventEntity> findTop10ByShortCodeOrderByClickedAtDesc(String shortCode);

    @Query("SELECT c.shortCode, COUNT(c) FROM ClickEventEntity c GROUP BY c.shortCode")
    List<Object[]> countGroupedByShortCode();
}

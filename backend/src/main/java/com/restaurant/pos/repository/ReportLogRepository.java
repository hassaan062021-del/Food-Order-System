package com.restaurant.pos.repository;

import com.restaurant.pos.model.ReportLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportLogRepository extends JpaRepository<ReportLog, Long> {
    List<ReportLog> findAllByOrderByCreatedAtDesc();
}

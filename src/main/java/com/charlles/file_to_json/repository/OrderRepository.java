package com.charlles.file_to_json.repository;

import com.charlles.file_to_json.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    List<OrderEntity> findAllByOrderId(Long orderId);
    List<OrderEntity> findAllByDateBetween(LocalDate startDate, LocalDate endDate);

}
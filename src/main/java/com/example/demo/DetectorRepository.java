package com.example.demo;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DetectorRepository extends JpaRepository<Detector, Long> {
    Optional<Detector> findByNameAndStation_Id(String name, Long stationId);
}

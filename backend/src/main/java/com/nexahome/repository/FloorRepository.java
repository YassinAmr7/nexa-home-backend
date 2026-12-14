package com.nexahome.repository;

import com.nexahome.entity.Floor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FloorRepository extends JpaRepository<Floor, String> {
    List<Floor> findByHomeId(String homeId);
}

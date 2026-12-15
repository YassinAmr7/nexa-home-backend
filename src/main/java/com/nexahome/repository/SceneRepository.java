package com.nexahome.repository;

import com.nexahome.entity.Scene;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SceneRepository extends JpaRepository<Scene, String> {
    List<Scene> findByHomeId(String homeId);
}

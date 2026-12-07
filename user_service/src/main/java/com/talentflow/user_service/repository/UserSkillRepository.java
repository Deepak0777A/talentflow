package com.talentflow.user_service.repository;

import com.talentflow.user_service.entities.UserSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserSkillRepository extends JpaRepository<UserSkill, Long> {

    List<UserSkill> findByUserId(Long userId);

    UserSkill findByUserIdAndSkillId(Long userId, Long skillId);
}

package com.farid.alloexpense.repository;

import com.farid.alloexpense.model.Participant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    List<Participant> findByGroupId(Long groupId);
}

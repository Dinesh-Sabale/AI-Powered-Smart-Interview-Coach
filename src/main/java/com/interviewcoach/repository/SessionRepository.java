package com.interviewcoach.repository;

import com.interviewcoach.entity.Session;
import com.interviewcoach.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SessionRepository extends JpaRepository<Session, UUID> {
    List<Session> findByUserOrderByCreatedAtDesc(User user);
    List<Session> findByUserIdOrderByCreatedAtDesc(UUID userId);
}

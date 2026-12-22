package com.slashcode.supportticket.session.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.slashcode.supportticket.enums.UserStatus;
import com.slashcode.supportticket.session.model.UserSession;

import jakarta.persistence.LockModeType;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID>{

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT s FROM UserSession s WHERE s.id = :sessionId
			""")
	Optional<UserSession> findByIdForUpdate(
			@Param("sessionId") UUID sessionId
			);
	
	@Query("""
			SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
			FROM UserSession s JOIN s.user u
			WHERE s.id = :sessionId
				AND s.revokedAt is NULL
				AND s.expireAt > :now
				AND u.status = :activeStatus
			""")
	boolean existsActiveSession(
			@Param("sessionId") UUID sessionId,
			@Param("now") Instant now,
			@Param("activeStatus") UserStatus activeStatus
			);
		
	
	
}

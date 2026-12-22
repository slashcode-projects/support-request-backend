package com.slashcode.supportticket.session.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.slashcode.supportticket.session.model.RefreshToken;

import jakarta.persistence.LockModeType;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID>{

	Optional<RefreshToken> findByTokenHash(String tokenHash);
	
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
	    SELECT rt
	    FROM RefreshToken rt
	    WHERE rt.id = :id
	""")
	Optional<RefreshToken> findByIdForUpdate(@Param("id") UUID id);
	
	@Query("""
			SELECT rt FROM RefreshToken rt WHERE rt.tokenHash = :tokenHash
			""")
	Optional<RefreshToken> findByTokenHashForUpdate(
			@Param("tokenHash") String tokenHash
			);
	
	List<RefreshToken> findAllBySession_Id(UUID sessionId);
	
}

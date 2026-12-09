package com.slashcode.supportticket.session.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		indexes = {
				@Index(name = "idx_refresh_token_session_id", columnList = "session_id")
		},
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_refresh_token_hash", columnNames = "token_hash")
		}
		)
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name= "session_id", nullable = false)
	private UserSession session;
	
	@Column(nullable = false, length=64)
	private String tokenHash; //token_hash

	@Column(nullable = false)
	private Instant createdAt;
	
	@Column(nullable = false)
	private Instant expiredAt;
	
	private Instant consumedAt;
	
	private Instant revokedAt;
	
	private UUID replacedById;

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UserSession getSession() {
		return session;
	}

	public void setSession(UserSession session) {
		this.session = session;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public void setTokenHash(String tokenHash) {
		this.tokenHash = tokenHash;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getExpiredAt() {
		return expiredAt;
	}

	public void setExpiredAt(Instant expiredAt) {
		this.expiredAt = expiredAt;
	}

	public Instant getConsumedAt() {
		return consumedAt;
	}

	public void setConsumedAt(Instant consumedAt) {
		this.consumedAt = consumedAt;
	}

	public Instant getRevokedAt() {
		return revokedAt;
	}

	public void setRevokedAt(Instant revokedAt) {
		this.revokedAt = revokedAt;
	}

	public UUID getReplacedById() {
		return replacedById;
	}

	public void setReplacedById(UUID replacedById) {
		this.replacedById = replacedById;
	}
	
	
	
	
}

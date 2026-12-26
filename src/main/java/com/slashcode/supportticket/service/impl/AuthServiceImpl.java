package com.slashcode.supportticket.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.slashcode.supportticket.config.SessionProperties;
import com.slashcode.supportticket.dto.auth.LoginRequest;
import com.slashcode.supportticket.dto.auth.TokenResponse;
import com.slashcode.supportticket.enums.UserStatus;
import com.slashcode.supportticket.exception.ResourceNotFoundException;
import com.slashcode.supportticket.model.User;
import com.slashcode.supportticket.respository.UserRepository;
import com.slashcode.supportticket.security.CustomUserDetails;
import com.slashcode.supportticket.security.JwtService;
import com.slashcode.supportticket.security.RefreshTokenService;
import com.slashcode.supportticket.service.AuthService;
import com.slashcode.supportticket.session.model.RefreshToken;
import com.slashcode.supportticket.session.model.UserSession;
import com.slashcode.supportticket.session.repository.RefreshTokenRepository;
import com.slashcode.supportticket.session.repository.UserSessionRepository;

import jakarta.transaction.Transactional;

@Service
public class AuthServiceImpl implements AuthService{

	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	
	private final UserRepository userRepository;
	private final UserSessionRepository userSessionRepository;
	
	private final RefreshTokenService refreshTokenService;
	private final SessionProperties sessionProperties;
	
	private final RefreshTokenRepository refreshTokenRepository;
	
	public AuthServiceImpl(AuthenticationManager authenticationManager, JwtService jwtService,
			UserRepository userRepository, UserSessionRepository userSessionRepository,
			RefreshTokenService refreshTokenService, SessionProperties sessionProperties,
			RefreshTokenRepository refreshTokenRepository) {
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.userRepository = userRepository;
		this.userSessionRepository = userSessionRepository;
		this.refreshTokenService = refreshTokenService;
		this.sessionProperties = sessionProperties;
		this.refreshTokenRepository = refreshTokenRepository;
	}

	@Override
	@Transactional
	public TokenResponse login(LoginRequest request, String deviceInfo, String ipAddress) {
		
		Authentication authentication = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
				);
		
		CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
		
		User user = userRepository.findById(userDetails.getId())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		
		
		long refreshTtl = refreshTokenService.getRefreshTokenTtlSeconds();
		long sessionTtl = sessionProperties.getMaxLifetimeSeconds();
		
		if(refreshTtl <= 0 || sessionTtl <= 0 ) {
			
			throw new IllegalStateException("Token and session expiry must be greater than zero");
		}
		
		Instant now = Instant.now();
		Instant sessionExpireAt = now.plusSeconds(sessionTtl);
		Instant refreshTokenExpiresAt = now.plusSeconds(refreshTtl);
		
		if(refreshTokenExpiresAt.isAfter(sessionExpireAt)) {
			refreshTokenExpiresAt = sessionExpireAt;
		}
		
		UserSession session = new UserSession();
		session.setUser(user);
		session.setDeviceInfo(deviceInfo);
		session.setIpAddress(ipAddress);
		session.setCreatedAt(now);
		session.setLastUsedAt(now);
		session.setExpireAt(sessionExpireAt);
		
		UserSession savedSession = userSessionRepository.save(session);
		
		String rawRefreshToken = refreshTokenService.generateToken();
		String refreshTokenHash = refreshTokenService.hashToken(rawRefreshToken);
		
		RefreshToken refreshToken = new RefreshToken();
		
		refreshToken.setSession(savedSession);
		refreshToken.setTokenHash(refreshTokenHash);
		refreshToken.setCreatedAt(now);
		refreshToken.setExpiredAt(refreshTokenExpiresAt);
		
		refreshTokenRepository.save(refreshToken);
			
		String accessToken = jwtService.generateAccessToken(userDetails, savedSession.getId());
		
		return new TokenResponse(accessToken, "Bearer", jwtService.getAccessTokenTtlSeconds(), rawRefreshToken, refreshTokenExpiresAt.getEpochSecond() - now.getEpochSecond());
		
	}

	@Override
	@Transactional
	public Optional<TokenResponse> refresh(String rawRefreshToken) {
		
		if(rawRefreshToken == null || rawRefreshToken.isBlank()) {
			return Optional.empty();
		}
		
		// 1. Hash the supplied refresh token.
		String tokenHash = refreshTokenService.hashToken(rawRefreshToken);
		
		// 2. Find the token without acquiring a lock.
		Optional<RefreshToken> tokenReference = refreshTokenRepository.findByTokenHash(tokenHash);
		
		if(tokenReference.isEmpty()) {
			return Optional.empty();
		}
		
		// 3. Lock the session first.
		// All refresh operations for this session are serialized.
		UUID sessionId = tokenReference.get().getSession().getId();
		Optional<UserSession> sessionOptional = userSessionRepository.findByIdForUpdate(sessionId);

		if (sessionOptional.isEmpty()) {
			return Optional.empty();
		}
		
		UserSession session = sessionOptional.get();
		// 4. Lock the refresh-token record after locking the session.
		Optional<RefreshToken> tokenOptional = refreshTokenRepository.findByIdForUpdate(tokenReference.get().getId());
		
		if (tokenOptional.isEmpty()) {
			return Optional.empty();
		}
		
		RefreshToken currentToken = tokenOptional.get();		
		Instant now = Instant.now();
		
		// 5. Detect refresh-token reuse.
		// A consumed token must never be accepted again.
		if(currentToken.getConsumedAt() != null) {
			revokeSession(session, now);
			// Return normally so the transaction commits the revocation.
			return Optional.empty();
		}
		
		// 6. Validate token and session status.
		if(currentToken.getRevokedAt() != null 
				|| currentToken.getExpiredAt() == null
				|| !currentToken.getExpiredAt().isAfter(now)
				|| session.getRevokedAt() != null
				|| session.getExpireAt() == null
				|| !session.getExpireAt().isAfter(now)
				) {
			return Optional.empty();
		}
		
		// 7. Validate that the user is still active.
		User user = session.getUser();
		
		if(user.getStatus() != UserStatus.ACTIVE) {
			revokeSession(session, now);
			
			return Optional.empty();
		}
		
		// 8. Mark the existing refresh token as consumed.
		currentToken.setConsumedAt(now);
		
		// 9. Generate the replacement refresh token.
		String newRawRefreshToken = refreshTokenService.generateToken();
		String newTokenHash = refreshTokenService.hashToken(newRawRefreshToken);
		
		// 10. Do not allow token expiry beyond the session expiry.
		Instant newRefreshTokenExpiry = now.plusSeconds(refreshTokenService.getRefreshTokenTtlSeconds());
		
		if(newRefreshTokenExpiry.isAfter(session.getExpireAt())) {
			newRefreshTokenExpiry = session.getExpireAt();
		}
		
		RefreshToken newRefreshToken = new RefreshToken();
		newRefreshToken.setSession(session);
		newRefreshToken.setTokenHash(newTokenHash);
		newRefreshToken.setCreatedAt(now);
		newRefreshToken.setExpiredAt(newRefreshTokenExpiry);
		
		RefreshToken savedToken = refreshTokenRepository.save(newRefreshToken);
		
		// 11. Maintain the token rotation history.
		currentToken.setReplacedById(savedToken.getId());
		
		refreshTokenRepository.save(currentToken);
		
		// 12. Update the session activity.
		session.setLastUsedAt(now);
		userSessionRepository.save(session);
		
		// 13. Generate a new access token associated with this session.
		CustomUserDetails userDetails = new CustomUserDetails(user);
		
		String newAccessToken = jwtService.generateAccessToken(userDetails, session.getId());
		
		// 14. Return the new token pair.
		TokenResponse response = 
		new TokenResponse(newAccessToken, "Bearer", jwtService.getAccessTokenTtlSeconds(), newRawRefreshToken, newRefreshTokenExpiry.getEpochSecond() - now.getEpochSecond());
		
		return Optional.of(response);
	}

	private void revokeSession(UserSession session, Instant now) {
		if(session.getRevokedAt() == null) {
			session.setRevokedAt(now);
			userSessionRepository.save(session);
		}
		
		List<RefreshToken> tokens = refreshTokenRepository.findAllBySession_Id(session.getId());
		
		for(RefreshToken token : tokens) {
			if(token.getRevokedAt() == null) {
				token.setRevokedAt(now);
			}
		}
		
		refreshTokenRepository.saveAll(tokens);
	}

	@Override
	@Transactional
	public void logout(UUID sessionId) {
		
		if(sessionId == null) {
			return;
		}
		
		
		userSessionRepository.findByIdForUpdate(sessionId)
			.ifPresent(
					session -> revokeSession(session, Instant.now())
					);
		
	}

}

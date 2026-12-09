package com.slashcode.supportticket.service.impl;

import java.time.Instant;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.slashcode.supportticket.config.SessionProperties;
import com.slashcode.supportticket.dto.auth.LoginRequest;
import com.slashcode.supportticket.dto.auth.TokenResponse;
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

}

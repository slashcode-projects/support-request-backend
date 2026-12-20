package com.slashcode.supportticket.security;

import java.time.Instant;
import java.util.UUID;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import com.slashcode.supportticket.enums.UserStatus;
import com.slashcode.supportticket.session.repository.UserSessionRepository;

@Component
public class SessionJwtValidator implements OAuth2TokenValidator<Jwt>{
	
	private final UserSessionRepository userSessionRepository;

	public SessionJwtValidator(UserSessionRepository userSessionRepository) {
		this.userSessionRepository = userSessionRepository;
	}

	@Override
	public OAuth2TokenValidatorResult validate(Jwt jwt) {
		
		String sessionId = jwt.getClaimAsString("sid");
		if(sessionId == null || sessionId.isBlank()) {
			return invalidToken();
		}
		
		UUID sid = UUID.fromString(sessionId);
		
		boolean active = userSessionRepository.existsActiveSession(sid, Instant.now(), UserStatus.ACTIVE);
		
		if(!active) {
			return invalidToken();
		}
		
		return OAuth2TokenValidatorResult.success();
	}

	private OAuth2TokenValidatorResult invalidToken() {
		
		OAuth2Error error = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Session is invalid, expired or revoked", null);
		
		return OAuth2TokenValidatorResult.failure(error);
	}
	
	

	
	
}

package com.slashcode.supportticket.service;

import java.util.Optional;
import java.util.UUID;

import com.slashcode.supportticket.dto.auth.LoginRequest;
import com.slashcode.supportticket.dto.auth.TokenResponse;

public interface AuthService {

	TokenResponse login(LoginRequest request, String deviceInfo, String ipAddress);
	
	Optional<TokenResponse> refresh(String rawRefreshToken);
	
	void logout(UUID sessionId);
	
}

package com.slashcode.supportticket.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;

import com.slashcode.supportticket.config.RefreshTokenProperties;

@Service
public class RefreshTokenService {

	private static final int TOKEN_BYTE_LENGTH = 32;
	
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	
	private final RefreshTokenProperties refreshTokenProperties;

	public RefreshTokenService(RefreshTokenProperties refreshTokenProperties) {
		this.refreshTokenProperties = refreshTokenProperties;
	}
	
	public String generateToken() {
		byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
		
		SECURE_RANDOM.nextBytes(randomBytes);
		
		return Base64.getUrlEncoder()
				.withoutPadding()
				.encodeToString(randomBytes);
	}
	
	public String hashToken(String token) {
		
		if(token == null || token.isBlank()) {
			throw new IllegalArgumentException("Refresh token cannot be null or empty");
		}
		
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			
			byte[] hashedBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
			
			return HexFormat.of().formatHex(hashedBytes);
		}
		catch(NoSuchAlgorithmException exception) {
			throw new IllegalArgumentException("SHA-256 algorithm is not available", exception);
		}
		
	}
	
	public long getRefreshTokenTtlSeconds() {
		return refreshTokenProperties.getTtlSeconds();
	}
	
}

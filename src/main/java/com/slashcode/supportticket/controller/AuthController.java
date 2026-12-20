package com.slashcode.supportticket.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slashcode.supportticket.dto.auth.LoginRequest;
import com.slashcode.supportticket.dto.auth.RefreshRequest;
import com.slashcode.supportticket.dto.auth.TokenResponse;
import com.slashcode.supportticket.response.ApiResponse;
import com.slashcode.supportticket.service.AuthService;
import com.slashcode.supportticket.util.ResponseUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthService authService;
	
	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest){
		
		String deviceInfo = httpRequest.getHeader("User-Agent");
		String ipAddress = httpRequest.getRemoteAddr();
		
		TokenResponse response = authService.login(request, deviceInfo, ipAddress);
		return ResponseUtils.getResponse(HttpStatus.OK, "Login Successful", response);
	}
	
	
	@PostMapping("/refresh")
	public ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody RefreshRequest request){
		return authService.refresh(
				request.getRefreshToken()
				).map(tokenResponse -> ResponseUtils.getResponse(HttpStatus.OK, "Token refreshed successfully", tokenResponse))
				.orElseGet(() -> ResponseUtils.getResponse(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token", null));
	}
	
	
	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(JwtAuthenticationToken authentication){
		
		String sessionId = authentication.getToken().getClaimAsString("sid");
		
		authService.logout(UUID.fromString(sessionId));
		
		return ResponseUtils.getResponse(HttpStatus.OK, "Logged Out successfully", null);
	}
	
}

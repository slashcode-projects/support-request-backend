package com.slashcode.supportticket.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.slashcode.supportticket.security.SessionJwtValidator;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, RefreshTokenProperties.class, SessionProperties.class})
public class JwtConfig {

	@Bean
	public SecretKey jwtSecretKey(JwtProperties jwtProperties) {
		
		if(jwtProperties.getSecret() == null || jwtProperties.getSecret().isBlank()) {
			throw new IllegalStateException("JWT secret must be configured");
		}
		
		byte[] decodedKey;
		
		try {
			decodedKey = Base64.getDecoder().decode(jwtProperties.getSecret());
		}
		catch (IllegalArgumentException e) {
			throw new IllegalStateException("JWT secret key must be valid Base64 value", e);
		}
		
		if(decodedKey.length <32) {
			throw new IllegalStateException("JWT secret key mush contain 32 bytes");
		}
		
		return new SecretKeySpec(decodedKey, "HmacSHA256");
	}
	
	@Bean
	public JwtEncoder jwtEncoder(SecretKey secretKey) {
		return new NimbusJwtEncoder(
				new ImmutableSecret<>(secretKey)
				);
	}
	
	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, JwtProperties jwtProperties, SessionJwtValidator sessionJwtValidator) {
		
		NimbusJwtDecoder decoder = NimbusJwtDecoder
				.withSecretKey(jwtSecretKey)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		
		
		OAuth2TokenValidator<Jwt> issuervalidator = JwtValidators.createDefaultWithIssuer(jwtProperties.getIssuer());
		
		OAuth2TokenValidator<Jwt> combinedValidator = new DelegatingOAuth2TokenValidator<>(
				issuervalidator,
				sessionJwtValidator
				);
		
		
		decoder.setJwtValidator(
				combinedValidator
				);
		
		return decoder;
	}
	
	
	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter() {
		
		JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
		
		authoritiesConverter.setAuthoritiesClaimName("roles");
		authoritiesConverter.setAuthorityPrefix("");
		
		JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
		authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
		
		return authenticationConverter;
	}

	
}

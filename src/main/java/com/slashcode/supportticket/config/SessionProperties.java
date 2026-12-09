package com.slashcode.supportticket.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.session")
public class SessionProperties {

	
	private long maxLifetimeSeconds = 2592000; // 30 days

	public long getMaxLifetimeSeconds() {
		return maxLifetimeSeconds;
	}

	public void setMaxLifetimeSeconds(long maxLifetimeSeconds) {
		this.maxLifetimeSeconds = maxLifetimeSeconds;
	}
	
	
	
}

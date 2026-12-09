package com.slashcode.supportticket.session.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.slashcode.supportticket.session.model.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID>{

}

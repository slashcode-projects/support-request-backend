package com.slashcode.supportticket.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slashcode.supportticket.dto.user.CreateUserRequest;
import com.slashcode.supportticket.dto.user.UpdateUserRequest;
import com.slashcode.supportticket.dto.user.UpdateUserStatusRequest;
import com.slashcode.supportticket.dto.user.UserResponse;
import com.slashcode.supportticket.response.ApiResponse;
import com.slashcode.supportticket.service.UserService;
import com.slashcode.supportticket.util.ResponseUtils;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(
		name = "User Management APIs",
		description = "APIs for user related operations"
		)
@RestController
@RequestMapping("/users")
public class UserController {
	
	private final UserService userService;
	
	public UserController(UserService userService) {
		this.userService = userService;
	}

	@Operation(summary = "Create User", 
			description = "Create User for System by Admin only")
	@Secured("ROLE_ADMIN")
	@PostMapping
	public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request){
		return ResponseUtils.getResponse(HttpStatus.CREATED, "Users created successfully", userService.createUser(request));
	}
	
	@Operation(summary = "Get Users", 
			description = "Get all users present in the system")
	@Secured({"ROLE_ADMIN", "ROLE_SUPPORT"})
	@GetMapping
	public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(){
		return ResponseUtils.getResponse(HttpStatus.OK, "Users fetched successfully", userService.getAllUsers());
	}
	
	@Operation(summary = "Get specific user", 
			description = "Retrieve the specific user by its id")
	@Secured({"ROLE_ADMIN","ROLE_SUPPORT"})
	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id){
		return ResponseUtils.getResponse(HttpStatus.OK, "Users fetched successfully",userService.getUserById(id));		
	}

	@Operation(summary = "Update user", 
			description = "Update the specific user by its id")
	@Secured("ROLE_ADMIN")
	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> updateUser(@Valid @RequestBody UpdateUserRequest request, @PathVariable Long id){
		return ResponseUtils.getResponse(HttpStatus.OK, "User updated successfully", userService.updateUser(id,request));		
	}
	
	@Operation(summary = "Update user status", 
			description = "Update the status of specific user by its id")
	@Secured("ROLE_ADMIN")
	@PatchMapping("/{id}/status")
	public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(@Valid @RequestBody UpdateUserStatusRequest request, @PathVariable Long id){
		return ResponseUtils.getResponse(HttpStatus.OK, "User status updated successfully", userService.updateUserStatus(id,request));
	}
	
}

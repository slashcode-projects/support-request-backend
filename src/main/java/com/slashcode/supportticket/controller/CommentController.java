package com.slashcode.supportticket.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slashcode.supportticket.dto.comment.CommentResponse;
import com.slashcode.supportticket.dto.comment.CreateCommentRequest;
import com.slashcode.supportticket.response.ApiResponse;
import com.slashcode.supportticket.service.CommentService;
import com.slashcode.supportticket.util.ResponseUtils;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(
		name = "Comments Management APIs",
		description = "APIs for comment related operations"
		)
@RestController
@RequestMapping("/tickets/{ticketId}/comments")
public class CommentController {

	private final CommentService commentService;
	
	public CommentController(CommentService commentService) {
		this.commentService = commentService;
	}

	@Operation(summary = "Create comment", 
			description = "Create comment for specific tickets")
	@Secured({"ROLE_ADMIN", "ROLE_SUPPORT", "ROLE_EMPLOYEE"})
	@PostMapping
	public ResponseEntity<ApiResponse<CommentResponse>> addComment(
			@PathVariable Long ticketId,
			@Valid @RequestBody CreateCommentRequest request, 
			JwtAuthenticationToken authentication
			){
		
		String userId = authentication.getToken().getClaimAsString("userId");
		request.setUserId(Long.valueOf(userId));
		
		CommentResponse commentResponse = commentService.addComment(ticketId, request);
		return ResponseUtils.getResponse(HttpStatus.CREATED, "Comment created successfully", commentResponse);
	}
	
	@Operation(summary = "Get comments", 
			description = "Get all comments for specific tickets")
	@Secured({"ROLE_ADMIN", "ROLE_SUPPORT", "ROLE_EMPLOYEE"})
	@GetMapping
	public ResponseEntity<ApiResponse<List<CommentResponse>>> getCommentsByTicketId(@PathVariable Long ticketId){
		List<CommentResponse> response = commentService.getCommentsByTicketId(ticketId);
		return ResponseUtils.getResponse(HttpStatus.OK, "Comments fetched successfully", response);
	}
	
	
}

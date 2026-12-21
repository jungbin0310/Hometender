package com.hometender.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hometender.dto.AuthRequestDTO;
import com.hometender.dto.UserResponseDTO;
import com.hometender.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 회원가입·로그인·로그아웃·세션 상태 조회를 담당하는 인증 REST API 컨트롤러입니다.
 *
 * <p>JPA User 엔티티 대신 비밀번호가 제외된 {@link UserResponseDTO}만 세션과 JSON 응답에 사용합니다.</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	/** HttpSession에 로그인 사용자 정보(UserResponseDTO)를 보관할 때 사용하는 표준 세션 키 */
	public static final String SESSION_USER_KEY = "LOGIN_USER";

	private final AuthService authService;

	/**
	 * 생성자 주입으로 AuthService를 전달받습니다.
	 */
	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	/**
	 * 신규 회원가입을 처리합니다.
	 *
	 * @return 성공 시 201 Created + UserResponseDTO, 유효성/중복 오류 시 400 Bad Request + message
	 */
	@PostMapping("/register")
	public ResponseEntity<?> register(@RequestBody AuthRequestDTO requestDTO) {
		try {
			UserResponseDTO createdUser = authService.register(requestDTO);
			return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * 로그인을 검증하고 성공 시 HttpSession에 로그인 사용자 DTO를 저장합니다.
	 *
	 * @return 성공 시 200 OK + UserResponseDTO, 인증 실패 시 401 Unauthorized + message
	 */
	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody AuthRequestDTO requestDTO, HttpSession session) {
		try {
			UserResponseDTO loginUser = authService.login(requestDTO);
			// 비밀번호가 제거된 안전한 UserResponseDTO만 서버 세션에 보관합니다.
			session.setAttribute(SESSION_USER_KEY, loginUser);
			return ResponseEntity.ok(loginUser);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * 현재 활성화된 HttpSession을 무효화하여 로그아웃합니다.
	 *
	 * @return 200 OK + 로그아웃 안내 메시지
	 */
	@PostMapping("/logout")
	public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return ResponseEntity.ok(Map.of("message", "로그아웃되었습니다."));
	}

	/**
	 * 현재 브라우저 세션의 로그인 상태를 조회합니다.
	 *
	 * <p>비로그인 상태로 메인·목록 페이지를 열었을 때 브라우저 개발자 도구 콘솔에
	 * 401 빨간 오류가 찍히지 않도록 항상 200 OK로 {@code loggedIn: true/false}를 반환합니다.</p>
	 *
	 * @return 로그인 상태 및 사용자 정보 Map (200 OK)
	 */
	@GetMapping("/me")
	public ResponseEntity<Map<String, Object>> getCurrentUser(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		Object sessionAttr = (session != null) ? session.getAttribute(SESSION_USER_KEY) : null;

		Map<String, Object> response = new LinkedHashMap<>();
		if (sessionAttr instanceof UserResponseDTO loginUser) {
			response.put("loggedIn", true);
			response.put("user", loginUser);
		} else {
			response.put("loggedIn", false);
		}
		return ResponseEntity.ok(response);
	}
}

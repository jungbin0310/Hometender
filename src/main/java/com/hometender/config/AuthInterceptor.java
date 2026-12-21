package com.hometender.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.hometender.controller.AuthController;
import com.hometender.dto.UserResponseDTO;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 보호된 API 엔드포인트 진입 전에 로그인 여부와 관리자(ADMIN) 권한을 일괄 검증하는
 * Spring MVC {@link HandlerInterceptor} 구현체입니다.
 *
 * <p><b>[HandlerInterceptor 권한 차단 흐름]</b><br>
 * 1. 클라이언트 요청이 {@code DispatcherServlet}에 도착하면, 대상 {@code @RestController} 메서드가
 *    실행되기 직전에 {@link #preHandle}이 먼저 호출됩니다.<br>
 * 2. <b>1단계(로그인 인증 확인)</b>: {@code request.getSession(false)}로 기존 세션만 조회하여
 *    {@code LOGIN_USER} 속성이 없으면 즉시 HTTP {@code 401 Unauthorized} JSON을 작성하고
 *    {@code false}를 반환하여 컨트롤러 진입 자체를 차단합니다.<br>
 * 3. <b>2단계(관리자 인가 확인)</b>: 요청 URI가 {@code "/api/admin/"}으로 시작하는데
 *    로그인 사용자의 {@code isAdmin()}이 {@code false}이면 즉시 HTTP {@code 403 Forbidden} JSON을
 *    작성하고 {@code false}를 반환해 일반 회원의 관리자 API 호출을 원천 차단합니다.<br>
 * 4. 모든 검증을 통과하면 {@code true}를 반환하여 정상적으로 컨트롤러 메서드가 실행됩니다.</p>
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {

		// 1단계: 기존 세션에서 로그인 사용자(UserResponseDTO) 확인 (없을 때 새 세션을 만들지 않도록 false 전달)
		HttpSession session = request.getSession(false);
		Object sessionAttr = (session != null) ? session.getAttribute(AuthController.SESSION_USER_KEY) : null;

		if (!(sessionAttr instanceof UserResponseDTO loginUser)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setContentType("application/json;charset=UTF-8");
			response.getWriter().write("{\"message\":\"로그인이 필요합니다.\"}");
			return false;
		}

		// 2단계: 관리자 전용 API("/api/admin/**") 요청 시 ADMIN 권한 보유 여부 확인
		String requestUri = request.getRequestURI();
		if (requestUri != null && requestUri.startsWith("/api/admin/") && !loginUser.isAdmin()) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.setContentType("application/json;charset=UTF-8");
			response.getWriter().write("{\"message\":\"관리자 권한이 필요합니다.\"}");
			return false;
		}

		// 인증·인가 검증을 모두 통과했으므로 컨트롤러 실행을 허용합니다.
		return true;
	}
}

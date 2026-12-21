package com.hometender.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hometender.dto.UserResponseDTO;
import com.hometender.service.CocktailService;
import com.hometender.service.PantryService;

import jakarta.servlet.http.HttpSession;

/**
 * 로그인 사용자의 보유 재료를 기반으로 제작 가능·매칭률 상위 칵테일을 추천하는 REST API 컨트롤러입니다.
 *
 * <p>{@code /api/recommend/**} 경로는 {@code AuthInterceptor}가 진입 전에 로그인 여부를 자동 검증합니다.</p>
 */
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

	private final PantryService pantryService;
	private final CocktailService cocktailService;

	/**
	 * 생성자 주입으로 PantryService와 CocktailService를 전달받습니다.
	 */
	public RecommendController(PantryService pantryService, CocktailService cocktailService) {
		this.pantryService = pantryService;
		this.cocktailService = cocktailService;
	}

	/**
	 * 현재 로그인한 사용자의 보유 재료 기준 칵테일 추천 결과와 알코올 필터 옵션을 반환합니다.
	 *
	 * @param mode      추천 탭 모드 ("all", "craftable", "almost")
	 * @param alcoholic 알코올 유형 필터 (선택)
	 * @return 200 OK + 추천 결과 Map (KPI, 보유 재료, 추천 리스트, alcoholicTypes 포함)
	 */
	@GetMapping
	public ResponseEntity<Map<String, Object>> getRecommendations(
			@RequestParam(name = "mode", defaultValue = "all") String mode,
			@RequestParam(name = "alcoholic", required = false) String alcoholic,
			HttpSession session) {
		UserResponseDTO loginUser = (UserResponseDTO) session.getAttribute(AuthController.SESSION_USER_KEY);

		Map<String, Object> result = pantryService.recommendCocktails(
				loginUser.getUserId(),
				mode,
				alcoholic
		);
		// 추천 화면의 알코올 필터 드롭다운을 채우기 위해 동적 알코올 유형 목록을 함께 내려줍니다.
		result.put("alcoholicTypes", cocktailService.getFilterOptions().get("alcoholicTypes"));
		return ResponseEntity.ok(result);
	}
}

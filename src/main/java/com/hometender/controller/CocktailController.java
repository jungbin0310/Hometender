package com.hometender.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hometender.dto.CocktailDTO;
import com.hometender.dto.CocktailPageResponseDTO;
import com.hometender.dto.IngredientDTO;
import com.hometender.dto.UserResponseDTO;
import com.hometender.service.CocktailService;
import com.hometender.service.PantryService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 칵테일 레시피 검색·필터·요약·랜덤 추천·상세 조회를 제공하는 REST API 컨트롤러입니다.
 *
 * <p>JPA Entity를 외부로 직접 반환하지 않고, {@link CocktailService}가 변환한
 * 순수 DTO와 {@link ResponseEntity}를 통해 명확한 HTTP 상태 코드(200 OK / 404 Not Found)로 응답합니다.</p>
 */
@RestController
@RequestMapping("/api/cocktails")
public class CocktailController {

	private final CocktailService cocktailService;
	private final PantryService pantryService;

	/**
	 * 생성자 주입으로 CocktailService와 PantryService(상세 화면 보유 재료 여부 표시용)를 전달받습니다.
	 */
	public CocktailController(CocktailService cocktailService, PantryService pantryService) {
		this.cocktailService = cocktailService;
		this.pantryService = pantryService;
	}

	/**
	 * 다중 필터·검색어·난이도·정렬·페이징 조건으로 칵테일 목록을 조회합니다.
	 *
	 * @return 200 OK + CocktailPageResponseDTO JSON
	 */
	@GetMapping
	public ResponseEntity<CocktailPageResponseDTO> searchCocktails(
			@RequestParam(name = "keyword", required = false) String keyword,
			@RequestParam(name = "alcoholic", required = false) String alcoholic,
			@RequestParam(name = "category", required = false) String category,
			@RequestParam(name = "glass", required = false) String glass,
			@RequestParam(name = "difficulty", required = false) String difficulty,
			@RequestParam(name = "sort", defaultValue = "name_asc") String sort,
			@RequestParam(name = "page", defaultValue = "1") int page,
			@RequestParam(name = "pageSize", defaultValue = "12") int pageSize) {
		CocktailPageResponseDTO response = cocktailService.searchCocktails(
				keyword,
				alcoholic,
				category,
				glass,
				difficulty,
				sort,
				page,
				pageSize
		);
		return ResponseEntity.ok(response);
	}

	/**
	 * 검색 화면의 드롭다운에 사용할 필터 옵션 목록(카테고리, 알코올 구분, 글라스)을 조회합니다.
	 *
	 * @return 200 OK + 필터 옵션 Map JSON
	 */
	@GetMapping("/filters")
	public ResponseEntity<Map<String, List<String>>> getFilterOptions() {
		return ResponseEntity.ok(cocktailService.getFilterOptions());
	}

	/**
	 * 메인 대시보드용 통계(총 칵테일·재료·카테고리 수)와 대표 칵테일 6선을 조회합니다.
	 *
	 * @return 200 OK + 대시보드 요약 Map JSON
	 */
	@GetMapping("/summary")
	public ResponseEntity<Map<String, Object>> getHomeSummary() {
		return ResponseEntity.ok(cocktailService.getHomeSummary());
	}

	/**
	 * 오늘의 랜덤 칵테일 1건을 추천합니다.
	 *
	 * @return 200 OK + CocktailDTO (DB가 비어 있으면 404 Not Found)
	 */
	@GetMapping("/random")
	public ResponseEntity<CocktailDTO> getRandomCocktail() {
		CocktailDTO randomCocktail = cocktailService.getRandomCocktail();
		if (randomCocktail == null) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok(randomCocktail);
	}

	/**
	 * 칵테일 ID로 단건 상세 정보(정규화 재료 목록 포함)를 조회합니다.
	 * 로그인 세션이 존재하는 경우 각 재료의 사용자 보유 여부(owned)를 함께 표시해 반환합니다.
	 *
	 * @param id      칵테일 고유 ID
	 * @param request 현재 HTTP 요청 (기존 세션 존재 시에만 조회)
	 * @return 200 OK + CocktailDTO (존재하지 않으면 404 Not Found)
	 */
	@GetMapping("/{id}")
	public ResponseEntity<CocktailDTO> getCocktailDetail(
			@PathVariable("id") String id,
			HttpServletRequest request) {
		CocktailDTO detail = cocktailService.getCocktailDetail(id);
		if (detail == null) {
			return ResponseEntity.notFound().build();
		}

		// 로그인한 사용자라면 보유 표준 재료 ID 집합을 조회해 각 IngredientDTO의 owned 플래그를 세팅합니다.
		HttpSession session = request.getSession(false);
		Object sessionAttr = (session != null) ? session.getAttribute(AuthController.SESSION_USER_KEY) : null;
		if (sessionAttr instanceof UserResponseDTO loginUser && detail.getIngredients() != null) {
			Set<Integer> ownedIds = pantryService.getOwnedIngredientIds(loginUser.getUserId());
			for (IngredientDTO ingredient : detail.getIngredients()) {
				boolean isOwned = ingredient.getIngredientId() != null
						&& ownedIds.contains(ingredient.getIngredientId());
				ingredient.setOwned(isOwned);
			}
		}

		return ResponseEntity.ok(detail);
	}
}

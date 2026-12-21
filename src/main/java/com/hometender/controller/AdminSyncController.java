package com.hometender.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hometender.service.CocktailService;
import com.hometender.service.CocktailSyncService;

/**
 * 관리자(ADMIN) 전용 TheCocktailDB 외부 API 동기화 및 DB 현황 조회 컨트롤러입니다.
 *
 * <p>이 컨트롤러의 모든 경로({@code /api/admin/sync/**})는 {@code WebConfig}에 등록된
 * {@code AuthInterceptor}가 진입 전에 로그인(401) 및 관리자 권한(403)을 자동으로 선검증합니다.</p>
 */
@RestController
@RequestMapping("/api/admin/sync")
public class AdminSyncController {

	private final CocktailSyncService cocktailSyncService;
	private final CocktailService cocktailService;

	/**
	 * 생성자 주입으로 CocktailSyncService와 CocktailService를 전달받습니다.
	 */
	public AdminSyncController(CocktailSyncService cocktailSyncService, CocktailService cocktailService) {
		this.cocktailSyncService = cocktailSyncService;
		this.cocktailService = cocktailService;
	}

	/**
	 * 현재 MySQL DB에 적재된 칵테일·표준 재료·카테고리 현황을 반환합니다.
	 *
	 * @return 200 OK + totalCocktails, totalIngredients, totalCategories
	 */
	@GetMapping("/status")
	public ResponseEntity<Map<String, Object>> getSyncStatus() {
		Map<String, Object> summary = cocktailService.getHomeSummary();

		Map<String, Object> status = new LinkedHashMap<>();
		status.put("totalCocktails", summary.get("totalCocktails"));
		status.put("totalIngredients", summary.get("totalIngredients"));
		status.put("totalCategories", summary.get("totalCategories"));
		return ResponseEntity.ok(status);
	}

	/**
	 * 외부 API에서 칵테일 데이터를 수집해 DB에 정규화 동기화합니다.
	 *
	 * @param mode   동기화 모드 ("letter": 알파벳 1글자 동기화, "all": A~Z 전체 동기화)
	 * @param letter mode가 "letter"일 때 동기화할 영문 1글자 (a~z)
	 * @return 200 OK + 처리 결과 및 최신 DB 건수, 잘못된 파라미터 시 400 Bad Request
	 */
	@PostMapping
	public ResponseEntity<Map<String, Object>> executeSync(
			@RequestParam(name = "mode") String mode,
			@RequestParam(name = "letter", required = false) String letter) {

		if ("letter".equalsIgnoreCase(mode)) {
			if (letter == null || letter.trim().length() != 1) {
				return ResponseEntity.badRequest()
						.body(Map.of("message", "동기화할 영문 알파벳 1글자(a~z)를 정확히 입력해 주세요."));
			}

			char ch = Character.toLowerCase(letter.trim().charAt(0));
			if (ch < 'a' || ch > 'z') {
				return ResponseEntity.badRequest()
						.body(Map.of("message", "영문 소문자 a~z 범위의 1글자만 동기화할 수 있습니다."));
			}

			int savedCount = cocktailSyncService.syncByFirstLetter(ch);
			Map<String, Object> summary = cocktailService.getHomeSummary();

			Map<String, Object> result = new LinkedHashMap<>();
			result.put("savedCount", savedCount);
			result.put("totalCocktails", cocktailSyncService.getTotalCocktailCount());
			result.put("totalIngredients", cocktailSyncService.getTotalIngredientCount());
			result.put("totalCategories", summary.get("totalCategories"));
			result.put("message", "알파벳 '" + Character.toUpperCase(ch) + "' 동기화가 완료되었습니다. (" + savedCount + "건 처리)");
			return ResponseEntity.ok(result);
		}

		if ("all".equalsIgnoreCase(mode)) {
			int savedCount = cocktailSyncService.syncAllAlphabetCocktails();
			Map<String, Object> summary = cocktailService.getHomeSummary();

			Map<String, Object> result = new LinkedHashMap<>();
			result.put("savedCount", savedCount);
			result.put("totalCocktails", cocktailSyncService.getTotalCocktailCount());
			result.put("totalIngredients", cocktailSyncService.getTotalIngredientCount());
			result.put("totalCategories", summary.get("totalCategories"));
			result.put("message", "전체 알파벳(A~Z) 동기화가 완료되었습니다. (총 " + savedCount + "건 처리)");
			return ResponseEntity.ok(result);
		}

		return ResponseEntity.badRequest()
				.body(Map.of("message", "지원하지 않는 동기화 모드입니다. ('letter' 또는 'all'만 허용됩니다.)"));
	}
}

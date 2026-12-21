package com.hometender.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hometender.dto.PantryItemDTO;
import com.hometender.dto.PantryRequestDTO;
import com.hometender.dto.UserResponseDTO;
import com.hometender.service.PantryService;

import jakarta.servlet.http.HttpSession;

/**
 * 표준 재료 목록 조회(공개) 및 로그인 사용자의 보유 중 재료(마이바/팬트리) 관리 REST API 컨트롤러입니다.
 *
 * <p>{@code /api/pantry/**} 경로는 {@code AuthInterceptor}가 진입 전에 로그인 여부를 자동 검증하며,
 * {@code /api/ingredients}는 비로그인 사용자도 조회할 수 있도록 공개 경로로 유지됩니다.</p>
 */
@RestController
@RequestMapping("/api")
public class PantryController {

	private static final int POPULAR_INGREDIENT_LIMIT = 15;

	private final PantryService pantryService;

	/**
	 * 생성자 주입으로 PantryService를 전달받습니다.
	 */
	public PantryController(PantryService pantryService) {
		this.pantryService = pantryService;
	}

	/**
	 * 전체 표준 재료 목록과 인기 재료 상위 15개를 반환합니다. (공개 API)
	 *
	 * @return 200 OK + allIngredients, popularIngredients
	 */
	@GetMapping("/ingredients")
	public ResponseEntity<Map<String, Object>> getIngredients() {
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("allIngredients", pantryService.getAllStandardIngredients());
		response.put("popularIngredients", pantryService.getPopularIngredients(POPULAR_INGREDIENT_LIMIT));
		return ResponseEntity.ok(response);
	}

	/**
	 * 현재 로그인한 사용자의 보유 재료 목록을 조회합니다.
	 *
	 * @return 200 OK + PantryItemDTO 리스트
	 */
	@GetMapping("/pantry")
	public ResponseEntity<List<PantryItemDTO>> getMyPantry(HttpSession session) {
		UserResponseDTO loginUser = (UserResponseDTO) session.getAttribute(AuthController.SESSION_USER_KEY);
		return ResponseEntity.ok(pantryService.getUserPantry(loginUser.getUserId()));
	}

	/**
	 * 현재 로그인한 사용자의 팬트리에 재료를 추가합니다.
	 *
	 * @return 성공 시 201 Created + PantryItemDTO, 중복/유효성 오류 시 400 Bad Request + message
	 */
	@PostMapping("/pantry")
	public ResponseEntity<?> addPantryItem(@RequestBody PantryRequestDTO requestDTO, HttpSession session) {
		UserResponseDTO loginUser = (UserResponseDTO) session.getAttribute(AuthController.SESSION_USER_KEY);
		try {
			PantryItemDTO created = pantryService.addPantryItem(loginUser.getUserId(), requestDTO);
			return ResponseEntity.status(HttpStatus.CREATED).body(created);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
		}
	}

	/**
	 * 현재 로그인한 사용자가 본인 소유의 팬트리 항목을 삭제합니다.
	 *
	 * @param pantryId 삭제할 팬트리 항목 PK
	 * @return 삭제 성공 시 204 No Content, 존재하지 않거나 타인 소유이면 404 Not Found
	 */
	@DeleteMapping("/pantry/{pantryId}")
	public ResponseEntity<Void> deletePantryItem(
			@PathVariable("pantryId") Integer pantryId,
			HttpSession session) {
		UserResponseDTO loginUser = (UserResponseDTO) session.getAttribute(AuthController.SESSION_USER_KEY);
		boolean deleted = pantryService.deletePantryItem(loginUser.getUserId(), pantryId);
		if (!deleted) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.noContent().build();
	}
}

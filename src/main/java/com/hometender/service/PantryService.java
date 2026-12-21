package com.hometender.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hometender.dto.CocktailDTO;
import com.hometender.dto.IngredientDTO;
import com.hometender.dto.PantryItemDTO;
import com.hometender.dto.PantryRequestDTO;
import com.hometender.dto.RecommendResultDTO;
import com.hometender.entity.Cocktail;
import com.hometender.entity.CocktailIngredient;
import com.hometender.entity.Ingredient;
import com.hometender.entity.User;
import com.hometender.entity.UserPantry;
import com.hometender.repository.CocktailRepository;
import com.hometender.repository.IngredientRepository;
import com.hometender.repository.UserPantryRepository;
import com.hometender.repository.UserRepository;

/**
 * 사용자 보유 재료(마이바/팬트리) 관리와 보유 재료 기반 칵테일 추천 매칭 알고리즘을 처리하는 서비스입니다.
 */
@Service
public class PantryService {

	private static final int MAX_BRAND_LENGTH = 100;

	private final UserPantryRepository userPantryRepository;
	private final IngredientRepository ingredientRepository;
	private final UserRepository userRepository;
	private final CocktailRepository cocktailRepository;

	/**
	 * 생성자 주입으로 팬트리·재료·회원·칵테일 Repository를 전달받습니다.
	 */
	public PantryService(
			UserPantryRepository userPantryRepository,
			IngredientRepository ingredientRepository,
			UserRepository userRepository,
			CocktailRepository cocktailRepository) {
		this.userPantryRepository = userPantryRepository;
		this.ingredientRepository = ingredientRepository;
		this.userRepository = userRepository;
		this.cocktailRepository = cocktailRepository;
	}

	/**
	 * 전체 표준 재료 목록을 이름 오름차순으로 조회해 DTO 리스트로 반환합니다.
	 */
	@Transactional(readOnly = true)
	public List<IngredientDTO> getAllStandardIngredients() {
		List<Ingredient> entities = ingredientRepository.findAllByOrderByNameAsc();
		List<IngredientDTO> result = new ArrayList<>(entities.size());
		for (Ingredient entity : entities) {
			result.add(new IngredientDTO(entity.getIngredientId(), entity.getName(), ""));
		}
		return result;
	}

	/**
	 * 칵테일 레시피에서 가장 많이 사용되는 인기 표준 재료 상위 N개를 조회해 DTO 리스트로 반환합니다.
	 *
	 * @param limit 조회할 인기 재료 개수 (1 미만이면 15 적용)
	 */
	@Transactional(readOnly = true)
	public List<IngredientDTO> getPopularIngredients(int limit) {
		int safeLimit = (limit < 1) ? 15 : limit;
		List<Ingredient> entities = ingredientRepository.findPopularIngredients(PageRequest.of(0, safeLimit));
		List<IngredientDTO> result = new ArrayList<>(entities.size());
		for (Ingredient entity : entities) {
			result.add(new IngredientDTO(entity.getIngredientId(), entity.getName(), ""));
		}
		return result;
	}

	/**
	 * 특정 회원이 보유 중인 팬트리 재료 목록을 조회합니다.
	 * ({@code JOIN FETCH up.ingredient}를 통해 N+1 쿼리 없이 단일 쿼리로 로딩합니다.)
	 *
	 * @param userId 회원 PK
	 * @return 최근 등록순 PantryItemDTO 목록
	 */
	@Transactional(readOnly = true)
	public List<PantryItemDTO> getUserPantry(Integer userId) {
		if (userId == null) {
			return Collections.emptyList();
		}
		List<UserPantry> entities = userPantryRepository.findByUserIdWithIngredient(userId);
		List<PantryItemDTO> result = new ArrayList<>(entities.size());
		for (UserPantry entity : entities) {
			result.add(PantryItemDTO.from(entity));
		}
		return result;
	}

	/**
	 * 특정 회원이 보유 중인 표준 재료 ID의 중복 제거 집합(Set)을 조회합니다.
	 * 상세 화면의 보유 여부 배지 표시 및 추천 매칭률 계산에 사용됩니다.
	 *
	 * @param userId 회원 PK
	 * @return 보유 표준 재료 ID Set
	 */
	@Transactional(readOnly = true)
	public Set<Integer> getOwnedIngredientIds(Integer userId) {
		if (userId == null) {
			return Collections.emptySet();
		}
		Set<Integer> ids = userPantryRepository.findDistinctIngredientIdsByUserId(userId);
		return (ids != null) ? ids : Collections.emptySet();
	}

	/**
	 * 사용자의 팬트리에 새 재료(및 선택적 제조사/제품명)를 등록합니다.
	 *
	 * @param userId 현재 로그인한 회원 PK
	 * @param req    등록할 재료 ID 및 제조사 정보
	 * @return 저장된 PantryItemDTO
	 * @throws IllegalArgumentException 필수값 누락, 길이 초과, 중복 등록 또는 존재하지 않는 재료/회원일 때
	 */
	@Transactional
	public PantryItemDTO addPantryItem(Integer userId, PantryRequestDTO req) {
		if (userId == null) {
			throw new IllegalArgumentException("로그인이 필요합니다.");
		}
		if (req == null || req.getIngredientId() == null) {
			throw new IllegalArgumentException("등록할 재료를 선택해 주세요.");
		}

		// 제조사(brand) 정규화: null -> "", 앞뒤 공백 제거 및 100자 길이 제한
		String cleanBrand = (req.getBrand() != null) ? req.getBrand().trim() : "";
		if (cleanBrand.length() > MAX_BRAND_LENGTH) {
			cleanBrand = cleanBrand.substring(0, MAX_BRAND_LENGTH);
		}

		Integer ingredientId = req.getIngredientId();

		// 동일 사용자 + 동일 재료 + 동일 제조사 중복 등록 방지
		if (userPantryRepository.existsByUserUserIdAndIngredientIngredientIdAndBrand(
				userId, ingredientId, cleanBrand)) {
			throw new IllegalArgumentException("이미 동일한 재료와 제조사가 등록되어 있습니다.");
		}

		User user = userRepository.findById(userId)
				.orElseThrow(() -> new IllegalArgumentException("회원 정보를 찾을 수 없습니다."));
		Ingredient ingredient = ingredientRepository.findById(ingredientId)
				.orElseThrow(() -> new IllegalArgumentException("존재하지 않는 표준 재료입니다."));

		UserPantry newPantry = new UserPantry(user, ingredient, cleanBrand);
		UserPantry saved = userPantryRepository.save(newPantry);
		return PantryItemDTO.from(saved);
	}

	/**
	 * 팬트리 항목을 삭제합니다.
	 *
	 * <p><b>[본인 소유 삭제 검증]</b><br>
	 * {@code findByPantryIdAndUserUserId(pantryId, userId)}로 조회하여
	 * 요청한 항목이 실제로 현재 로그인한 사용자 본인의 소유임이 확인된 경우에만 삭제합니다.
	 * 항목이 없거나 타인 소유인 경우 삭제하지 않고 {@code false}를 반환합니다.</p>
	 *
	 * @param userId   현재 로그인한 회원 PK
	 * @param pantryId 삭제할 팬트리 항목 PK
	 * @return 본인 소유 항목 삭제 성공 시 true, 없거나 타인 소유면 false
	 */
	@Transactional
	public boolean deletePantryItem(Integer userId, Integer pantryId) {
		if (userId == null || pantryId == null) {
			return false;
		}
		Optional<UserPantry> targetOpt = userPantryRepository.findByPantryIdAndUserUserId(pantryId, userId);
		if (targetOpt.isEmpty()) {
			return false;
		}
		userPantryRepository.delete(targetOpt.get());
		return true;
	}

	/**
	 * 사용자의 보유 재료를 기반으로 제작 가능·유사 매칭 칵테일 레시피를 추천합니다.
	 *
	 * <p><b>[핵심 매칭 알고리즘 원리]</b><br>
	 * 1. {@code findDistinctIngredientIdsByUserId}로 중복 제거된 보유 표준 재료 ID 집합을 조회하여,
	 *    같은 재료를 제조사별로 여러 개 등록해도 매칭률이 왜곡되지 않도록 보장합니다.<br>
	 * 2. {@code cocktailRepository.findAllWithIngredients()}의 {@code LEFT JOIN FETCH}로
	 *    전체 칵테일과 재료 그래프를 1회 쿼리로 로딩해 N+1 병목을 제거합니다.<br>
	 * 3. 각 칵테일의 재료를 보유({@code matchedIngredients}) / 미보유({@code missingIngredients})로 분류해
	 *    매칭률({@code matchRate})과 즉시 제작 가능 여부({@code canMakeNow})를 산출하고,<br>
	 * 4. <b>매칭률 내림차순 → 부족 재료 수 오름차순 → 칵테일 이름 오름차순</b> 3단계 복합 정렬을 수행합니다.</p>
	 *
	 * @param userId    현재 로그인한 회원 PK
	 * @param mode      추천 모드 ("craftable": 100% 제작 가능, "almost": 부족 1개, "all": 전체 매칭)
	 * @param alcoholic 알코올 구분 필터 (선택)
	 * @return KPI 통계, 보유 재료 목록, 추천 결과 리스트를 담은 Map
	 */
	@Transactional(readOnly = true)
	public Map<String, Object> recommendCocktails(Integer userId, String mode, String alcoholic) {
		Set<Integer> ownedIds = getOwnedIngredientIds(userId);
		List<PantryItemDTO> pantryItems = getUserPantry(userId);

		// 보유 재료가 하나도 없으면 DB 전체 스캔 없이 즉시 빈 결과 반환
		if (ownedIds.isEmpty()) {
			Map<String, Object> emptyResult = new LinkedHashMap<>();
			emptyResult.put("ownedIngredientCount", 0);
			emptyResult.put("craftableCount", 0);
			emptyResult.put("almostCount", 0);
			emptyResult.put("totalMatchedCount", 0);
			emptyResult.put("pantryItems", pantryItems);
			emptyResult.put("recommendations", Collections.emptyList());
			return emptyResult;
		}

		String normalizedAlcoholic = (alcoholic != null && !alcoholic.trim().isEmpty())
				? alcoholic.trim()
				: null;
		String normalizedMode = (mode != null && !mode.trim().isEmpty())
				? mode.trim().toLowerCase()
				: "all";

		// LEFT JOIN FETCH 1회 조회로 전체 칵테일 + 연관 재료를 메모리로 로딩
		List<Cocktail> allCocktails = cocktailRepository.findAllWithIngredients();

		int craftableCount = 0;
		int almostCount = 0;
		int totalMatchedCount = 0;
		List<RecommendResultDTO> recommendations = new ArrayList<>();

		for (Cocktail cocktail : allCocktails) {
			// 알코올 필터 적용
			if (normalizedAlcoholic != null && !normalizedAlcoholic.equals(cocktail.getAlcoholic())) {
				continue;
			}

			List<CocktailIngredient> mappings = cocktail.getCocktailIngredients();
			if (mappings == null || mappings.isEmpty()) {
				continue;
			}

			// 매핑 PK 순으로 정렬해 레시피 원래 순서를 유지
			List<CocktailIngredient> sortedMappings = new ArrayList<>(mappings);
			sortedMappings.sort(Comparator.comparing(
					CocktailIngredient::getId,
					Comparator.nullsLast(Comparator.naturalOrder())
			));

			List<IngredientDTO> matchedIngredients = new ArrayList<>();
			List<IngredientDTO> missingIngredients = new ArrayList<>();

			for (CocktailIngredient mapping : sortedMappings) {
				Ingredient ingredient = mapping.getIngredient();
				if (ingredient == null) {
					continue;
				}
				IngredientDTO ingDto = new IngredientDTO(
						ingredient.getIngredientId(),
						ingredient.getName(),
						mapping.getMeasure() != null ? mapping.getMeasure() : ""
				);
				boolean isOwned = ownedIds.contains(ingredient.getIngredientId());
				ingDto.setOwned(isOwned);

				if (isOwned) {
					matchedIngredients.add(ingDto);
				} else {
					missingIngredients.add(ingDto);
				}
			}

			int matchedCount = matchedIngredients.size();
			int missingCount = missingIngredients.size();
			int totalCount = matchedCount + missingCount;

			// 재료가 0개이거나 보유 재료와 1개도 겹치지 않는 칵테일은 추천에서 제외
			if (totalCount == 0 || matchedCount == 0) {
				continue;
			}

			int matchRate = (int) Math.round((matchedCount * 100.0) / totalCount);
			boolean canMakeNow = (missingCount == 0);

			// KPI 집계 (현재 선택된 mode 탭과 무관하게 전체 매칭 후보 기준으로 집계)
			totalMatchedCount++;
			if (missingCount == 0) {
				craftableCount++;
			} else if (missingCount == 1) {
				almostCount++;
			}

			// 요청된 mode 조건에 맞는 항목만 최종 추천 리스트에 포함
			if ("craftable".equals(normalizedMode) && missingCount != 0) {
				continue;
			}
			if ("almost".equals(normalizedMode) && missingCount != 1) {
				continue;
			}

			CocktailDTO cocktailDto = toSummaryDTO(cocktail, totalCount);
			recommendations.add(new RecommendResultDTO(
					cocktailDto,
					matchedIngredients,
					missingIngredients,
					totalCount,
					matchedCount,
					missingCount,
					matchRate,
					canMakeNow
			));
		}

		// 3단계 복합 정렬: 1) matchRate 내림차순 -> 2) missingCount 오름차순 -> 3) cocktail.name 오름차순
		recommendations.sort(
				Comparator.comparingInt(RecommendResultDTO::getMatchRate).reversed()
						.thenComparingInt(RecommendResultDTO::getMissingCount)
						.thenComparing(
								r -> r.getCocktail().getName(),
								Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
						)
		);

		Map<String, Object> result = new LinkedHashMap<>();
		result.put("ownedIngredientCount", ownedIds.size());
		result.put("craftableCount", craftableCount);
		result.put("almostCount", almostCount);
		result.put("totalMatchedCount", totalMatchedCount);
		result.put("pantryItems", pantryItems);
		result.put("recommendations", recommendations);
		return result;
	}

	/**
	 * 추천 결과 카드 표시용 CocktailDTO 요약 변환 헬퍼입니다.
	 */
	private CocktailDTO toSummaryDTO(Cocktail entity, int actualIngredientCount) {
		CocktailDTO dto = new CocktailDTO();
		dto.setCocktailId(entity.getCocktailId());
		dto.setName(entity.getName());
		dto.setCategory(entity.getCategory());
		dto.setAlcoholic(entity.getAlcoholic());
		dto.setGlass(entity.getGlass());
		dto.setInstructions(entity.getInstructions());
		dto.setThumbUrl(entity.getThumbUrl());
		dto.setIngredientCount(actualIngredientCount);
		return dto;
	}
}

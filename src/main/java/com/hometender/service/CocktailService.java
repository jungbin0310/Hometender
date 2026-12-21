package com.hometender.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hometender.dto.CocktailDTO;
import com.hometender.dto.CocktailPageResponseDTO;
import com.hometender.dto.IngredientDTO;
import com.hometender.entity.Cocktail;
import com.hometender.entity.CocktailIngredient;
import com.hometender.entity.Ingredient;
import com.hometender.repository.CocktailRepository;
import com.hometender.repository.IngredientRepository;

/**
 * 칵테일 검색·상세·필터 옵션·대시보드 요약·랜덤 추천 비즈니스 로직을 처리하는 서비스입니다.
 *
 * <p><b>[Entity -> DTO 분리 원리]</b><br>
 * JPA Entity를 컨트롤러에서 직접 JSON으로 반환하면 다음과 같은 문제가 발생합니다.<br>
 * 1) 양방향 연관관계(Cocktail <-> CocktailIngredient)로 인한 무한 순환 참조<br>
 * 2) {@code open-in-view=false} 환경에서 지연 로딩(LAZY) 프록시 접근 시 {@code LazyInitializationException}<br>
 * 3) DB 스키마 변경이 외부 API 응답 스펙에 그대로 노출되는 강한 결합<br>
 * 따라서 {@code @Transactional(readOnly = true)} 경계 내부인 이 서비스 계층에서
 * 반드시 순수 DTO({@link CocktailDTO}, {@link IngredientDTO}, {@link CocktailPageResponseDTO})로
 * 변환한 뒤 컨트롤러에 반환합니다.</p>
 */
@Service
@Transactional(readOnly = true)
public class CocktailService {

	private static final int DEFAULT_PAGE_SIZE = 12;
	private static final int MAX_PAGE_SIZE = 50;
	private static final int FEATURED_COCKTAIL_LIMIT = 6;

	private final CocktailRepository cocktailRepository;
	private final IngredientRepository ingredientRepository;

	/**
	 * 생성자 주입으로 칵테일 및 표준 재료 Repository를 전달받습니다.
	 */
	public CocktailService(CocktailRepository cocktailRepository, IngredientRepository ingredientRepository) {
		this.cocktailRepository = cocktailRepository;
		this.ingredientRepository = ingredientRepository;
	}

	/**
	 * 다중 필터·키워드·난이도·정렬·페이징 조건으로 칵테일 목록을 검색합니다.
	 *
	 * @param keyword    칵테일 이름 또는 재료명 검색어
	 * @param alcoholic  알코올 구분 필터
	 * @param category   카테고리 필터
	 * @param glass      글라스 필터
	 * @param difficulty 난이도 필터 ("입문", "중급", "전문가")
	 * @param sort       정렬 키 ("name_asc", "name_desc", "easy", "hard")
	 * @param page       요청 페이지 번호 (1-based)
	 * @param pageSize   페이지당 표시 건수 (기본 12, 최대 50)
	 * @return 페이징 메타데이터와 CocktailDTO 목록을 담은 응답 DTO
	 */
	public CocktailPageResponseDTO searchCocktails(
			String keyword,
			String alcoholic,
			String category,
			String glass,
			String difficulty,
			String sort,
			int page,
			int pageSize) {

		// 페이지 및 페이지 크기 방어 처리 (1-based page -> Spring Data 0-based 변환)
		int safePage = (page < 1) ? 1 : page;
		int safePageSize = (pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

		// 공백만 들어온 필터 문자열은 null로 정규화해 JPQL 조건에서 무시되도록 처리
		String normalizedKeyword = normalizeBlankToNull(keyword);
		String keywordPattern = (normalizedKeyword != null)
				? "%" + normalizedKeyword.toLowerCase(Locale.ROOT) + "%"
				: null;
		String normalizedAlcoholic = normalizeBlankToNull(alcoholic);
		String normalizedCategory = normalizeBlankToNull(category);
		String normalizedGlass = normalizeBlankToNull(glass);

		// 난이도 문자열 -> 유효 재료 개수 범위(minIngredients, maxIngredients) 매핑
		Integer minIngredients = null;
		Integer maxIngredients = null;
		String normalizedDifficulty = normalizeBlankToNull(difficulty);
		if ("입문".equals(normalizedDifficulty)) {
			maxIngredients = 3;
		} else if ("중급".equals(normalizedDifficulty)) {
			minIngredients = 4;
			maxIngredients = 5;
		} else if ("전문가".equals(normalizedDifficulty)) {
			minIngredients = 6;
		}

		// 허용된 화이트리스트 정렬 키만 Spring Data Sort 객체로 안전하게 변환
		Sort sortSpec = resolveSort(sort);
		Pageable pageable = PageRequest.of(safePage - 1, safePageSize, sortSpec);

		Page<Cocktail> resultPage = cocktailRepository.searchCocktails(
				keywordPattern,
				normalizedAlcoholic,
				normalizedCategory,
				normalizedGlass,
				minIngredients,
				maxIngredients,
				pageable
		);

		List<CocktailDTO> content = new ArrayList<>();
		for (Cocktail entity : resultPage.getContent()) {
			content.add(toSummaryDTO(entity));
		}

		return new CocktailPageResponseDTO(
				content,
				safePage,
				safePageSize,
				resultPage.getTotalElements(),
				resultPage.getTotalPages(),
				resultPage.hasPrevious(),
				resultPage.hasNext()
		);
	}

	/**
	 * 칵테일 단건 상세 정보(정규화된 재료·계량 목록 포함)를 조회합니다.
	 *
	 * @param cocktailId 칵테일 고유 ID
	 * @return 상세 CocktailDTO (존재하지 않으면 null)
	 */
	public CocktailDTO getCocktailDetail(String cocktailId) {
		String normalizedId = normalizeBlankToNull(cocktailId);
		if (normalizedId == null) {
			return null;
		}
		return cocktailRepository.findDetailById(normalizedId)
				.map(this::toDetailDTO)
				.orElse(null);
	}

	/**
	 * DB에 저장된 칵테일 중 무작위 1건을 추천합니다.
	 *
	 * @return 랜덤 칵테일 DTO (DB가 비어 있으면 null)
	 */
	public CocktailDTO getRandomCocktail() {
		return cocktailRepository.findRandomCocktail()
				.map(this::toSummaryDTO)
				.orElse(null);
	}

	/**
	 * 검색 화면 드롭다운을 채우기 위한 동적 필터 옵션(카테고리, 알코올 구분, 글라스)을 반환합니다.
	 */
	public Map<String, List<String>> getFilterOptions() {
		Map<String, List<String>> options = new LinkedHashMap<>();
		options.put("categories", cocktailRepository.findDistinctCategories());
		options.put("alcoholicTypes", cocktailRepository.findDistinctAlcoholicTypes());
		options.put("glasses", cocktailRepository.findDistinctGlasses());
		return options;
	}

	/**
	 * 메인 대시보드 화면에 표시할 DB 구축 현황 통계와 대표 칵테일 6선을 반환합니다.
	 */
	public Map<String, Object> getHomeSummary() {
		List<Cocktail> featuredEntities = cocktailRepository.findAllByOrderByIngredientCountAscNameAsc(
				PageRequest.of(0, FEATURED_COCKTAIL_LIMIT)
		);

		List<CocktailDTO> featuredCocktails = new ArrayList<>();
		for (Cocktail entity : featuredEntities) {
			featuredCocktails.add(toSummaryDTO(entity));
		}

		Map<String, Object> summary = new LinkedHashMap<>();
		summary.put("totalCocktails", cocktailRepository.count());
		summary.put("totalIngredients", ingredientRepository.count());
		summary.put("totalCategories", cocktailRepository.countDistinctCategories());
		summary.put("featuredCocktails", featuredCocktails);
		return summary;
	}

	/**
	 * 목록·대시보드·랜덤 추천용 요약 DTO 변환 헬퍼입니다.
	 * LAZY 연관 컬렉션(cocktailIngredients)에 접근하지 않으므로 불필요한 추가 SELECT를 발생시키지 않습니다.
	 */
	private CocktailDTO toSummaryDTO(Cocktail entity) {
		CocktailDTO dto = new CocktailDTO();
		dto.setCocktailId(entity.getCocktailId());
		dto.setName(entity.getName());
		dto.setCategory(entity.getCategory());
		dto.setAlcoholic(entity.getAlcoholic());
		dto.setGlass(entity.getGlass());
		dto.setInstructions(entity.getInstructions());
		dto.setThumbUrl(entity.getThumbUrl());
		dto.setIngredientCount(entity.getIngredientCount());
		return dto;
	}

	/**
	 * 상세 조회용 DTO 변환 헬퍼입니다.
	 * {@code findDetailById}의 LEFT JOIN FETCH로 이미 로딩된 재료 목록을 {@link IngredientDTO}로 변환해 담습니다.
	 */
	private CocktailDTO toDetailDTO(Cocktail entity) {
		CocktailDTO dto = toSummaryDTO(entity);

		List<CocktailIngredient> mappings = new ArrayList<>(entity.getCocktailIngredients());
		// DB에 저장된 원래 레시피 순서대로 표시되도록 매핑 PK 오름차순으로 정렬합니다.
		mappings.sort(Comparator.comparing(
				CocktailIngredient::getId,
				Comparator.nullsLast(Comparator.naturalOrder())
		));

		List<IngredientDTO> ingredients = new ArrayList<>();
		for (CocktailIngredient mapping : mappings) {
			Ingredient ingredient = mapping.getIngredient();
			if (ingredient != null) {
				ingredients.add(new IngredientDTO(
						ingredient.getIngredientId(),
						ingredient.getName(),
						mapping.getMeasure() != null ? mapping.getMeasure() : ""
				));
			}
		}

		dto.setIngredients(ingredients);
		return dto;
	}

	/**
	 * 정렬 파라미터를 화이트리스트 방식으로 검증하여 Spring Data Sort 객체로 변환합니다.
	 */
	private Sort resolveSort(String sort) {
		if ("name_desc".equalsIgnoreCase(sort)) {
			return Sort.by(Sort.Direction.DESC, "name");
		}
		if ("easy".equalsIgnoreCase(sort)) {
			return Sort.by(Sort.Direction.ASC, "ingredientCount")
					.and(Sort.by(Sort.Direction.ASC, "name"));
		}
		if ("hard".equalsIgnoreCase(sort)) {
			return Sort.by(Sort.Direction.DESC, "ingredientCount")
					.and(Sort.by(Sort.Direction.ASC, "name"));
		}
		// 기본값("name_asc" 또는 허용되지 않은 값)
		return Sort.by(Sort.Direction.ASC, "name");
	}

	/**
	 * null이거나 공백뿐인 문자열을 null로 변환하고, 값이 있으면 앞뒤 공백을 제거합니다.
	 */
	private String normalizeBlankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}

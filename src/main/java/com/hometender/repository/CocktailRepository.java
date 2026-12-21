package com.hometender.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hometender.entity.Cocktail;

/**
 * 칵테일(Cocktail) 엔티티의 조회·검색·통계를 담당하는 Spring Data JPA Repository입니다.
 */
public interface CocktailRepository extends JpaRepository<Cocktail, String> {

	/**
	 * 다중 조건(검색어, 알코올 여부, 카테고리, 글라스, 난이도별 재료 개수 범위)과
	 * Spring Data {@link Pageable}(페이징 + 동적 정렬)을 결합해 칵테일 목록을 조회합니다.
	 *
	 * <p><b>[Pageable 동작 원리]</b><br>
	 * 파라미터로 {@link Pageable}을 전달하면 Spring Data JPA가 쿼리 뒤에
	 * {@code ORDER BY ... LIMIT ... OFFSET ...}을 자동으로 덧붙이고,
	 * 전체 건수를 구하는 COUNT 쿼리까지 함께 실행해 {@link Page} 객체로 반환합니다.
	 * 재료명 검색은 JOIN 대신 {@code EXISTS} 서브쿼리를 사용하여 결과 행 중복을 막고
	 * 페이징 건수 정합성을 정확히 유지합니다.</p>
	 *
	 * @param keywordPattern 소문자 LIKE 패턴 (예: "%mojito%"), 검색어가 없으면 null
	 * @param alcoholic      알코올 구분 필터 (없으면 null)
	 * @param category       카테고리 필터 (없으면 null)
	 * @param glass          글라스 필터 (없으면 null)
	 * @param minIngredients 최소 재료 개수 (없으면 null)
	 * @param maxIngredients 최대 재료 개수 (없으면 null)
	 * @param pageable       페이지 번호(0-based), 페이지 크기, 정렬 조건
	 * @return 페이징된 Cocktail 엔티티 결과
	 */
	@Query("SELECT c FROM Cocktail c "
			+ "WHERE (:keywordPattern IS NULL "
			+ "       OR LOWER(c.name) LIKE :keywordPattern "
			+ "       OR EXISTS ("
			+ "           SELECT 1 FROM CocktailIngredient ci "
			+ "           WHERE ci.cocktail = c "
			+ "             AND LOWER(ci.ingredient.name) LIKE :keywordPattern"
			+ "       )) "
			+ "  AND (:alcoholic IS NULL OR c.alcoholic = :alcoholic) "
			+ "  AND (:category IS NULL OR c.category = :category) "
			+ "  AND (:glass IS NULL OR c.glass = :glass) "
			+ "  AND (:minIngredients IS NULL OR c.ingredientCount >= :minIngredients) "
			+ "  AND (:maxIngredients IS NULL OR c.ingredientCount <= :maxIngredients)")
	Page<Cocktail> searchCocktails(
			@Param("keywordPattern") String keywordPattern,
			@Param("alcoholic") String alcoholic,
			@Param("category") String category,
			@Param("glass") String glass,
			@Param("minIngredients") Integer minIngredients,
			@Param("maxIngredients") Integer maxIngredients,
			Pageable pageable);

	/**
	 * 칵테일 상세 정보와 연관된 재료 매핑(CocktailIngredient) 및 표준 재료(Ingredient)를
	 * 단일 SQL 쿼리로 한 번에 조회합니다.
	 *
	 * <p><b>[LEFT JOIN FETCH 원리]</b><br>
	 * 연관관계가 {@code FetchType.LAZY}이고 {@code spring.jpa.open-in-view=false}인 환경에서
	 * 일반 {@code findById()}만 호출하면 재료 목록에 접근할 때 추가 쿼리(N+1 문제)가 발생하거나
	 * 영속성 컨텍스트 종료 후 {@code LazyInitializationException}이 발생할 수 있습니다.
	 * {@code LEFT JOIN FETCH}를 사용하면 Cocktail → CocktailIngredient → Ingredient를
	 * 단 한 번의 JOIN 쿼리로 즉시 로딩하며, {@code DISTINCT}로 조인 중복 엔티티를 제거합니다.</p>
	 *
	 * @param cocktailId 조회할 칵테일 ID
	 * @return 재료 정보까지 즉시 로딩된 Cocktail Optional
	 */
	@Query("SELECT DISTINCT c FROM Cocktail c "
			+ "LEFT JOIN FETCH c.cocktailIngredients ci "
			+ "LEFT JOIN FETCH ci.ingredient "
			+ "WHERE c.cocktailId = :cocktailId")
	Optional<Cocktail> findDetailById(@Param("cocktailId") String cocktailId);

	/**
	 * 필터 드롭다운용 고유 카테고리 목록을 오름차순으로 조회합니다. (null 및 빈 문자열 제외)
	 */
	@Query("SELECT DISTINCT c.category FROM Cocktail c "
			+ "WHERE c.category IS NOT NULL AND TRIM(c.category) <> '' "
			+ "ORDER BY c.category ASC")
	List<String> findDistinctCategories();

	/**
	 * 필터 드롭다운용 고유 알코올 구분 목록을 오름차순으로 조회합니다. (null 및 빈 문자열 제외)
	 */
	@Query("SELECT DISTINCT c.alcoholic FROM Cocktail c "
			+ "WHERE c.alcoholic IS NOT NULL AND TRIM(c.alcoholic) <> '' "
			+ "ORDER BY c.alcoholic ASC")
	List<String> findDistinctAlcoholicTypes();

	/**
	 * 필터 드롭다운용 고유 글라스 목록을 오름차순으로 조회합니다. (null 및 빈 문자열 제외)
	 */
	@Query("SELECT DISTINCT c.glass FROM Cocktail c "
			+ "WHERE c.glass IS NOT NULL AND TRIM(c.glass) <> '' "
			+ "ORDER BY c.glass ASC")
	List<String> findDistinctGlasses();

	/**
	 * 대시보드 요약 카드용 고유 카테고리 총 개수를 조회합니다. (null 및 빈 문자열 제외)
	 */
	@Query("SELECT COUNT(DISTINCT c.category) FROM Cocktail c "
			+ "WHERE c.category IS NOT NULL AND TRIM(c.category) <> ''")
	long countDistinctCategories();

	/**
	 * 메인 화면 대표 칵테일 6선 표시를 위해 재료 개수가 적은 순(입문 친화) + 이름 오름차순으로 조회합니다.
	 *
	 * @param pageable 조회할 상위 건수 지정 (예: PageRequest.of(0, 6))
	 * @return 대표 칵테일 엔티티 목록
	 */
	List<Cocktail> findAllByOrderByIngredientCountAscNameAsc(Pageable pageable);

	/**
	 * MySQL의 RAND() 함수를 사용해 전체 칵테일 중 무작위 1건을 조회합니다.
	 *
	 * @return 랜덤 칵테일 Optional (DB가 비어 있으면 Optional.empty())
	 */
	@Query(value = "SELECT * FROM cocktails ORDER BY RAND() LIMIT 1", nativeQuery = true)
	Optional<Cocktail> findRandomCocktail();

	/**
	 * 보유 재료 기반 레시피 매칭 추천을 위해 전체 칵테일과 각 칵테일의 재료 목록을
	 * 단 1회의 {@code LEFT JOIN FETCH} 쿼리로 한꺼번에 로딩합니다.
	 *
	 * <p><b>[JOIN FETCH N+1 방지 원리]</b><br>
	 * 전체 칵테일(수백 건)을 순회하며 보유 재료 매칭률을 계산할 때 일반 {@code findAll()}을 쓰면
	 * 칵테일마다 재료 조회 쿼리가 반복 실행되는 심각한 N+1 병목이 발생합니다.
	 * {@code LEFT JOIN FETCH c.cocktailIngredients ci LEFT JOIN FETCH ci.ingredient}를 사용하면
	 * 단 1번의 쿼리로 모든 칵테일과 연관 재료 그래프를 메모리에 적재해 고속으로 매칭할 수 있습니다.</p>
	 *
	 * @return 재료 정보까지 즉시 로딩된 전체 칵테일 목록
	 */
	@Query("SELECT DISTINCT c FROM Cocktail c "
			+ "LEFT JOIN FETCH c.cocktailIngredients ci "
			+ "LEFT JOIN FETCH ci.ingredient")
	List<Cocktail> findAllWithIngredients();
}

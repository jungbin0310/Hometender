package com.hometender.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.hometender.entity.Ingredient;

/**
 * 표준 재료(Ingredient) 엔티티의 영속성 작업을 처리하는 Spring Data JPA Repository입니다.
 */
public interface IngredientRepository extends JpaRepository<Ingredient, Integer> {

	/**
	 * 대소문자를 구분하지 않고 표준 재료명으로 기존 재료를 조회합니다.
	 *
	 * <p>외부 API에서 "Lime juice"와 "Lime Juice"처럼 표기 대소문자만 다른 재료가 들어와도
	 * 하나의 표준 재료 레코드로 재사용하여 UNIQUE 제약조건 위반과 데이터 중복을 방지합니다.</p>
	 *
	 * @param name 조회할 재료명
	 * @return 일치하는 표준 재료 Optional
	 */
	Optional<Ingredient> findByNameIgnoreCase(String name);

	/**
	 * 전체 표준 재료 목록을 이름 오름차순으로 조회합니다. (보유 재료 등록 드롭다운용)
	 */
	List<Ingredient> findAllByOrderByNameAsc();

	/**
	 * 가장 많은 칵테일 레시피에 등장하는 인기 표준 재료를 사용 빈도 내림차순으로 조회합니다.
	 *
	 * @param pageable 조회할 상위 개수 지정 (예: PageRequest.of(0, 15))
	 * @return 인기 표준 재료 목록
	 */
	@Query("SELECT ci.ingredient FROM CocktailIngredient ci "
			+ "GROUP BY ci.ingredient "
			+ "ORDER BY COUNT(ci) DESC, ci.ingredient.name ASC")
	List<Ingredient> findPopularIngredients(Pageable pageable);
}

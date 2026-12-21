package com.hometender.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hometender.entity.CocktailIngredient;

/**
 * 칵테일-재료 매핑(CocktailIngredient) 엔티티의 영속성 작업을 처리하는 Spring Data JPA Repository입니다.
 */
public interface CocktailIngredientRepository extends JpaRepository<CocktailIngredient, Integer> {

	/**
	 * 특정 칵테일에 연결된 기존 재료 매핑 레코드를 JPQL 벌크 DELETE로 즉시 삭제합니다.
	 *
	 * <p><b>[@Modifying(clearAutomatically = true, flushAutomatically = true) 원리]</b><br>
	 * JPA/Hibernate는 기본적으로 쓰기 지연 저장소에서 SQL을 {@code INSERT -> UPDATE -> DELETE} 순서로
	 * 실행합니다. 따라서 재동기화 시 기존 매핑을 삭제하고 새 매핑을 저장할 때 기본 파생 삭제 메서드를 쓰면
	 * DELETE보다 INSERT가 먼저 DB에 전달되어 {@code uq_cocktail_ingredient(cocktail_id, ingredient_id)}
	 * 유니크 제약조건 충돌이 발생할 수 있습니다.<br>
	 * - {@code flushAutomatically = true}: 벌크 DELETE 쿼리를 실행하기 직전에 영속성 컨텍스트의 미반영 변경분(예: Cocktail UPSERT)을 먼저 DB에 flush하여 정합성을 맞춥니다.<br>
	 * - {@code clearAutomatically = true}: 벌크 DELETE는 영속성 컨텍스트(1차 캐시)를 거치지 않고 DB에 직접 실행되므로, 삭제된 옛 엔티티가 캐시에 남아 충돌하지 않도록 실행 직후 1차 캐시를 깨끗이 비웁니다.</p>
	 *
	 * @param cocktailId 기존 매핑을 모두 삭제할 칵테일 ID
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("DELETE FROM CocktailIngredient ci WHERE ci.cocktail.cocktailId = :cocktailId")
	void deleteByCocktailId(@Param("cocktailId") String cocktailId);
}

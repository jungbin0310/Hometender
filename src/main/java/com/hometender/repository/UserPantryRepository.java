package com.hometender.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hometender.entity.UserPantry;

/**
 * 사용자 보유 재료(UserPantry)의 조회·중복 확인·본인 소유 검증 삭제를 담당하는 Repository입니다.
 */
public interface UserPantryRepository extends JpaRepository<UserPantry, Integer> {

	/**
	 * 특정 사용자의 보유 재료 목록을 표준 재료(Ingredient)와 함께 단일 쿼리로 조회합니다.
	 *
	 * <p><b>[JOIN FETCH N+1 방지 원리]</b><br>
	 * {@code UserPantry.ingredient}는 {@code FetchType.LAZY}로 설정되어 있어 일반 조회 후
	 * 각 항목의 재료명({@code up.getIngredient().getName()})에 접근하면 보유 재료 개수(N)만큼
	 * 추가 SELECT 쿼리가 발생하는 N+1 문제(또는 {@code open-in-view=false} 시 LazyInitializationException)가
	 * 생깁니다. {@code JOIN FETCH up.ingredient}를 사용하면 1회의 JOIN 쿼리로 즉시 로딩합니다.</p>
	 *
	 * @param userId 조회할 회원 PK
	 * @return 최근 등록순 + 재료명 오름차순으로 정렬된 보유 재료 목록
	 */
	@Query("SELECT up FROM UserPantry up "
			+ "JOIN FETCH up.ingredient i "
			+ "WHERE up.user.userId = :userId "
			+ "ORDER BY up.addedAt DESC, i.name ASC")
	List<UserPantry> findByUserIdWithIngredient(@Param("userId") Integer userId);

	/**
	 * 특정 사용자가 보유 중인 표준 재료 ID(ingredientId)의 고유 집합을 조회합니다.
	 *
	 * <p><b>[SELECT DISTINCT 매칭률 왜곡 방지 원리]</b><br>
	 * {@code user_pantry} 테이블은 {@code (user_id, ingredient_id, brand)} 복합 유니크이므로,
	 * 한 사용자가 동일한 재료(예: Gin)를 제조사별(Tanqueray, Bombay Sapphire)로 2건 이상 등록할 수 있습니다.
	 * {@code SELECT DISTINCT}로 표준 재료 ID를 중복 제거한 {@link Set}으로 추출해야
	 * 같은 재료가 여러 번 카운트되어 칵테일 매칭률이 100%를 넘거나 왜곡되는 문제를 원천 방지할 수 있습니다.</p>
	 *
	 * @param userId 조회할 회원 PK
	 * @return 중복이 제거된 보유 표준 재료 PK 집합
	 */
	@Query("SELECT DISTINCT up.ingredient.ingredientId FROM UserPantry up WHERE up.user.userId = :userId")
	Set<Integer> findDistinctIngredientIdsByUserId(@Param("userId") Integer userId);

	/**
	 * 동일 사용자가 같은 표준 재료와 같은 제조사(brand) 조합을 이미 등록했는지 확인합니다.
	 */
	boolean existsByUserUserIdAndIngredientIngredientIdAndBrand(
			Integer userId,
			Integer ingredientId,
			String brand);

	/**
	 * 삭제 요청 시 해당 팬트리 항목이 실제 로그인한 사용자 본인의 소유인지 함께 검증하여 조회합니다.
	 *
	 * <p><b>[본인 소유 삭제 검증 (IDOR 방지)]</b><br>
	 * {@code pantryId}만으로 바로 삭제하면 악의적인 사용자가 다른 사람의 {@code pantryId}를 추측해
	 * 삭제하는 수평 권한 상승(IDOR) 취약점이 발생합니다. 반드시 세션의 {@code userId}를 WHERE 조건에
	 * 함께 묶어 본인 소유 레코드만 조회·삭제되도록 보장합니다.</p>
	 *
	 * @param pantryId 삭제 대상 팬트리 PK
	 * @param userId   현재 로그인한 회원 PK
	 * @return 본인 소유 항목이면 Optional 반환, 없거나 타인 소유면 Optional.empty()
	 */
	Optional<UserPantry> findByPantryIdAndUserUserId(Integer pantryId, Integer userId);
}

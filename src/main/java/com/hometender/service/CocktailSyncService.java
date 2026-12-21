package com.hometender.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.hometender.api.CocktailApiClient;
import com.hometender.dto.CocktailDTO;
import com.hometender.dto.IngredientDTO;
import com.hometender.entity.Cocktail;
import com.hometender.entity.CocktailIngredient;
import com.hometender.entity.Ingredient;
import com.hometender.repository.CocktailIngredientRepository;
import com.hometender.repository.CocktailRepository;
import com.hometender.repository.IngredientRepository;

/**
 * TheCocktailDB 외부 API에서 조회한 칵테일 데이터를
 * 정규화된 JPA 엔티티(Cocktail, Ingredient, CocktailIngredient)로 MySQL에 적재·동기화하는 서비스입니다.
 */
@Service
public class CocktailSyncService {

	private final CocktailApiClient cocktailApiClient;
	private final CocktailRepository cocktailRepository;
	private final IngredientRepository ingredientRepository;
	private final CocktailIngredientRepository cocktailIngredientRepository;
	private final TransactionTemplate transactionTemplate;

	/**
	 * 생성자 주입으로 API 클라이언트, 3개 JPA Repository, 그리고 건별 트랜잭션 처리를 위한
	 * Spring 자동 구성 TransactionTemplate을 주입받습니다.
	 */
	public CocktailSyncService(
			CocktailApiClient cocktailApiClient,
			CocktailRepository cocktailRepository,
			IngredientRepository ingredientRepository,
			CocktailIngredientRepository cocktailIngredientRepository,
			TransactionTemplate transactionTemplate) {
		this.cocktailApiClient = cocktailApiClient;
		this.cocktailRepository = cocktailRepository;
		this.ingredientRepository = ingredientRepository;
		this.cocktailIngredientRepository = cocktailIngredientRepository;
		this.transactionTemplate = transactionTemplate;
	}

	/**
	 * 단일 칵테일 DTO와 그 재료 목록을 하나의 트랜잭션 안에서 정규화하여 DB에 UPSERT합니다.
	 *
	 * <p><b>[@Transactional 동작 원리]</b><br>
	 * Step A(칵테일 저장) -> Step B(기존 재료 매핑 삭제) -> Step C(표준 재료 및 새 매핑 저장)가
	 * 모두 하나의 원자적 작업(All-or-Nothing)으로 묶입니다. 중간에 예외가 발생하면
	 * 해당 칵테일의 모든 변경 사항이 자동으로 롤백되어 부분 저장(데이터 깨짐)을 방지합니다.</p>
	 *
	 * @param dto 외부 API에서 파싱된 칵테일 DTO
	 * @return 저장 성공 시 true, 필수값(cocktailId, name) 누락으로 건너뛰면 false
	 */
	@Transactional
	public boolean saveCocktailWithIngredients(CocktailDTO dto) {
		if (dto == null
				|| dto.getCocktailId() == null || dto.getCocktailId().trim().isEmpty()
				|| dto.getName() == null || dto.getName().trim().isEmpty()) {
			return false;
		}

		String cocktailId = dto.getCocktailId().trim();
		String name = dto.getName().trim();
		int initialIngredientCount = (dto.getIngredients() != null) ? dto.getIngredients().size() : 0;

		// ------------------------------------------------------------------
		// Step A: Cocktail UPSERT
		// 기존 레시피가 있으면 updateFrom()으로 갱신, 없으면 신규 Cocktail 생성 후 즉시 flush합니다.
		// ------------------------------------------------------------------
		Cocktail cocktail = cocktailRepository.findById(cocktailId)
				.map(existing -> {
					existing.updateFrom(
							name,
							dto.getCategory(),
							dto.getAlcoholic(),
							dto.getGlass(),
							dto.getInstructions(),
							dto.getThumbUrl(),
							initialIngredientCount
					);
					return existing;
				})
				.orElseGet(() -> new Cocktail(
						cocktailId,
						name,
						dto.getCategory(),
						dto.getAlcoholic(),
						dto.getGlass(),
						dto.getInstructions(),
						dto.getThumbUrl(),
						initialIngredientCount
				));
		cocktailRepository.saveAndFlush(cocktail);

		// ------------------------------------------------------------------
		// Step B: 기존 재료 매핑 즉시 벌크 삭제
		// deleteByCocktailId()는 @Modifying(clearAutomatically = true, flushAutomatically = true)가
		// 선언되어 있어, 위 Step A 변경분을 먼저 flush한 뒤 DB에서 매핑을 즉시 삭제하고 1차 캐시를 비웁니다.
		// 이로써 재동기화 시 Hibernate의 INSERT-before-DELETE 유니크 충돌을 원천 차단합니다.
		// ------------------------------------------------------------------
		cocktailIngredientRepository.deleteByCocktailId(cocktailId);

		// clearAutomatically = true로 1차 캐시가 초기화되어 위 cocktail 객체는 준영속 상태가 되므로,
		// 매핑 저장 및 마지막 ingredientCount 변경 감지(Dirty Checking)를 위해 영속 상태로 다시 조회합니다.
		Cocktail managedCocktail = cocktailRepository.findById(cocktailId)
				.orElseThrow(() -> new IllegalStateException("저장된 칵테일을 찾을 수 없습니다: " + cocktailId));

		// ------------------------------------------------------------------
		// Step C: 표준 재료(Ingredient) 등록/재사용 및 칵테일-재료 매핑 저장
		// ------------------------------------------------------------------
		Set<Integer> addedIds = new HashSet<>();
		if (dto.getIngredients() != null) {
			for (IngredientDTO ingredientDto : dto.getIngredients()) {
				if (ingredientDto == null || ingredientDto.getIngredientName() == null) {
					continue;
				}
				String ingredientName = ingredientDto.getIngredientName().trim();
				if (ingredientName.isEmpty()) {
					continue;
				}

				// 대소문자 구분 없이 표준 재료를 찾고, 없으면 신규 등록 후 즉시 flush하여 PK를 확보합니다.
				Ingredient ingredient = ingredientRepository.findByNameIgnoreCase(ingredientName)
						.orElseGet(() -> ingredientRepository.saveAndFlush(new Ingredient(ingredientName)));

				// 한 칵테일 내에 동일 ingredientId가 중복 삽입되어 uq_cocktail_ingredient 위반이 나지 않도록 방지합니다.
				if (addedIds.add(ingredient.getIngredientId())) {
					String measure = (ingredientDto.getMeasure() != null)
							? ingredientDto.getMeasure().trim()
							: "";
					CocktailIngredient mapping = new CocktailIngredient(managedCocktail, ingredient, measure);
					cocktailIngredientRepository.save(mapping);
				}
			}
		}

		// 실제 저장된 고유 재료 개수로 ingredientCount 정합성을 최종 반영합니다.
		managedCocktail.setIngredientCount(addedIds.size());

		return true;
	}

	/**
	 * 특정 알파벳으로 시작하는 칵테일 목록을 외부 API에서 조회한 뒤 건별 트랜잭션으로 DB에 동기화합니다.
	 *
	 * <p>외부 HTTP 통신은 트랜잭션 밖에서 수행하여 DB 커넥션 점유 시간을 최소화하고,
	 * 같은 클래스 내부 메서드 호출 시 Spring @Transactional 프록시가 우회되는(Self-Invocation) 문제를
	 * 방지하기 위해 {@link TransactionTemplate}으로 칵테일 건별 트랜잭션을 명시적으로 열어 저장합니다.</p>
	 *
	 * @param letter 동기화할 알파벳 문자
	 * @return 정상 저장된 칵테일 건수
	 */
	public int syncByFirstLetter(char letter) {
		List<CocktailDTO> cocktails = cocktailApiClient.fetchByFirstLetter(letter);
		return saveCocktailsPerTransaction(cocktails);
	}

	/**
	 * 알파벳 'a'부터 'z'까지 전체 칵테일을 외부 API에서 수집한 뒤 건별 트랜잭션으로 DB에 동기화합니다.
	 *
	 * @return 정상 저장된 전체 칵테일 건수
	 */
	public int syncAllAlphabetCocktails() {
		List<CocktailDTO> cocktails = cocktailApiClient.fetchAllAlphabetCocktails();
		return saveCocktailsPerTransaction(cocktails);
	}

	/**
	 * 현재 DB에 적재된 전체 칵테일 레시피 건수를 반환합니다.
	 */
	@Transactional(readOnly = true)
	public long getTotalCocktailCount() {
		return cocktailRepository.count();
	}

	/**
	 * 현재 DB에 적재된 전체 표준 재료 건수를 반환합니다.
	 */
	@Transactional(readOnly = true)
	public long getTotalIngredientCount() {
		return ingredientRepository.count();
	}

	/**
	 * 수집된 칵테일 목록을 1건씩 독립된 트랜잭션으로 저장하고 성공 건수를 집계합니다.
	 */
	private int saveCocktailsPerTransaction(List<CocktailDTO> cocktails) {
		if (cocktails == null || cocktails.isEmpty()) {
			return 0;
		}

		int savedCount = 0;
		for (CocktailDTO dto : cocktails) {
			Boolean saved = transactionTemplate.execute(status -> saveCocktailWithIngredients(dto));
			if (Boolean.TRUE.equals(saved)) {
				savedCount++;
			}
		}
		return savedCount;
	}
}

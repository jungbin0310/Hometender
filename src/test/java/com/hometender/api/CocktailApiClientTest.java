package com.hometender.api;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.hometender.dto.CocktailDTO;
import com.hometender.dto.IngredientDTO;

// Spring Boot 4.x 내장 Jackson 3 ObjectMapper 사용
import tools.jackson.databind.ObjectMapper;

/**
 * CocktailApiClient의 외부 API 연동 및 JSON 정규화 파싱 동작을 검증하는 순수 JUnit 5 단위 테스트입니다.
 *
 * <p>Spring 컨텍스트나 DB를 기동하지 않고 {@code new CocktailApiClient(new ObjectMapper())}로
 * 직접 인스턴스를 생성해 빠르게 테스트합니다.</p>
 */
class CocktailApiClientTest {

	private CocktailApiClient cocktailApiClient;

	@BeforeEach
	void setUp() {
		// DB 및 Spring 컨테이너 없이 Jackson 3 ObjectMapper를 직접 주입해 클라이언트를 생성합니다.
		cocktailApiClient = new CocktailApiClient(new ObjectMapper());
	}

	@Test
	@DisplayName("알파벳 'm'으로 조회 시 칵테일 목록이 비어 있지 않고 재료가 정규화되어 파싱된다")
	void fetchByFirstLetter_m_returnsNormalizedCocktails() {
		// when: 'm'으로 시작하는 칵테일 목록 조회
		List<CocktailDTO> cocktails = cocktailApiClient.fetchByFirstLetter('m');

		// then: 결과 리스트가 null이 아니고 1건 이상 조회되어야 함
		Assertions.assertNotNull(cocktails, "조회 결과 리스트는 null이 아니어야 합니다.");
		Assertions.assertFalse(cocktails.isEmpty(), "알파벳 'm' 조회 결과는 비어 있지 않아야 합니다.");

		// 첫 번째 칵테일의 상세 정보 및 정규화된 재료 목록 출력
		CocktailDTO firstCocktail = cocktails.get(0);
		Assertions.assertNotNull(firstCocktail.getName(), "칵테일 이름은 null이 아니어야 합니다.");
		Assertions.assertEquals(
				firstCocktail.getIngredients().size(),
				firstCocktail.getIngredientCount(),
				"ingredientCount는 정규화된 ingredients 리스트 크기와 일치해야 합니다."
		);

		System.out.println("========== [테스트 1] 알파벳 'm' 조회 결과 ==========");
		System.out.println("총 조회 건수: " + cocktails.size() + "건");
		printCocktailSummary(firstCocktail);
	}

	@Test
	@DisplayName("랜덤 칵테일 조회 시 null이 아닌 칵테일 DTO를 반환한다")
	void fetchRandomCocktail_returnsNonNullCocktail() {
		// when: 랜덤 칵테일 1건 조회
		CocktailDTO randomCocktail = cocktailApiClient.fetchRandomCocktail();

		// then: 결과가 null이 아니어야 함
		Assertions.assertNotNull(randomCocktail, "랜덤 칵테일 결과는 null이 아니어야 합니다.");
		Assertions.assertFalse(randomCocktail.getName().isEmpty(), "랜덤 칵테일 이름은 비어 있지 않아야 합니다.");

		System.out.println("========== [테스트 2] 랜덤 칵테일 조회 결과 ==========");
		printCocktailSummary(randomCocktail);
	}

	@Test
	@DisplayName("결과가 없는 알파벳 'u' 조회 시 예외 없이 빈 리스트(0건)를 반환한다")
	void fetchByFirstLetter_u_returnsEmptyListWithoutException() {
		// when: API가 {"drinks": null}을 반환하는 알파벳 'u' 조회
		List<CocktailDTO> cocktails = Assertions.assertDoesNotThrow(
				() -> cocktailApiClient.fetchByFirstLetter('u'),
				"결과가 없는 알파벳 조회 시 예외가 발생하지 않아야 합니다."
		);

		// then: null이 아닌 빈 리스트(0건) 반환 검증
		Assertions.assertNotNull(cocktails, "빈 결과도 null 대신 빈 리스트로 반환되어야 합니다.");
		Assertions.assertTrue(cocktails.isEmpty(), "알파벳 'u' 조회 결과는 비어 있어야 합니다.");
		Assertions.assertEquals(0, cocktails.size(), "조회 건수는 0건이어야 합니다.");

		System.out.println("========== [테스트 3] 알파벳 'u' 조회 결과 ==========");
		System.out.println("조회 건수: " + cocktails.size() + "건 (예외 없이 빈 리스트 반환 확인)");
	}

	/**
	 * 테스트 실행 시 파싱된 칵테일 정보, 계산된 난이도, 정규화된 재료 목록을 콘솔에 출력합니다.
	 *
	 * @param cocktail 출력할 CocktailDTO
	 */
	private void printCocktailSummary(CocktailDTO cocktail) {
		System.out.println("ID       : " + cocktail.getCocktailId());
		System.out.println("이름     : " + cocktail.getName());
		System.out.println("카테고리 : " + cocktail.getCategory());
		System.out.println("알코올   : " + cocktail.getAlcoholic());
		System.out.println("글라스   : " + cocktail.getGlass());
		System.out.println("난이도   : " + cocktail.getDifficulty() + " (유효 재료 " + cocktail.getIngredientCount() + "개)");
		System.out.println("썸네일   : " + cocktail.getThumbUrl());
		System.out.println("정규화된 재료 목록:");
		for (int i = 0; i < cocktail.getIngredients().size(); i++) {
			IngredientDTO ingredient = cocktail.getIngredients().get(i);
			System.out.printf("  %d. %s (%s)%n",
					i + 1,
					ingredient.getIngredientName(),
					ingredient.getMeasure().isEmpty() ? "계량 정보 없음" : ingredient.getMeasure());
		}
	}
}

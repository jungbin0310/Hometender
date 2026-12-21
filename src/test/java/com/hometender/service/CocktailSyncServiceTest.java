package com.hometender.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * CocktailSyncService의 외부 API 데이터 정규화 적재 및 재동기화 멱등성을 검증하는 Spring Boot 통합 테스트입니다.
 *
 * <p>※ 주의: 테스트 메서드에 {@code @Transactional}을 붙이지 않았습니다.
 * Spring Test에서 {@code @Transactional}을 붙이면 테스트 종료 시 자동 롤백되므로,
 * 실제 MySQL DB에 테이블 생성과 데이터 커밋 결과를 남겨 Workbench에서 직접 확인할 수 있도록
 * 서비스의 건별 트랜잭션 커밋을 그대로 유지합니다.</p>
 */
@SpringBootTest
class CocktailSyncServiceTest {

	@Autowired
	private CocktailSyncService cocktailSyncService;

	@Test
	@DisplayName("알파벳 'm' 1차 동기화 후 2차 연속 동기화 시 예외 없이 멱등성이 보장된다")
	void syncByFirstLetter_m_twice_isIdempotent() {
		// 1. 알파벳 'm' 1차 동기화 실행 및 저장 건수 검증
		int firstSavedCount = cocktailSyncService.syncByFirstLetter('m');
		Assertions.assertTrue(firstSavedCount > 0, "1차 동기화 저장 건수는 0보다 커야 합니다.");

		// 2. 1차 동기화 직후 DB 칵테일 수 및 표준 재료 수 기록
		long firstCocktailCount = cocktailSyncService.getTotalCocktailCount();
		long firstIngredientCount = cocktailSyncService.getTotalIngredientCount();
		Assertions.assertTrue(firstCocktailCount > 0, "DB에 저장된 칵테일 수는 0보다 커야 합니다.");
		Assertions.assertTrue(firstIngredientCount > 0, "DB에 저장된 표준 재료 수는 0보다 커야 합니다.");

		// 3. 알파벳 'm' 2차 연속 동기화 실행 (예외 없이 통과 및 중복 증가 없음 검증)
		int secondSavedCount = Assertions.assertDoesNotThrow(
				() -> cocktailSyncService.syncByFirstLetter('m'),
				"2차 연속 동기화 시 유니크 제약조건 충돌 등 예외가 발생하지 않아야 합니다."
		);
		Assertions.assertEquals(firstSavedCount, secondSavedCount, "1차와 2차 동기화 처리 건수가 동일해야 합니다.");

		long secondCocktailCount = cocktailSyncService.getTotalCocktailCount();
		long secondIngredientCount = cocktailSyncService.getTotalIngredientCount();

		// 멱등성 검증: 동일한 알파벳을 재동기화해도 총 칵테일 수와 표준 재료 수가 중복 증가하지 않아야 함
		Assertions.assertEquals(
				firstCocktailCount,
				secondCocktailCount,
				"재동기화 후에도 DB 총 칵테일 수는 동일해야 합니다 (멱등성 검증)."
		);
		Assertions.assertEquals(
				firstIngredientCount,
				secondIngredientCount,
				"재동기화 후에도 DB 표준 재료 수는 동일해야 합니다 (중복 방지 검증)."
		);

		// 4. 최종 적재 결과 콘솔 출력
		System.out.println("========== [Phase 2 통합 테스트] 'm' 연속 동기화 멱등성 검증 완료 ==========");
		System.out.println("1차 동기화 처리 건수 : " + firstSavedCount + "건");
		System.out.println("2차 동기화 처리 건수 : " + secondSavedCount + "건");
		System.out.println("최종 DB 총 칵테일 수 : " + secondCocktailCount + "건");
		System.out.println("최종 DB 표준 재료 수 : " + secondIngredientCount + "건");
	}
}

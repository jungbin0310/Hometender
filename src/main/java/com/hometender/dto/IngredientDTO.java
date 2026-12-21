package com.hometender.dto;

/**
 * 칵테일을 구성하는 개별 재료와 계량(용량) 정보를 담는 DTO 클래스입니다.
 *
 * <p>TheCocktailDB API의 비정규화된 필드(strIngredient1~15, strMeasure1~15)를
 * 정규화된 객체 리스트로 변환할 때 각 원소로 사용됩니다.</p>
 */
public class IngredientDTO {

	/** DB 표준 재료 테이블의 PK (외부 API 파싱 직후에는 매핑 전이므로 null) */
	private Integer ingredientId;

	/** 재료명 (예: "Tequila", "Lime juice") */
	private String ingredientName;

	/** 계량/용량 정보 (예: "1 1/2 oz", 값이 없으면 빈 문자열 "") */
	private String measure;

	/** 로그인한 사용자의 해당 재료 보유 여부 (상세·추천 화면 표시용, 기본값 false) */
	private boolean owned;

	/**
	 * 기본 생성자 (Jackson 역직렬화 및 일반 객체 생성용)
	 */
	public IngredientDTO() {
	}

	/**
	 * 외부 API 파싱 시 사용하는 생성자입니다.
	 * 아직 DB 표준 재료 PK가 매핑되지 않았으므로 ingredientId는 null로 초기화됩니다.
	 *
	 * @param ingredientName 정규화된 재료명
	 * @param measure        재료 계량 정보
	 */
	public IngredientDTO(String ingredientName, String measure) {
		this(null, ingredientName, measure);
	}

	/**
	 * 모든 필드를 초기화하는 전체 생성자입니다.
	 *
	 * @param ingredientId   DB 표준 재료 PK
	 * @param ingredientName 재료명
	 * @param measure        계량 정보
	 */
	public IngredientDTO(Integer ingredientId, String ingredientName, String measure) {
		this.ingredientId = ingredientId;
		this.ingredientName = ingredientName;
		this.measure = measure;
	}

	public Integer getIngredientId() {
		return ingredientId;
	}

	public void setIngredientId(Integer ingredientId) {
		this.ingredientId = ingredientId;
	}

	public String getIngredientName() {
		return ingredientName;
	}

	public void setIngredientName(String ingredientName) {
		this.ingredientName = ingredientName;
	}

	public String getMeasure() {
		return measure;
	}

	public void setMeasure(String measure) {
		this.measure = measure;
	}

	public boolean isOwned() {
		return owned;
	}

	public void setOwned(boolean owned) {
		this.owned = owned;
	}

	@Override
	public String toString() {
		return "IngredientDTO{"
				+ "ingredientId=" + ingredientId
				+ ", ingredientName='" + ingredientName + '\''
				+ ", measure='" + measure + '\''
				+ ", owned=" + owned
				+ '}';
	}
}

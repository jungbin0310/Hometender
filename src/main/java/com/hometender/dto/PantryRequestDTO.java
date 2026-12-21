package com.hometender.dto;

/**
 * 보유 중 재료(마이바/팬트리) 추가 API 요청 본문(JSON)을 바인딩하는 DTO입니다.
 */
public class PantryRequestDTO {

	/** 등록할 표준 재료 PK */
	private Integer ingredientId;

	/** 동일 재료명의 제조사/제품명 (선택 입력, 예: "Absolut", "Bombay Sapphire") */
	private String brand;

	/**
	 * 기본 생성자 (Jackson 역직렬화용)
	 */
	public PantryRequestDTO() {
	}

	public PantryRequestDTO(Integer ingredientId, String brand) {
		this.ingredientId = ingredientId;
		this.brand = brand;
	}

	public Integer getIngredientId() {
		return ingredientId;
	}

	public void setIngredientId(Integer ingredientId) {
		this.ingredientId = ingredientId;
	}

	public String getBrand() {
		return brand;
	}

	public void setBrand(String brand) {
		this.brand = brand;
	}
}

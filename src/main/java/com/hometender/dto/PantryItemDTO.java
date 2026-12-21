package com.hometender.dto;

import java.time.LocalDateTime;

import com.hometender.entity.Ingredient;
import com.hometender.entity.UserPantry;

/**
 * 사용자의 보유 재료(UserPantry) 1건을 화면에 안전하게 전달하기 위한 응답 DTO입니다.
 */
public class PantryItemDTO {

	/** 팬트리 항목 고유 번호 */
	private Integer pantryId;

	/** 표준 재료 PK */
	private Integer ingredientId;

	/** 표준 재료명 */
	private String ingredientName;

	/** 제조사/제품명 (미입력 시 빈 문자열 "") */
	private String brand;

	/** 팬트리 등록 일시 */
	private LocalDateTime addedAt;

	/**
	 * 기본 생성자
	 */
	public PantryItemDTO() {
	}

	/**
	 * 전체 필드 생성자
	 */
	public PantryItemDTO(
			Integer pantryId,
			Integer ingredientId,
			String ingredientName,
			String brand,
			LocalDateTime addedAt) {
		this.pantryId = pantryId;
		this.ingredientId = ingredientId;
		this.ingredientName = ingredientName;
		this.brand = (brand != null) ? brand : "";
		this.addedAt = addedAt;
	}

	/**
	 * JPA {@link UserPantry} 엔티티를 안전한 {@link PantryItemDTO}로 변환합니다.
	 *
	 * @param entity 변환할 UserPantry 엔티티 (ingredient가 로딩된 상태)
	 * @return 변환된 PantryItemDTO
	 */
	public static PantryItemDTO from(UserPantry entity) {
		if (entity == null) {
			return null;
		}
		Ingredient ingredient = entity.getIngredient();
		Integer ingId = (ingredient != null) ? ingredient.getIngredientId() : null;
		String ingName = (ingredient != null) ? ingredient.getName() : "";

		return new PantryItemDTO(
				entity.getPantryId(),
				ingId,
				ingName,
				entity.getBrand(),
				entity.getAddedAt()
		);
	}

	public Integer getPantryId() {
		return pantryId;
	}

	public void setPantryId(Integer pantryId) {
		this.pantryId = pantryId;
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

	public String getBrand() {
		return brand;
	}

	public void setBrand(String brand) {
		this.brand = brand;
	}

	public LocalDateTime getAddedAt() {
		return addedAt;
	}

	public void setAddedAt(LocalDateTime addedAt) {
		this.addedAt = addedAt;
	}
}

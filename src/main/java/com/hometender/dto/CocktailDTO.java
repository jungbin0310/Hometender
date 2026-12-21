package com.hometender.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * TheCocktailDB API에서 조회한 칵테일 한 건의 정보를 정규화하여 담는 DTO 클래스입니다.
 */
public class CocktailDTO {

	/** 외부 API 칵테일 고유 ID (JSON: idDrink) */
	private String cocktailId;

	/** 칵테일 이름 (JSON: strDrink) */
	private String name;

	/** 카테고리 (JSON: strCategory, 예: "Ordinary Drink", "Cocktail") */
	private String category;

	/** 알코올 여부 (JSON: strAlcoholic, 예: "Alcoholic", "Non alcoholic") */
	private String alcoholic;

	/** 서빙 글라스 종류 (JSON: strGlass, 예: "Cocktail glass") */
	private String glass;

	/** 제조 방법 설명 (JSON: strInstructions) */
	private String instructions;

	/** 썸네일 이미지 URL (JSON: strDrinkThumb) */
	private String thumbUrl;

	/** 정규화된 유효 재료 개수 */
	private int ingredientCount;

	/** 정규화된 재료 목록 (기본값: 빈 ArrayList) */
	private List<IngredientDTO> ingredients = new ArrayList<>();

	/**
	 * 기본 생성자
	 */
	public CocktailDTO() {
	}

	/**
	 * 유효 재료 개수(ingredientCount)를 기준으로 제조 난이도를 계산하여 반환합니다.
	 *
	 * <p>JavaBeans Getter 네이밍 규칙(getDifficulty)을 따르므로,
	 * Jackson이 이 DTO를 JSON으로 직렬화할 때 {@code "difficulty"} 필드가 자동으로 포함됩니다.</p>
	 *
	 * @return "입문" (3개 이하), "중급" (4~5개), "전문가" (6개 이상)
	 */
	public String getDifficulty() {
		if (ingredientCount <= 3) {
			return "입문";
		} else if (ingredientCount <= 5) {
			return "중급";
		} else {
			return "전문가";
		}
	}

	public String getCocktailId() {
		return cocktailId;
	}

	public void setCocktailId(String cocktailId) {
		this.cocktailId = cocktailId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getAlcoholic() {
		return alcoholic;
	}

	public void setAlcoholic(String alcoholic) {
		this.alcoholic = alcoholic;
	}

	public String getGlass() {
		return glass;
	}

	public void setGlass(String glass) {
		this.glass = glass;
	}

	public String getInstructions() {
		return instructions;
	}

	public void setInstructions(String instructions) {
		this.instructions = instructions;
	}

	public String getThumbUrl() {
		return thumbUrl;
	}

	public void setThumbUrl(String thumbUrl) {
		this.thumbUrl = thumbUrl;
	}

	public int getIngredientCount() {
		return ingredientCount;
	}

	public void setIngredientCount(int ingredientCount) {
		this.ingredientCount = ingredientCount;
	}

	public List<IngredientDTO> getIngredients() {
		return ingredients;
	}

	public void setIngredients(List<IngredientDTO> ingredients) {
		// null이 전달되더라도 항상 안전한 빈 리스트를 유지합니다.
		this.ingredients = (ingredients != null) ? ingredients : new ArrayList<>();
	}

	@Override
	public String toString() {
		return "CocktailDTO{"
				+ "cocktailId='" + cocktailId + '\''
				+ ", name='" + name + '\''
				+ ", category='" + category + '\''
				+ ", alcoholic='" + alcoholic + '\''
				+ ", glass='" + glass + '\''
				+ ", difficulty='" + getDifficulty() + '\''
				+ ", ingredientCount=" + ingredientCount
				+ ", thumbUrl='" + thumbUrl + '\''
				+ ", instructions='" + instructions + '\''
				+ ", ingredients=" + ingredients
				+ '}';
	}
}

package com.hometender.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 보유 재료 기반 칵테일 추천 결과 1건(매칭률, 보유 재료 목록, 부족 재료 목록)을 담는 응답 DTO입니다.
 */
public class RecommendResultDTO {

	/** 추천 대상 칵테일 요약 정보 */
	private CocktailDTO cocktail;

	/** 사용자가 이미 보유 중인 재료 목록 (owned = true) */
	private List<IngredientDTO> matchedIngredients = new ArrayList<>();

	/** 칵테일 제작을 위해 추가로 필요한 부족 재료 목록 (owned = false) */
	private List<IngredientDTO> missingIngredients = new ArrayList<>();

	/** 칵테일 전체 재료 수 */
	private int totalCount;

	/** 보유하여 매칭된 재료 수 */
	private int matchedCount;

	/** 부족한 재료 수 */
	private int missingCount;

	/** 보유 재료 매칭률 (0 ~ 100%) */
	private int matchRate;

	/** 부족한 재료가 0개여서 지금 즉시 제작 가능한지 여부 */
	private boolean canMakeNow;

	/**
	 * 기본 생성자
	 */
	public RecommendResultDTO() {
	}

	/**
	 * 전체 필드 생성자
	 */
	public RecommendResultDTO(
			CocktailDTO cocktail,
			List<IngredientDTO> matchedIngredients,
			List<IngredientDTO> missingIngredients,
			int totalCount,
			int matchedCount,
			int missingCount,
			int matchRate,
			boolean canMakeNow) {
		this.cocktail = cocktail;
		this.matchedIngredients = (matchedIngredients != null) ? matchedIngredients : new ArrayList<>();
		this.missingIngredients = (missingIngredients != null) ? missingIngredients : new ArrayList<>();
		this.totalCount = totalCount;
		this.matchedCount = matchedCount;
		this.missingCount = missingCount;
		this.matchRate = matchRate;
		this.canMakeNow = canMakeNow;
	}

	public CocktailDTO getCocktail() {
		return cocktail;
	}

	public void setCocktail(CocktailDTO cocktail) {
		this.cocktail = cocktail;
	}

	public List<IngredientDTO> getMatchedIngredients() {
		return matchedIngredients;
	}

	public void setMatchedIngredients(List<IngredientDTO> matchedIngredients) {
		this.matchedIngredients = (matchedIngredients != null) ? matchedIngredients : new ArrayList<>();
	}

	public List<IngredientDTO> getMissingIngredients() {
		return missingIngredients;
	}

	public void setMissingIngredients(List<IngredientDTO> missingIngredients) {
		this.missingIngredients = (missingIngredients != null) ? missingIngredients : new ArrayList<>();
	}

	public int getTotalCount() {
		return totalCount;
	}

	public void setTotalCount(int totalCount) {
		this.totalCount = totalCount;
	}

	public int getMatchedCount() {
		return matchedCount;
	}

	public void setMatchedCount(int matchedCount) {
		this.matchedCount = matchedCount;
	}

	public int getMissingCount() {
		return missingCount;
	}

	public void setMissingCount(int missingCount) {
		this.missingCount = missingCount;
	}

	public int getMatchRate() {
		return matchRate;
	}

	public void setMatchRate(int matchRate) {
		this.matchRate = matchRate;
	}

	public boolean isCanMakeNow() {
		return canMakeNow;
	}

	public void setCanMakeNow(boolean canMakeNow) {
		this.canMakeNow = canMakeNow;
	}
}

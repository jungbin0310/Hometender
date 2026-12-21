package com.hometender.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * 칵테일 레시피 마스터 정보를 저장하는 JPA 엔티티입니다. (테이블명: cocktails)
 *
 * <p>검색 필터링 성능 향상을 위해 name, category, alcoholic, glass, ingredient_count
 * 5개 컬럼에 보조 인덱스를 선언합니다.</p>
 */
@Entity
@Table(
		name = "cocktails",
		indexes = {
				@Index(name = "idx_cocktails_name", columnList = "name"),
				@Index(name = "idx_cocktails_category", columnList = "category"),
				@Index(name = "idx_cocktails_alcoholic", columnList = "alcoholic"),
				@Index(name = "idx_cocktails_glass", columnList = "glass"),
				@Index(name = "idx_cocktails_ingredient_count", columnList = "ingredient_count")
		}
)
public class Cocktail {

	/** TheCocktailDB API의 고유 ID (idDrink)를 그대로 PK로 사용합니다. */
	@Id
	@Column(name = "cocktail_id", length = 20)
	private String cocktailId;

	/** 칵테일 이름 */
	@Column(nullable = false, length = 150)
	private String name;

	/** 카테고리 (예: Ordinary Drink, Cocktail) */
	@Column(length = 100)
	private String category;

	/** 알코올 구분 (예: Alcoholic, Non alcoholic) */
	@Column(length = 50)
	private String alcoholic;

	/** 서빙 글라스 종류 */
	@Column(length = 100)
	private String glass;

	/** 제조 방법 설명 (긴 텍스트를 저장하기 위해 TEXT 타입 지정) */
	@Column(columnDefinition = "TEXT")
	private String instructions;

	/** 썸네일 이미지 URL */
	@Column(name = "thumb_url", length = 300)
	private String thumbUrl;

	/** 정규화된 고유 재료 개수 (난이도 산출 및 필터링에 활용) */
	@Column(name = "ingredient_count", nullable = false)
	private int ingredientCount;

	/** 최초 적재 일시 (INSERT 시 @PrePersist로 자동 세팅, 이후 수정 불가) */
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	/**
	 * 칵테일과 재료 매핑(CocktailIngredient)의 1:N 양방향 연관관계입니다.
	 * 연관관계의 주인은 외래키(cocktail_id)를 가진 CocktailIngredient.cocktail 필드입니다.
	 * (@OneToMany의 기본 FetchType은 LAZY입니다.)
	 */
	@OneToMany(mappedBy = "cocktail", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<CocktailIngredient> cocktailIngredients = new ArrayList<>();

	/**
	 * JPA 필수 기본 생성자
	 */
	public Cocktail() {
	}

	/**
	 * 신규 칵테일 엔티티 생성자
	 */
	public Cocktail(
			String cocktailId,
			String name,
			String category,
			String alcoholic,
			String glass,
			String instructions,
			String thumbUrl,
			int ingredientCount) {
		this.cocktailId = cocktailId;
		this.name = name;
		this.category = category;
		this.alcoholic = alcoholic;
		this.glass = glass;
		this.instructions = instructions;
		this.thumbUrl = thumbUrl;
		this.ingredientCount = ingredientCount;
	}

	/**
	 * 최초 INSERT 직전에 생성 일시를 자동으로 채웁니다.
	 */
	@PrePersist
	protected void onCreate() {
		if (this.createdAt == null) {
			this.createdAt = LocalDateTime.now();
		}
	}

	/**
	 * API 재동기화 시 기존 칵테일 엔티티의 필드 값을 최신 정보로 갱신합니다.
	 * 영속 상태의 엔티티에서 호출하면 JPA 변경 감지(Dirty Checking)로 UPDATE 쿼리가 실행됩니다.
	 */
	public void updateFrom(
			String name,
			String category,
			String alcoholic,
			String glass,
			String instructions,
			String thumbUrl,
			int ingredientCount) {
		this.name = name;
		this.category = category;
		this.alcoholic = alcoholic;
		this.glass = glass;
		this.instructions = instructions;
		this.thumbUrl = thumbUrl;
		this.ingredientCount = ingredientCount;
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

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public List<CocktailIngredient> getCocktailIngredients() {
		return cocktailIngredients;
	}

	public void setCocktailIngredients(List<CocktailIngredient> cocktailIngredients) {
		this.cocktailIngredients = (cocktailIngredients != null) ? cocktailIngredients : new ArrayList<>();
	}

	@Override
	public String toString() {
		return "Cocktail{"
				+ "cocktailId='" + cocktailId + '\''
				+ ", name='" + name + '\''
				+ ", category='" + category + '\''
				+ ", alcoholic='" + alcoholic + '\''
				+ ", glass='" + glass + '\''
				+ ", ingredientCount=" + ingredientCount
				+ ", createdAt=" + createdAt
				+ '}';
	}
}

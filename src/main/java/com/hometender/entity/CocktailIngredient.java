package com.hometender.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * 칵테일(Cocktail)과 표준 재료(Ingredient) 간의 N:M 관계를 풀어내는 매핑 엔티티입니다.
 * (테이블명: cocktail_ingredients)
 *
 * <p>동일한 칵테일에 같은 재료가 중복 등록되지 않도록
 * {@code (cocktail_id, ingredient_id)} 복합 유니크 제약조건을 설정합니다.</p>
 */
@Entity
@Table(
		name = "cocktail_ingredients",
		uniqueConstraints = @UniqueConstraint(
				name = "uq_cocktail_ingredient",
				columnNames = {"cocktail_id", "ingredient_id"}
		)
)
public class CocktailIngredient {

	/** 매핑 레코드 고유 번호 (AUTO_INCREMENT PK) */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	/**
	 * 소속 칵테일 (N:1 연관관계)
	 *
	 * <p>@ManyToOne의 기본 FetchType은 EAGER이므로, 불필요한 즉시 JOIN 및 N+1 문제를 방지하기 위해
	 * 반드시 {@code FetchType.LAZY}(지연 로딩)를 명시하여 실제 객체에 접근할 때만 조회되도록 합니다.</p>
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "cocktail_id", nullable = false)
	private Cocktail cocktail;

	/**
	 * 사용된 표준 재료 (N:1 연관관계, 지연 로딩 적용)
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ingredient_id", nullable = false)
	private Ingredient ingredient;

	/** 해당 칵테일에서의 재료 계량/용량 (예: "1 1/2 oz") */
	@Column(length = 100)
	private String measure;

	/**
	 * JPA 필수 기본 생성자
	 */
	public CocktailIngredient() {
	}

	/**
	 * 칵테일-재료 매핑 생성자
	 *
	 * @param cocktail   칵테일 엔티티
	 * @param ingredient 표준 재료 엔티티
	 * @param measure    계량 정보
	 */
	public CocktailIngredient(Cocktail cocktail, Ingredient ingredient, String measure) {
		this.cocktail = cocktail;
		this.ingredient = ingredient;
		this.measure = (measure != null) ? measure : "";
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Cocktail getCocktail() {
		return cocktail;
	}

	public void setCocktail(Cocktail cocktail) {
		this.cocktail = cocktail;
	}

	public Ingredient getIngredient() {
		return ingredient;
	}

	public void setIngredient(Ingredient ingredient) {
		this.ingredient = ingredient;
	}

	public String getMeasure() {
		return measure;
	}

	public void setMeasure(String measure) {
		this.measure = measure;
	}
}

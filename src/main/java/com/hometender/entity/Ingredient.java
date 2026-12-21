package com.hometender.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 표준 재료 마스터 정보를 저장하는 JPA 엔티티입니다. (테이블명: ingredients)
 *
 * <p>여러 칵테일이 동일한 재료(예: Tequila, Lime juice)를 공유하므로
 * 재료명에 UNIQUE 제약을 두어 중복 저장 없이 정규화합니다.</p>
 */
@Entity
@Table(name = "ingredients")
public class Ingredient {

	/** 표준 재료 고유 번호 (AUTO_INCREMENT PK) */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ingredient_id")
	private Integer ingredientId;

	/** 표준 재료명 (중복 불가) */
	@Column(nullable = false, unique = true, length = 100)
	private String name;

	/**
	 * JPA 필수 기본 생성자
	 */
	public Ingredient() {
	}

	/**
	 * 표준 재료명으로 새 Ingredient 엔티티를 생성합니다.
	 *
	 * @param name 표준 재료명
	 */
	public Ingredient(String name) {
		this.name = name;
	}

	public Integer getIngredientId() {
		return ingredientId;
	}

	public void setIngredientId(Integer ingredientId) {
		this.ingredientId = ingredientId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	@Override
	public String toString() {
		return "Ingredient{"
				+ "ingredientId=" + ingredientId
				+ ", name='" + name + '\''
				+ '}';
	}
}

package com.hometender.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * 사용자가 보유 중인 술·재료(나의 홈바/팬트리)를 저장하는 JPA 엔티티입니다.
 * (테이블명: user_pantry)
 *
 * <p>같은 재료(예: Gin)라도 제조사/브랜드(예: Tanqueray, Bombay Sapphire)별로
 * 구분하여 등록할 수 있도록 {@code (user_id, ingredient_id, brand)} 복합 유니크 제약을 둡니다.</p>
 */
@Entity
@Table(
		name = "user_pantry",
		uniqueConstraints = @UniqueConstraint(
				name = "uq_user_ingredient_brand",
				columnNames = {"user_id", "ingredient_id", "brand"}
		)
)
public class UserPantry {

	/** 팬트리 항목 고유 번호 (AUTO_INCREMENT PK) */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "pantry_id")
	private Integer pantryId;

	/**
	 * 소유 회원 (N:1 지연 로딩 — 실제 회원 정보가 필요할 때만 SELECT 실행)
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	/**
	 * 보유 표준 재료 (N:1 지연 로딩)
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ingredient_id", nullable = false)
	private Ingredient ingredient;

	/** 동일 재료명의 제조사/브랜드 구분용 문자열 (미입력 시 기본값 빈 문자열 "") */
	@Column(nullable = false, length = 100)
	private String brand = "";

	/** 팬트리 등록 일시 (INSERT 시 @PrePersist로 자동 세팅, 이후 수정 불가) */
	@Column(name = "added_at", nullable = false, updatable = false)
	private LocalDateTime addedAt;

	/**
	 * JPA 필수 기본 생성자
	 */
	public UserPantry() {
	}

	/**
	 * 사용자 팬트리 항목 생성자
	 *
	 * @param user       회원 엔티티
	 * @param ingredient 표준 재료 엔티티
	 * @param brand      제조사/브랜드 (null이면 ""로 정규화)
	 */
	public UserPantry(User user, Ingredient ingredient, String brand) {
		this.user = user;
		this.ingredient = ingredient;
		this.brand = (brand != null) ? brand.trim() : "";
	}

	/**
	 * 최초 INSERT 직전에 등록 일시와 brand 기본값을 보장합니다.
	 */
	@PrePersist
	protected void onCreate() {
		if (this.addedAt == null) {
			this.addedAt = LocalDateTime.now();
		}
		if (this.brand == null) {
			this.brand = "";
		}
	}

	public Integer getPantryId() {
		return pantryId;
	}

	public void setPantryId(Integer pantryId) {
		this.pantryId = pantryId;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Ingredient getIngredient() {
		return ingredient;
	}

	public void setIngredient(Ingredient ingredient) {
		this.ingredient = ingredient;
	}

	public String getBrand() {
		return brand;
	}

	public void setBrand(String brand) {
		this.brand = (brand != null) ? brand.trim() : "";
	}

	public LocalDateTime getAddedAt() {
		return addedAt;
	}

	public void setAddedAt(LocalDateTime addedAt) {
		this.addedAt = addedAt;
	}
}

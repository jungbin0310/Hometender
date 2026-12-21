package com.hometender.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * 회원 계정 정보를 저장하는 JPA 엔티티입니다. (테이블명: users)
 */
@Entity
@Table(name = "users")
public class User {

	/** 회원 고유 번호 (AUTO_INCREMENT PK) */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "user_id")
	private Integer userId;

	/** 로그인 아이디 (중복 불가) */
	@Column(nullable = false, unique = true, length = 50)
	private String username;

	/** 암호화된 비밀번호 */
	@Column(nullable = false, length = 255)
	private String password;

	/** 화면 표시용 닉네임 */
	@Column(nullable = false, length = 50)
	private String nickname;

	/** 회원 권한 (기본값: "USER", 관리자: "ADMIN") */
	@Column(nullable = false, length = 20)
	private String role = "USER";

	/** 계정 생성 일시 (INSERT 시 @PrePersist로 자동 세팅, 이후 수정 불가) */
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	/**
	 * JPA 스펙상 엔티티 프록시 생성 및 리플렉션을 위해 기본 생성자가 반드시 필요합니다.
	 */
	public User() {
	}

	/**
	 * 일반 회원 생성용 생성자 (role은 기본값 "USER"로 설정됩니다.)
	 *
	 * @param username 로그인 아이디
	 * @param password 비밀번호
	 * @param nickname 닉네임
	 */
	public User(String username, String password, String nickname) {
		this(username, password, nickname, "USER");
	}

	/**
	 * 권한을 명시해 회원을 생성하는 생성자
	 *
	 * @param username 로그인 아이디
	 * @param password 비밀번호
	 * @param nickname 닉네임
	 * @param role     권한 ("USER" 또는 "ADMIN")
	 */
	public User(String username, String password, String nickname, String role) {
		this.username = username;
		this.password = password;
		this.nickname = nickname;
		this.role = (role == null || role.isBlank()) ? "USER" : role;
	}

	/**
	 * 엔티티가 최초로 DB에 INSERT되기 직전에 호출되어 생성 일시와 기본 권한을 보장합니다.
	 */
	@PrePersist
	protected void onCreate() {
		if (this.createdAt == null) {
			this.createdAt = LocalDateTime.now();
		}
		if (this.role == null || this.role.isBlank()) {
			this.role = "USER";
		}
	}

	/**
	 * 현재 회원이 관리자(ADMIN) 권한인지 여부를 반환합니다.
	 *
	 * @return ADMIN 권한이면 true, 아니면 false
	 */
	public boolean isAdmin() {
		return "ADMIN".equalsIgnoreCase(this.role);
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	@Override
	public String toString() {
		return "User{"
				+ "userId=" + userId
				+ ", username='" + username + '\''
				+ ", nickname='" + nickname + '\''
				+ ", role='" + role + '\''
				+ ", createdAt=" + createdAt
				+ '}';
	}
}

package com.hometender.dto;

/**
 * 회원가입 및 로그인 API 요청 본문(JSON)을 바인딩하는 요청 DTO입니다.
 */
public class AuthRequestDTO {

	/** 로그인 아이디 */
	private String username;

	/** 비밀번호 (평문 입력값) */
	private String password;

	/** 비밀번호 확인 (회원가입 시 일치 검증용) */
	private String passwordConfirm;

	/** 화면 표시용 닉네임 (회원가입 시 사용) */
	private String nickname;

	/**
	 * 기본 생성자 (Jackson JSON 역직렬화용)
	 */
	public AuthRequestDTO() {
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

	public String getPasswordConfirm() {
		return passwordConfirm;
	}

	public void setPasswordConfirm(String passwordConfirm) {
		this.passwordConfirm = passwordConfirm;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}
}

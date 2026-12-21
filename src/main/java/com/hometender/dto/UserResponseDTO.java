package com.hometender.dto;

import java.io.Serializable;

import com.hometender.entity.User;

/**
 * 인증 응답 및 HttpSession 저장에 사용하는 안전한 회원 응답 DTO입니다.
 *
 * <p><b>[UserResponseDTO 비밀번호 보호 원리]</b><br>
 * JPA {@link User} 엔티티에는 암호화된 {@code password} 해시 필드가 포함되어 있습니다.
 * 만약 컨트롤러에서 {@link User} 엔티티를 그대로 반환하면 Jackson이 모든 Getter를 직렬화하면서
 * 비밀번호 해시가 HTTP 응답 JSON과 브라우저 네트워크 탭에 그대로 노출됩니다.
 * {@code UserResponseDTO}는 애초에 {@code password} 필드를 전혀 정의하지 않고
 * 화면·권한 판별에 꼭 필요한 최소 정보(userId, username, nickname, role, admin)만 담아 반환하므로
 * 비밀번호 정보 유출을 구조적으로 원천 차단합니다.</p>
 */
public class UserResponseDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 회원 고유 번호 */
	private Integer userId;

	/** 로그인 아이디 */
	private String username;

	/** 닉네임 */
	private String nickname;

	/** 권한 문자열 ("USER" 또는 "ADMIN") */
	private String role;

	/** 관리자 여부 ("ADMIN".equalsIgnoreCase(role)) */
	private boolean admin;

	/**
	 * 기본 생성자
	 */
	public UserResponseDTO() {
	}

	/**
	 * 회원 기본 정보로 안전한 응답 DTO를 생성합니다.
	 *
	 * @param userId   회원 PK
	 * @param username 로그인 아이디
	 * @param nickname 닉네임
	 * @param role     권한 문자열
	 */
	public UserResponseDTO(Integer userId, String username, String nickname, String role) {
		this.userId = userId;
		this.username = username;
		this.nickname = nickname;
		this.role = role;
		this.admin = "ADMIN".equalsIgnoreCase(role);
	}

	/**
	 * JPA User 엔티티에서 민감한 password 필드를 제외하고 안전한 UserResponseDTO로 변환합니다.
	 *
	 * @param user 변환할 User 엔티티
	 * @return password가 제외된 UserResponseDTO (입력이 null이면 null)
	 */
	public static UserResponseDTO from(User user) {
		if (user == null) {
			return null;
		}
		return new UserResponseDTO(
				user.getUserId(),
				user.getUsername(),
				user.getNickname(),
				user.getRole()
		);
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
		this.admin = "ADMIN".equalsIgnoreCase(role);
	}

	public boolean isAdmin() {
		return admin;
	}

	public void setAdmin(boolean admin) {
		this.admin = admin;
	}
}

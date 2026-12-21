package com.hometender.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hometender.dto.AuthRequestDTO;
import com.hometender.dto.UserResponseDTO;
import com.hometender.entity.User;
import com.hometender.repository.UserRepository;
import com.hometender.util.PasswordUtil;

/**
 * 회원가입 입력 검증, SHA-256 비밀번호 해싱, 로그인 인증 비즈니스 로직을 담당하는 서비스입니다.
 */
@Service
public class AuthService {

	private static final int MIN_USERNAME_LENGTH = 4;
	private static final int MAX_USERNAME_LENGTH = 20;
	private static final int MAX_NICKNAME_LENGTH = 50;
	private static final int MIN_PASSWORD_LENGTH = 4;

	private final UserRepository userRepository;

	/**
	 * 생성자 주입으로 UserRepository를 전달받습니다.
	 */
	public AuthService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/**
	 * 신규 회원을 등록하고 비밀번호가 제외된 {@link UserResponseDTO}를 반환합니다.
	 *
	 * @param req 회원가입 요청 DTO (아이디, 닉네임, 비밀번호, 비밀번호 확인)
	 * @return 가입 완료된 회원 응답 DTO
	 * @throws IllegalArgumentException 입력값 유효성 또는 중복 검증 실패 시
	 */
	@Transactional
	public UserResponseDTO register(AuthRequestDTO req) {
		if (req == null) {
			throw new IllegalArgumentException("회원가입 요청 정보가 비어 있습니다.");
		}

		String username = (req.getUsername() != null) ? req.getUsername().trim() : "";
		String nickname = (req.getNickname() != null) ? req.getNickname().trim() : "";
		String password = (req.getPassword() != null) ? req.getPassword() : "";
		String passwordConfirm = (req.getPasswordConfirm() != null) ? req.getPasswordConfirm() : "";

		// 1. 아이디 공백 및 길이(4~20자) 검증
		if (username.isEmpty()) {
			throw new IllegalArgumentException("아이디를 입력해 주세요.");
		}
		if (username.contains(" ")) {
			throw new IllegalArgumentException("아이디에는 공백을 포함할 수 없습니다.");
		}
		if (username.length() < MIN_USERNAME_LENGTH || username.length() > MAX_USERNAME_LENGTH) {
			throw new IllegalArgumentException("아이디는 4자 이상 20자 이하로 입력해 주세요.");
		}

		// 2. 닉네임 공백 및 길이 검증
		if (nickname.isEmpty()) {
			throw new IllegalArgumentException("닉네임을 입력해 주세요.");
		}
		if (nickname.length() > MAX_NICKNAME_LENGTH) {
			throw new IllegalArgumentException("닉네임은 50자 이하로 입력해 주세요.");
		}

		// 3. 비밀번호 길이(4자 이상) 검증
		if (password.length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalArgumentException("비밀번호는 4자 이상 입력해 주세요.");
		}

		// 4. 비밀번호 확인 일치 여부 검증
		if (!password.equals(passwordConfirm)) {
			throw new IllegalArgumentException("비밀번호와 비밀번호 확인이 일치하지 않습니다.");
		}

		// 5. 아이디 중복 여부 검증
		if (userRepository.existsByUsername(username)) {
			throw new IllegalArgumentException("이미 사용 중인 아이디입니다.");
		}

		// 6. 비밀번호 SHA-256 해싱 및 role은 보안상 반드시 "USER"로 고정하여 저장
		String hashedPassword = PasswordUtil.sha256(password);
		User newUser = new User(username, hashedPassword, nickname, "USER");
		User savedUser = userRepository.save(newUser);

		// password 필드가 제거된 안전한 DTO로 변환해 반환합니다.
		return UserResponseDTO.from(savedUser);
	}

	/**
	 * 아이디와 SHA-256 비밀번호 해시를 대조해 로그인을 검증하고 {@link UserResponseDTO}를 반환합니다.
	 *
	 * @param req 로그인 요청 DTO (아이디, 비밀번호)
	 * @return 인증된 회원 응답 DTO
	 * @throws IllegalArgumentException 아이디가 없거나 비밀번호가 일치하지 않을 때
	 */
	@Transactional(readOnly = true)
	public UserResponseDTO login(AuthRequestDTO req) {
		if (req == null) {
			throw new IllegalArgumentException("로그인 요청 정보가 비어 있습니다.");
		}

		String username = (req.getUsername() != null) ? req.getUsername().trim() : "";
		String password = (req.getPassword() != null) ? req.getPassword() : "";

		if (username.isEmpty() || password.isEmpty()) {
			throw new IllegalArgumentException("아이디와 비밀번호를 모두 입력해 주세요.");
		}

		// 계정 존재 여부를 추측할 수 없도록 미존재/비밀번호 불일치 모두 동일한 메시지를 반환합니다.
		User user = userRepository.findByUsername(username)
				.orElseThrow(() -> new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다."));

		String hashedInput = PasswordUtil.sha256(password);
		if (!hashedInput.equals(user.getPassword())) {
			throw new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다.");
		}

		return UserResponseDTO.from(user);
	}
}

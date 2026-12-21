package com.hometender.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hometender.entity.User;

/**
 * 회원(User) 엔티티의 조회 및 중복 검사를 담당하는 Spring Data JPA Repository입니다.
 */
public interface UserRepository extends JpaRepository<User, Integer> {

	/**
	 * 동일한 로그인 아이디가 이미 등록되어 있는지 여부를 확인합니다. (회원가입 중복 방지)
	 *
	 * @param username 확인할 로그인 아이디
	 * @return 이미 존재하면 true, 사용 가능하면 false
	 */
	boolean existsByUsername(String username);

	/**
	 * 로그인 아이디로 회원 엔티티를 조회합니다. (로그인 인증용)
	 *
	 * @param username 로그인 아이디
	 * @return 일치하는 회원 Optional
	 */
	Optional<User> findByUsername(String username);
}

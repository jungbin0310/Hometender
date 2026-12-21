package com.hometender.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 비밀번호 단방향 암호화(SHA-256)를 처리하는 순수 Java 유틸리티 클래스입니다.
 */
public final class PasswordUtil {

	private PasswordUtil() {
		// 유틸리티 클래스이므로 외부 인스턴스 생성을 차단합니다.
	}

	/**
	 * 평문 비밀번호를 UTF-8 바이트로 변환한 뒤 SHA-256 알고리즘으로 해싱하여
	 * 64자리 16진수 소문자 문자열로 반환합니다.
	 *
	 * @param rawPassword 평문 비밀번호
	 * @return 64자리 소문자 Hex SHA-256 해시 문자열
	 */
	public static String sha256(String rawPassword) {
		if (rawPassword == null) {
			throw new IllegalArgumentException("비밀번호가 비어 있습니다.");
		}

		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hashBytes = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));

			StringBuilder hexBuilder = new StringBuilder(hashBytes.length * 2);
			for (byte b : hashBytes) {
				hexBuilder.append(String.format("%02x", b & 0xff));
			}
			return hexBuilder.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 해시 알고리즘을 초기화할 수 없습니다.", e);
		}
	}
}

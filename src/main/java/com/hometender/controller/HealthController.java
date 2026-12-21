package com.hometender.controller;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 서버의 정상 동작 여부를 확인하기 위한 Health Check REST 컨트롤러입니다.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

	/**
	 * GET /api/health 요청을 처리하여 서버 상태 정보를 JSON(200 OK)으로 반환합니다.
	 *
	 * @return status, service, timestamp 정보를 담은 ResponseEntity
	 */
	@GetMapping
	public ResponseEntity<Map<String, Object>> checkHealth() {
		// 응답 JSON 키 순서를 일정하게 유지하기 위해 LinkedHashMap을 사용합니다.
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("status", "OK");
		response.put("service", "HomeTender");
		response.put("timestamp", LocalDateTime.now().toString());

		// HTTP 200 OK 상태 코드와 함께 JSON 응답을 반환합니다.
		return ResponseEntity.ok(response);
	}
}

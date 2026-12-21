package com.hometender.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 인터셉터 등록 등 웹 계층 공통 설정을 구성하는 클래스입니다.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final AuthInterceptor authInterceptor;

	/**
	 * 생성자 주입으로 AuthInterceptor를 전달받습니다.
	 */
	public WebConfig(AuthInterceptor authInterceptor) {
		this.authInterceptor = authInterceptor;
	}

	/**
	 * 인증·인가가 필요한 API URL 패턴에 {@link AuthInterceptor}를 등록합니다.
	 */
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(authInterceptor)
				.addPathPatterns(
						"/api/admin/**",
						"/api/pantry/**",
						"/api/recommend/**"
				);
	}
}

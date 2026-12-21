/**
 * HomeTender 공통 레이아웃(Navbar / Footer), 세션 인증 상태 동기화 및 유틸리티 모듈입니다.
 */

(function () {
	"use strict";

	/** 현재 로그인된 사용자 DTO (비로그인 시 null) */
	window.currentUser = null;

	/**
	 * XSS(Cross-Site Scripting) 방지를 위해 HTML 특수문자를 안전하게 이스케이프합니다.
	 *
	 * @param {*} value 문자열로 변환해 이스케이프할 값
	 * @returns {string} 이스케이프된 안전한 문자열
	 */
	function escapeHtml(value) {
		if (value === null || value === undefined) {
			return "";
		}
		return String(value)
			.replace(/&/g, "&amp;")
			.replace(/</g, "&lt;")
			.replace(/>/g, "&gt;")
			.replace(/"/g, "&quot;")
			.replace(/'/g, "&#39;");
	}

	/**
	 * 난이도 문자열("입문", "중급", "전문가")에 해당하는 배지 CSS 클래스를 반환합니다.
	 *
	 * @param {string} difficulty 칵테일 난이도
	 * @returns {string} CSS 클래스명
	 */
	function getDifficultyBadgeClass(difficulty) {
		if (difficulty === "입문") {
			return "badge-difficulty-easy";
		}
		if (difficulty === "중급") {
			return "badge-difficulty-medium";
		}
		if (difficulty === "전문가") {
			return "badge-difficulty-hard";
		}
		return "badge-meta";
	}

	/**
	 * 칵테일 요약 DTO 1건을 Bootstrap 카드 HTML 문자열로 렌더링합니다.
	 *
	 * @param {Object} cocktail CocktailDTO JSON 객체
	 * @returns {string} 카드 컬럼 HTML
	 */
	function renderCocktailCard(cocktail) {
		var id = encodeURIComponent(cocktail.cocktailId || "");
		var name = escapeHtml(cocktail.name || "이름 없음");
		var category = escapeHtml(cocktail.category || "기타");
		var alcoholic = escapeHtml(cocktail.alcoholic || "정보 없음");
		var glass = escapeHtml(cocktail.glass || "글라스 정보 없음");
		var difficulty = cocktail.difficulty || "입문";
		var diffBadgeClass = getDifficultyBadgeClass(difficulty);
		var ingredientCount = Number(cocktail.ingredientCount || 0);
		var thumbUrl = cocktail.thumbUrl
			? escapeHtml(cocktail.thumbUrl)
			: "https://via.placeholder.com/400x300?text=HomeTender";

		return (
			'<div class="col">' +
			'  <a href="/detail.html?id=' + id + '" class="text-decoration-none d-block h-100">' +
			'    <div class="card cocktail-card">' +
			'      <div class="cocktail-thumb-wrapper">' +
			'        <img src="' + thumbUrl + '" alt="' + name + '" class="cocktail-thumb" loading="lazy">' +
			'        <span class="badge rounded-pill cocktail-thumb-badge ' + diffBadgeClass + '">' +
			escapeHtml(difficulty) +
			"        </span>" +
			"      </div>" +
			'      <div class="card-body d-flex flex-column">' +
			'        <h5 class="cocktail-card-title mb-2" title="' + name + '">' + name + "</h5>" +
			'        <div class="d-flex flex-wrap gap-1 mb-3">' +
			'          <span class="badge rounded-pill badge-meta">' + alcoholic + "</span>" +
			'          <span class="badge rounded-pill badge-meta">' + category + "</span>" +
			"        </div>" +
			'        <div class="mt-auto pt-2 border-top d-flex justify-content-between align-items-center small text-secondary">' +
			'          <span class="text-truncate me-2"><i class="bi bi-cup-straw me-1"></i>' + glass + "</span>" +
			'          <span class="fw-semibold text-nowrap"><i class="bi bi-list-ul me-1"></i>재료 ' + ingredientCount + "개</span>" +
			"        </div>" +
			"      </div>" +
			"    </div>" +
			"  </a>" +
			"</div>"
		);
	}

	/**
	 * 랜덤 칵테일 API(/api/cocktails/random)를 호출해 해당 상세 페이지로 이동합니다.
	 *
	 * @param {HTMLElement} [triggerButton] 로딩 상태를 표시할 버튼 요소 (선택)
	 */
	async function navigateToRandomCocktail(triggerButton) {
		var originalHtml = triggerButton ? triggerButton.innerHTML : "";
		if (triggerButton) {
			triggerButton.disabled = true;
			triggerButton.innerHTML =
				'<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>추천 중...';
		}

		try {
			var response = await fetch("/api/cocktails/random");
			if (response.status === 404) {
				alert("아직 DB에 등록된 칵테일이 없습니다. 먼저 데이터를 동기화해 주세요.");
				return;
			}
			if (!response.ok) {
				throw new Error("HTTP " + response.status);
			}
			var cocktail = await response.json();
			if (cocktail && cocktail.cocktailId) {
				window.location.href = "/detail.html?id=" + encodeURIComponent(cocktail.cocktailId);
			} else {
				alert("랜덤 칵테일 정보를 불러오지 못했습니다.");
			}
		} catch (error) {
			console.error("랜덤 칵테일 조회 실패:", error);
			alert("랜덤 칵테일을 불러오는 중 오류가 발생했습니다.");
		} finally {
			if (triggerButton) {
				triggerButton.disabled = false;
				triggerButton.innerHTML = originalHtml;
			}
		}
	}

	/**
	 * 서버 세션(/api/auth/me)에서 현재 로그인 사용자 상태를 조회합니다.
	 *
	 * @returns {Promise<Object|null>} 로그인된 UserResponseDTO 또는 null
	 */
	async function fetchCurrentUser() {
		try {
			var response = await fetch("/api/auth/me", {
				credentials: "same-origin"
			});
			if (!response.ok) {
				window.currentUser = null;
				return null;
			}
			var data = await response.json();
			if (data && data.loggedIn === true && data.user) {
				window.currentUser = data.user;
				return data.user;
			}
			window.currentUser = null;
			return null;
		} catch (error) {
			console.error("로그인 상태 확인 실패:", error);
			window.currentUser = null;
			return null;
		}
	}

	/**
	 * 로그아웃 API(POST /api/auth/logout)를 호출하고 메인 페이지로 이동합니다.
	 */
	async function handleLogout() {
		try {
			await fetch("/api/auth/logout", {
				method: "POST",
				credentials: "same-origin"
			});
		} catch (error) {
			console.error("로그아웃 요청 실패:", error);
		} finally {
			window.currentUser = null;
			window.location.href = "/index.html";
		}
	}

	/**
	 * 현재 URL 경로와 로그인/관리자 여부에 맞춰 공통 상단 Navbar를 렌더링합니다.
	 *
	 * @param {Object|null} user 로그인 사용자 DTO (비로그인 시 null)
	 */
	function renderNavbar(user) {
		var container = document.getElementById("navbar-container");
		if (!container) {
			return;
		}

		var path = window.location.pathname || "/";
		var isHome = path === "/" || path.endsWith("/index.html");
		var isCocktails = path.endsWith("/cocktails.html") || path.endsWith("/detail.html");
		var isPantry = path.endsWith("/pantry.html");
		var isRecommend = path.endsWith("/recommend.html");
		var isAdminSync = path.endsWith("/admin-sync.html");

		var isLoggedIn = Boolean(user);
		var isAdmin = Boolean(user && user.admin === true);

		// 관리자(user.admin === true)일 때만 API 동기화 메뉴를 표시합니다.
		var adminNavItemHtml = isAdmin
			? '<li class="nav-item">' +
			  '  <a class="nav-link ' + (isAdminSync ? "active" : "") + '" href="/admin-sync.html">' +
			  '    <i class="bi bi-cloud-download me-1"></i>API 동기화' +
			  "  </a>" +
			  "</li>"
			: "";

		// 우측 인증 영역 렌더링 (로그인 시 닉네임 + [ADMIN] 배지 + 로그아웃 / 비로그인 시 로그인 + 회원가입)
		var authAreaHtml;
		if (isLoggedIn) {
			var adminBadge = isAdmin
				? '<span class="badge bg-warning text-dark ms-1">ADMIN</span>'
				: "";
			authAreaHtml =
				'<div class="d-flex align-items-center gap-2">' +
				'  <span class="text-white small fw-semibold d-flex align-items-center">' +
				'    <i class="bi bi-person-circle text-warning me-1 fs-6"></i>' +
				escapeHtml(user.nickname || user.username) + "님" + adminBadge +
				"  </span>" +
				'  <button type="button" id="btn-navbar-logout" class="btn btn-outline-light btn-sm px-3">' +
				'    <i class="bi bi-box-arrow-right me-1"></i>로그아웃' +
				"  </button>" +
				"</div>";
		} else {
			authAreaHtml =
				'<div class="d-flex align-items-center gap-2">' +
				'  <a href="/login.html" class="btn btn-outline-light btn-sm px-3">' +
				'    <i class="bi bi-box-arrow-in-right me-1"></i>로그인' +
				"  </a>" +
				'  <a href="/register.html" class="btn btn-ht-accent btn-sm px-3">' +
				'    <i class="bi bi-person-plus me-1"></i>회원가입' +
				"  </a>" +
				"</div>";
		}

		container.innerHTML =
			'<nav class="navbar navbar-expand-lg navbar-dark ht-navbar sticky-top">' +
			'  <div class="container">' +
			'    <a class="navbar-brand d-flex align-items-center gap-2" href="/index.html">' +
			'      <i class="bi bi-cup-straw fs-4"></i>' +
			"      <span>HomeTender</span>" +
			"    </a>" +
			'    <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#htNavbarNav" ' +
			'            aria-controls="htNavbarNav" aria-expanded="false" aria-label="메뉴 열기">' +
			'      <span class="navbar-toggler-icon"></span>' +
			"    </button>" +
			'    <div class="collapse navbar-collapse" id="htNavbarNav">' +
			'      <ul class="navbar-nav me-auto mb-2 mb-lg-0 gap-lg-1">' +
			'        <li class="nav-item">' +
			'          <a class="nav-link ' + (isHome ? "active" : "") + '" href="/index.html">' +
			'            <i class="bi bi-house-door me-1"></i>홈' +
			"          </a>" +
			"        </li>" +
			'        <li class="nav-item">' +
			'          <a class="nav-link ' + (isCocktails ? "active" : "") + '" href="/cocktails.html">' +
			'            <i class="bi bi-search me-1"></i>칵테일 레시피' +
			"          </a>" +
			"        </li>" +
			'        <li class="nav-item">' +
			'          <a class="nav-link ' + (isPantry ? "active" : "") + '" href="/pantry.html">' +
			'            <i class="bi bi-box-seam me-1"></i>내 보유 재료' +
			"          </a>" +
			"        </li>" +
			'        <li class="nav-item">' +
			'          <a class="nav-link ' + (isRecommend ? "active" : "") + '" href="/recommend.html">' +
			'            <i class="bi bi-stars me-1"></i>제작 가능 레시피' +
			"          </a>" +
			"        </li>" +
			adminNavItemHtml +
			"      </ul>" +
			authAreaHtml +
			"    </div>" +
			"  </div>" +
			"</nav>";

		var logoutBtn = document.getElementById("btn-navbar-logout");
		if (logoutBtn) {
			logoutBtn.addEventListener("click", handleLogout);
		}
	}

	/**
	 * 공통 하단 Footer를 렌더링합니다.
	 */
	function renderFooter() {
		var container = document.getElementById("footer-container");
		if (!container) {
			return;
		}

		container.innerHTML =
			'<footer class="ht-footer py-4 mt-5">' +
			'  <div class="container d-flex flex-column flex-md-row justify-content-between align-items-center gap-2 small">' +
			'    <div class="d-flex align-items-center gap-2">' +
			'      <i class="bi bi-cup-straw text-warning"></i>' +
			'      <span class="fw-semibold text-white">HomeTender</span>' +
			'      <span class="text-white-50">| 나만의 홈바 레시피 &amp; 재료 매칭 플랫폼</span>' +
			"    </div>" +
			'    <div class="text-white-50">Powered by Spring Boot, Spring Data JPA &amp; TheCocktailDB</div>' +
			"  </div>" +
			"</footer>";
	}

	// 페이지 스크립트에서 await window.authReadyPromise로 로그인 상태 확인을 기다릴 수 있도록 즉시 초기화합니다.
	window.authReadyPromise = fetchCurrentUser();

	// 전역 유틸리티 등록
	window.escapeHtml = escapeHtml;
	window.getDifficultyBadgeClass = getDifficultyBadgeClass;
	window.renderCocktailCard = renderCocktailCard;
	window.navigateToRandomCocktail = navigateToRandomCocktail;
	window.handleLogout = handleLogout;

	document.addEventListener("DOMContentLoaded", function () {
		renderFooter();
		renderNavbar(window.currentUser);
		window.authReadyPromise.then(function (user) {
			renderNavbar(user);
		});
	});
})();

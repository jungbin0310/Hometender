package com.hometender.api;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

import com.hometender.dto.CocktailDTO;
import com.hometender.dto.IngredientDTO;

// Spring Boot 4.x는 Jackson 3(tools.jackson.databind.*)을 기본 내장합니다.
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * TheCocktailDB 외부 Open API와 통신하여 칵테일 JSON 데이터를 조회하고,
 * 비정규화된 재료 필드(strIngredient1~15, strMeasure1~15)를 정규화된 DTO 리스트로 파싱하는 클라이언트입니다.
 */
@Component
public class CocktailApiClient {

	/** TheCocktailDB 무료 Open API 기본 URL */
	private static final String BASE_URL = "https://www.thecocktaildb.com/api/json/v1/1/";

	/** HTTP 연결 타임아웃 (5초) */
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

	/** HTTP 응답 대기 타임아웃 (10초) */
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

	/** TheCocktailDB API가 제공하는 최대 재료 슬롯 개수 (1 ~ 15) */
	private static final int MAX_INGREDIENT_SLOTS = 15;

	/** 전체 알파벳 순회 시 API Rate Limit 방지를 위한 요청 간 대기 시간 (300ms) */
	private static final long ALPHABET_REQUEST_DELAY_MS = 300L;

	private final ObjectMapper objectMapper;
	private final HttpClient httpClient;

	/**
	 * 생성자 주입을 통해 Spring이 관리하는 ObjectMapper를 전달받고,
	 * 타임아웃이 설정된 Java 표준 HttpClient를 초기화합니다.
	 *
	 * @param objectMapper Jackson 3 ObjectMapper
	 */
	public CocktailApiClient(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
		this.httpClient = HttpClient.newBuilder()
				.connectTimeout(CONNECT_TIMEOUT)
				.build();
	}

	/**
	 * 알파벳 첫 글자로 칵테일 목록을 조회합니다. (search.php?f={소문자})
	 *
	 * @param letter 조회할 알파벳 문자 (대소문자 무관, 내부에서 소문자로 변환)
	 * @return 조회된 칵테일 DTO 목록 (결과가 없으면 빈 리스트 반환)
	 */
	public List<CocktailDTO> fetchByFirstLetter(char letter) {
		char lowerLetter = Character.toLowerCase(letter);
		String requestUrl = BASE_URL + "search.php?f=" + lowerLetter;
		String responseBody = sendGetRequest(requestUrl);
		return parseCocktails(responseBody);
	}

	/**
	 * 칵테일 고유 ID(idDrink)로 단건 상세 정보를 조회합니다. (lookup.php?i={id})
	 *
	 * @param cocktailId TheCocktailDB 칵테일 ID
	 * @return 조회된 칵테일 DTO (해당 ID가 없거나 입력값이 비어 있으면 null 반환)
	 */
	public CocktailDTO fetchById(String cocktailId) {
		if (cocktailId == null || cocktailId.trim().isEmpty()) {
			return null;
		}
		String encodedId = URLEncoder.encode(cocktailId.trim(), StandardCharsets.UTF_8);
		String requestUrl = BASE_URL + "lookup.php?i=" + encodedId;
		String responseBody = sendGetRequest(requestUrl);
		List<CocktailDTO> cocktails = parseCocktails(responseBody);
		return cocktails.isEmpty() ? null : cocktails.get(0);
	}

	/**
	 * 랜덤 칵테일 1건을 조회합니다. (random.php)
	 *
	 * @return 랜덤 칵테일 DTO (응답이 비어 있으면 null 반환)
	 */
	public CocktailDTO fetchRandomCocktail() {
		String requestUrl = BASE_URL + "random.php";
		String responseBody = sendGetRequest(requestUrl);
		List<CocktailDTO> cocktails = parseCocktails(responseBody);
		return cocktails.isEmpty() ? null : cocktails.get(0);
	}

	/**
	 * 알파벳 'a'부터 'z'까지 순회하며 전체 칵테일 목록을 수집합니다.
	 * 외부 API Rate Limit(요청 제한)을 방지하기 위해 각 요청 사이에 300ms 대기합니다.
	 *
	 * @return 수집된 전체 칵테일 DTO 목록
	 */
	public List<CocktailDTO> fetchAllAlphabetCocktails() {
		List<CocktailDTO> allCocktails = new ArrayList<>();

		for (char letter = 'a'; letter <= 'z'; letter++) {
			List<CocktailDTO> cocktails = fetchByFirstLetter(letter);
			allCocktails.addAll(cocktails);

			// 마지막 알파벳('z') 이후에는 불필요한 대기를 생략합니다.
			if (letter < 'z') {
				try {
					Thread.sleep(ALPHABET_REQUEST_DELAY_MS);
				} catch (InterruptedException e) {
					// 인터럽트 상태를 복원하고 안전하게 순회를 중단합니다.
					Thread.currentThread().interrupt();
					break;
				}
			}
		}

		return allCocktails;
	}

	/**
	 * 지정한 URL로 HTTP GET 요청을 보내고 UTF-8 문자열 응답 본문을 반환합니다.
	 *
	 * @param url 요청 대상 URL
	 * @return UTF-8로 디코딩된 응답 본문 문자열
	 */
	private String sendGetRequest(String url) {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.timeout(REQUEST_TIMEOUT)
				.header("Accept", "application/json")
				.header("Accept-Charset", "UTF-8")
				.GET()
				.build();

		try {
			HttpResponse<String> response = httpClient.send(
					request,
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
			);

			if (response.statusCode() != 200) {
				throw new IllegalStateException(
						"TheCocktailDB API 요청 실패 (HTTP " + response.statusCode() + "): " + url
				);
			}

			return response.body();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("TheCocktailDB API 요청이 중단되었습니다: " + url, e);
		} catch (IOException e) {
			throw new IllegalStateException("TheCocktailDB API 통신 중 오류가 발생했습니다: " + url, e);
		}
	}

	/**
	 * Jackson Tree Model(JsonNode)을 사용해 API 응답 JSON 문자열을 CocktailDTO 리스트로 파싱합니다.
	 *
	 * <p><b>[Jackson 파싱 원리]</b><br>
	 * TheCocktailDB 응답은 {@code {"drinks": [ {...}, {...} ]}} 형태이지만,
	 * 검색 결과가 없는 알파벳(예: 'u')의 경우 {@code {"drinks": null}} 또는 문자열 에러를 반환합니다.
	 * 따라서 DTO에 바로 매핑하지 않고 {@code objectMapper.readTree()}로 트리(JsonNode)를 먼저 만든 뒤,
	 * {@code drinks} 노드의 존재 여부·null 여부·배열 여부를 안전하게 검사합니다.</p>
	 *
	 * @param responseBody API에서 받은 원본 JSON 문자열
	 * @return 정규화된 CocktailDTO 리스트 (결과가 없으면 빈 리스트)
	 */
	private List<CocktailDTO> parseCocktails(String responseBody) {
		if (responseBody == null || responseBody.isBlank()) {
			return Collections.emptyList();
		}

		try {
			// 1. JSON 문자열 전체를 트리 구조(JsonNode)로 파싱합니다.
			JsonNode rootNode = objectMapper.readTree(responseBody);

			// 2. 최상위 객체에서 "drinks" 노드를 꺼냅니다.
			JsonNode drinksNode = rootNode.get("drinks");

			// 3. "drinks" 키가 없거나, 값이 null이거나, JSON 배열이 아닌 경우(예: 'u' 검색) 예외 없이 빈 리스트를 반환합니다.
			if (drinksNode == null || drinksNode.isNull() || !drinksNode.isArray()) {
				return Collections.emptyList();
			}

			// 4. 배열 안의 각 칵테일 JSON 객체를 순회하며 CocktailDTO로 변환합니다.
			List<CocktailDTO> cocktails = new ArrayList<>();
			for (JsonNode drinkNode : drinksNode) {
				cocktails.add(parseSingleCocktail(drinkNode));
			}

			return cocktails;
		} catch (JacksonException e) {
			throw new IllegalStateException("TheCocktailDB JSON 응답 파싱 중 오류가 발생했습니다.", e);
		}
	}

	/**
	 * 단일 칵테일 JsonNode를 CocktailDTO로 변환하고,
	 * 1~15번으로 흩어진 재료/계량 필드를 정규화된 List&lt;IngredientDTO&gt;로 묶습니다.
	 *
	 * <p><b>[재료 정규화 원리]</b><br>
	 * 원본 JSON은 {@code strIngredient1 ~ strIngredient15}, {@code strMeasure1 ~ strMeasure15}처럼
	 * 최대 15개의 고정 컬럼으로 펼쳐져 있고 빈 슬롯은 {@code null} 또는 공백 문자열로 채워져 있습니다.
	 * 1부터 15까지 반복하며 재료명이 실제로 존재하는 항목만 골라 {@link IngredientDTO} 리스트에 담고,
	 * 최종 리스트 크기({@code ingredients.size()})를 {@code ingredientCount}에 저장합니다.</p>
	 *
	 * @param drinkNode 개별 칵테일 JSON 객체 노드
	 * @return 정규화가 완료된 CocktailDTO
	 */
	private CocktailDTO parseSingleCocktail(JsonNode drinkNode) {
		CocktailDTO cocktail = new CocktailDTO();

		// 기본 메타데이터 추출 (누락/null 안전 처리)
		cocktail.setCocktailId(getSafeString(drinkNode, "idDrink"));
		cocktail.setName(getSafeString(drinkNode, "strDrink"));
		cocktail.setCategory(getSafeString(drinkNode, "strCategory"));
		cocktail.setAlcoholic(getSafeString(drinkNode, "strAlcoholic"));
		cocktail.setGlass(getSafeString(drinkNode, "strGlass"));
		cocktail.setInstructions(getSafeString(drinkNode, "strInstructions"));
		cocktail.setThumbUrl(getSafeString(drinkNode, "strDrinkThumb"));

		// 1 ~ 15번 슬롯을 순회하며 유효한 재료만 정규화 리스트로 추출
		List<IngredientDTO> ingredients = new ArrayList<>();
		for (int i = 1; i <= MAX_INGREDIENT_SLOTS; i++) {
			String ingredientName = getSafeString(drinkNode, "strIngredient" + i);

			// 재료명이 비어 있거나 공백뿐인 슬롯은 무시하고, 유효한 재료만 추가합니다.
			if (!ingredientName.isEmpty()) {
				// 계량 정보(strMeasure)가 null이거나 공백이면 getSafeString()이 ""를 반환합니다.
				String measure = getSafeString(drinkNode, "strMeasure" + i);
				ingredients.add(new IngredientDTO(ingredientName, measure));
			}
		}

		// 정규화된 재료 목록과 유효 재료 개수 저장 (난이도 계산의 기준이 됩니다.)
		cocktail.setIngredients(ingredients);
		cocktail.setIngredientCount(ingredients.size());

		return cocktail;
	}

	/**
	 * JsonNode에서 지정한 키의 문자열 값을 안전하게 추출합니다.
	 * 키가 존재하지 않거나 JSON null인 경우 NullPointerException 없이 빈 문자열("")을 반환하며,
	 * 값이 있으면 앞뒤 공백을 제거(trim)해 반환합니다.
	 *
	 * @param node 대상 JsonNode
	 * @param key  추출할 JSON 필드명
	 * @return 앞뒤 공백이 제거된 문자열 (없거나 null이면 "")
	 */
	private String getSafeString(JsonNode node, String key) {
		if (node == null) {
			return "";
		}
		JsonNode valueNode = node.get(key);
		if (valueNode == null || valueNode.isNull()) {
			return "";
		}
		// Jackson 3의 표준 문자열 변환 메서드 asString("")을 사용하여 안전하게 문자열을 얻습니다.
		String text = valueNode.asString("");
		return (text == null) ? "" : text.trim();
	}
}

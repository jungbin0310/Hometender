package com.hometender.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 칵테일 목록 검색 API의 페이징 응답 형식을 표준화하는 DTO 클래스입니다.
 *
 * <p>Spring Data의 {@code Page<Cocktail>} 엔티티 객체를 컨트롤러에서 그대로 노출하지 않고,
 * 프론트엔드가 바로 사용하기 쉬운 1-based 페이지 번호와 DTO 목록만 담아 JSON으로 직렬화합니다.</p>
 */
public class CocktailPageResponseDTO {

	/** 현재 페이지에 포함된 칵테일 DTO 목록 */
	private List<CocktailDTO> content = new ArrayList<>();

	/** 현재 페이지 번호 (사용자 친화적인 1-based) */
	private int page;

	/** 페이지당 표시 건수 */
	private int pageSize;

	/** 전체 검색 결과 건수 */
	private long totalElements;

	/** 전체 페이지 수 */
	private int totalPages;

	/** 이전 페이지 존재 여부 */
	private boolean hasPrevious;

	/** 다음 페이지 존재 여부 */
	private boolean hasNext;

	/**
	 * 기본 생성자
	 */
	public CocktailPageResponseDTO() {
	}

	/**
	 * 전체 필드를 초기화하는 생성자
	 *
	 * @param content       현재 페이지 칵테일 DTO 목록
	 * @param page          현재 페이지 번호 (1-based)
	 * @param pageSize      페이지당 건수
	 * @param totalElements 전체 건수
	 * @param totalPages    전체 페이지 수
	 * @param hasPrevious   이전 페이지 여부
	 * @param hasNext       다음 페이지 여부
	 */
	public CocktailPageResponseDTO(
			List<CocktailDTO> content,
			int page,
			int pageSize,
			long totalElements,
			int totalPages,
			boolean hasPrevious,
			boolean hasNext) {
		this.content = (content != null) ? content : new ArrayList<>();
		this.page = page;
		this.pageSize = pageSize;
		this.totalElements = totalElements;
		this.totalPages = totalPages;
		this.hasPrevious = hasPrevious;
		this.hasNext = hasNext;
	}

	public List<CocktailDTO> getContent() {
		return content;
	}

	public void setContent(List<CocktailDTO> content) {
		this.content = (content != null) ? content : new ArrayList<>();
	}

	public int getPage() {
		return page;
	}

	public void setPage(int page) {
		this.page = page;
	}

	public int getPageSize() {
		return pageSize;
	}

	public void setPageSize(int pageSize) {
		this.pageSize = pageSize;
	}

	public long getTotalElements() {
		return totalElements;
	}

	public void setTotalElements(long totalElements) {
		this.totalElements = totalElements;
	}

	public int getTotalPages() {
		return totalPages;
	}

	public void setTotalPages(int totalPages) {
		this.totalPages = totalPages;
	}

	public boolean isHasPrevious() {
		return hasPrevious;
	}

	public void setHasPrevious(boolean hasPrevious) {
		this.hasPrevious = hasPrevious;
	}

	public boolean isHasNext() {
		return hasNext;
	}

	public void setHasNext(boolean hasNext) {
		this.hasNext = hasNext;
	}
}

package egovframework.civicflow.complaint.service;

import java.util.Set;

import egovframework.civicflow.common.PageSearchVO;

/**
 * 민원 목록의 검색 조건.
 * 요청 파라미터가 이 VO에 바인딩되므로, setter에서 허용된 값만 받도록 정리한다.
 */
public class ComplaintSearchVO extends PageSearchVO {

	private static final long serialVersionUID = 1L;

	private static final Set<String> STATUS_CODES = Set.of(
			"RECEIVED", "ASSIGNED", "IN_PROGRESS", "COMPLETED", "REJECTED", "CANCELED");

	/** 상태 필터 (빈 값이면 전체) */
	private String searchStatus = "";

	/** 분류 필터 (빈 값이면 전체) */
	private String searchCategory = "";

	/** 제목 검색어 */
	private String searchKeyword = "";

	/**
	 * 등록한 민원인으로 범위 제한 (BR-02). 로그인 단계에서 컨트롤러가 설정한다.
	 * 요청 파라미터로는 받지 않는다. (컨트롤러의 @InitBinder에서 차단)
	 */
	private Long requesterId;

	/** 배정된 담당자로 범위 제한 (BR-02). 로그인 단계에서 컨트롤러가 설정한다. */
	private Long officerId;

	public String getSearchStatus() {
		return searchStatus;
	}

	public void setSearchStatus(String searchStatus) {
		this.searchStatus = (searchStatus != null && STATUS_CODES.contains(searchStatus)) ? searchStatus : "";
	}

	public String getSearchCategory() {
		return searchCategory;
	}

	public void setSearchCategory(String searchCategory) {
		this.searchCategory = (searchCategory != null && searchCategory.matches("[A-Z0-9_]{1,30}")) ? searchCategory : "";
	}

	public String getSearchKeyword() {
		return searchKeyword;
	}

	public void setSearchKeyword(String searchKeyword) {
		if (searchKeyword == null) {
			this.searchKeyword = "";
			return;
		}
		String trimmed = searchKeyword.trim();
		this.searchKeyword = trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
	}

	public Long getRequesterId() {
		return requesterId;
	}

	public void setRequesterId(Long requesterId) {
		this.requesterId = requesterId;
	}

	public Long getOfficerId() {
		return officerId;
	}

	public void setOfficerId(Long officerId) {
		this.officerId = officerId;
	}

}

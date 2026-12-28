package egovframework.civicflow.user.service;

import java.util.Set;

import egovframework.civicflow.common.PageSearchVO;

/**
 * 사용자 목록의 검색 조건(역할, 상태, 키워드)과 페이지 정보.
 * 요청 값이 그대로 SQL 조건에 쓰이지 않도록 값을 받는 즉시 허용된 값만 남긴다.
 */
public class UserSearchVO extends PageSearchVO {

	private static final long serialVersionUID = 1L;

	private static final Set<String> ROLES = Set.of("CITIZEN", "OFFICER", "ADMIN");

	/** 상태: ACTIVE(사용), INACTIVE(비활성), LOCKED(잠김). 비활성이 잠김보다 우선한다. */
	private static final Set<String> STATUSES = Set.of("ACTIVE", "INACTIVE", "LOCKED");

	private static final int MAX_KEYWORD_LENGTH = 50;

	/** 역할 (CITIZEN, OFFICER, ADMIN). 빈 값이면 전체 */
	private String searchRole = "";

	/** 상태 (ACTIVE, INACTIVE, LOCKED). 빈 값이면 전체 */
	private String searchStatus = "";

	/** 아이디, 이름, 이메일에서 찾을 글자. 빈 값이면 전체 */
	private String searchKeyword = "";

	public String getSearchRole() {
		return searchRole;
	}

	public void setSearchRole(String searchRole) {
		this.searchRole = (searchRole != null && ROLES.contains(searchRole)) ? searchRole : "";
	}

	public String getSearchStatus() {
		return searchStatus;
	}

	public void setSearchStatus(String searchStatus) {
		this.searchStatus = (searchStatus != null && STATUSES.contains(searchStatus)) ? searchStatus : "";
	}

	public String getSearchKeyword() {
		return searchKeyword;
	}

	public void setSearchKeyword(String searchKeyword) {
		String trimmed = (searchKeyword == null) ? "" : searchKeyword.trim();
		this.searchKeyword = (trimmed.length() > MAX_KEYWORD_LENGTH) ? trimmed.substring(0, MAX_KEYWORD_LENGTH) : trimmed;
	}

	/**
	 * LIKE 검색용 글자. 키워드 안의 %, _ 는 '아무 글자'가 아니라 그 글자 그대로 찾도록 !로 이스케이프한다. (SQL에서 ESCAPE '!')
	 * 이스케이프하지 않으면 %만 입력해도 모든 사용자가 검색된다.
	 */
	public String getKeywordPattern() {
		return searchKeyword.replace("!", "!!").replace("%", "!%").replace("_", "!_");
	}

}

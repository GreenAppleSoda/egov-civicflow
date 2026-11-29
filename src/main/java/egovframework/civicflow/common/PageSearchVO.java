package egovframework.civicflow.common;

import java.io.Serializable;

/**
 * 목록 화면의 페이징 값을 담는 공통 VO.
 * 템플릿의 SampleDefaultVO에서 페이징 부분만 가져온 것이며, 검색 조건은 각 도메인의 검색 VO가 가진다.
 */
public class PageSearchVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 현재 페이지 (1부터 시작) */
	private int pageIndex = 1;

	/** 한 페이지에 보여 줄 행 수 */
	private int pageUnit = 10;

	/** 화면에 보여 줄 페이지 번호 개수 */
	private int pageSize = 10;

	/** SQL OFFSET 값 (0부터 시작) */
	private int firstIndex = 0;

	/** 마지막 행 위치 */
	private int lastIndex = 0;

	/** SQL LIMIT 값 */
	private int recordCountPerPage = 10;

	public int getPageIndex() {
		return pageIndex;
	}

	public void setPageIndex(int pageIndex) {
		if (pageIndex < 1) {
			this.pageIndex = 1;
		} else if (pageIndex > 10000) {
			this.pageIndex = 10000;
		} else {
			this.pageIndex = pageIndex;
		}
	}

	public int getPageUnit() {
		return pageUnit;
	}

	public void setPageUnit(int pageUnit) {
		this.pageUnit = pageUnit;
	}

	public int getPageSize() {
		return pageSize;
	}

	public void setPageSize(int pageSize) {
		this.pageSize = pageSize;
	}

	public int getFirstIndex() {
		return firstIndex;
	}

	public void setFirstIndex(int firstIndex) {
		this.firstIndex = firstIndex;
	}

	public int getLastIndex() {
		return lastIndex;
	}

	public void setLastIndex(int lastIndex) {
		this.lastIndex = lastIndex;
	}

	public int getRecordCountPerPage() {
		return recordCountPerPage;
	}

	public void setRecordCountPerPage(int recordCountPerPage) {
		this.recordCountPerPage = recordCountPerPage;
	}

}

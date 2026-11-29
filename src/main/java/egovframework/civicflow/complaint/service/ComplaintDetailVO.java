package egovframework.civicflow.complaint.service;

import lombok.Getter;
import lombok.Setter;

/** 민원 상세. 목록의 기본 정보(ComplaintVO)에 본문과 일시를 더한 것이다. */
@Getter
@Setter
public class ComplaintDetailVO extends ComplaintVO {

	private static final long serialVersionUID = 1L;

	/** 민원 내용 */
	private String content;

	/** 접수 일시 (yyyy-MM-dd HH:mm) */
	private String createdDateTime;

	/** 종결 일시 (완료, 반려, 취소일 때만 값이 있다) */
	private String closedDateTime;

}

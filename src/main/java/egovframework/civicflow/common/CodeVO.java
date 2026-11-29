package egovframework.civicflow.common;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 공통코드 한 건 (code 테이블의 행). 화면의 선택 목록(분류, 상태)에 쓴다. */
@Getter
@Setter
public class CodeVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 코드 그룹 (예: COMPLAINT_CATEGORY) */
	private String groupCode;

	/** 코드 값 (예: ROAD) */
	private String code;

	/** 화면 표시 이름 (예: 도로·교통) */
	private String codeName;

	/** 정렬 순서 */
	private int sortOrder;

}

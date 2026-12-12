package egovframework.civicflow.stat.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 일별 통계 한 줄. 화면의 일별 표와 기간 합계에 쓴다. */
@Getter
@Setter
public class StatDailyVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 집계 일자 (yyyy-MM-dd). 합계 줄에는 "합계"를 담는다. */
	private String statDate;

	/** 접수 건수: 그날 등록된 민원 */
	private int receivedCnt;

	/** 완료 건수: 그날 완료로 종결된 민원 */
	private int completedCnt;

	/** 반려 건수: 그날 반려로 종결된 민원 */
	private int rejectedCnt;

	/** 취소 건수: 그날 취소로 종결된 민원 */
	private int canceledCnt;

}

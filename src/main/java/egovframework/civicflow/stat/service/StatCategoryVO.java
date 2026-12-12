package egovframework.civicflow.stat.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 민원 분류별 통계 한 줄 (선택한 기간의 합계). */
@Getter
@Setter
public class StatCategoryVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String categoryCode;
	private String categoryName;
	private int receivedCnt;
	private int completedCnt;
	private int rejectedCnt;
	private int canceledCnt;

}

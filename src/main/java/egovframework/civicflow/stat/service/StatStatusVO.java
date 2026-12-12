package egovframework.civicflow.stat.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 현재 상태별 민원 건수 한 줄. 집계 배치와 무관하게 민원 테이블에서 바로 센다. */
@Getter
@Setter
public class StatStatusVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String status;
	private String statusName;
	private int cnt;

}

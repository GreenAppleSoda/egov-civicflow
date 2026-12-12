package egovframework.civicflow.stat.service;

import java.time.LocalDate;
import java.util.List;

public interface StatService {

	/**
	 * 일별 통계를 집계한다. (BT-01)
	 * 기간의 각 날짜마다 기존 집계를 지우고 민원 테이블에서 다시 센다. 같은 기간을 다시 실행해도 결과가 같다.
	 * 기간 전체가 한 트랜잭션이라 도중에 실패하면 전부 취소된다.
	 * @param from - 시작 날짜 (포함)
	 * @param to - 끝 날짜 (포함)
	 * @return 집계한 일수
	 */
	int aggregateRange(LocalDate from, LocalDate to) throws Exception;

	/**
	 * 처리 기한이 지난 진행 중 민원(접수, 배정, 처리중)에 기한 초과를 표시한다. (BT-02)
	 * @return 새로 표시한 건수
	 */
	int markOverdue() throws Exception;

	/** 기간의 일별 통계 (분류를 지정하면 그 분류만). 날짜 내림차순 */
	List<StatDailyVO> selectDailyList(LocalDate start, LocalDate end, String categoryCode) throws Exception;

	/** 기간의 분류별 통계 (분류를 지정하면 그 분류만). 건수가 없는 분류도 0으로 나온다. */
	List<StatCategoryVO> selectCategoryList(LocalDate start, LocalDate end, String categoryCode) throws Exception;

	/** 현재 상태별 민원 건수 (상태 6개, 없는 상태는 0) */
	List<StatStatusVO> selectStatusCounts() throws Exception;

	/** 기한 초과로 표시된 진행 중 민원 건수 */
	int selectOverdueCount() throws Exception;

	/** 가장 최근에 집계된 날짜 (yyyy-MM-dd). 집계한 적이 없으면 null */
	String selectLastStatDate() throws Exception;

	/** 가장 최근에 집계한 시각 (yyyy-MM-dd HH:mm). 집계한 적이 없으면 null */
	String selectLastStatTime() throws Exception;

}

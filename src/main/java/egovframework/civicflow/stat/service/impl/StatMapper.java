package egovframework.civicflow.stat.service.impl;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.egovframe.rte.psl.dataaccess.mapper.EgovMapper;

import egovframework.civicflow.stat.service.StatCategoryVO;
import egovframework.civicflow.stat.service.StatDailyVO;
import egovframework.civicflow.stat.service.StatStatusVO;

/** 통계 데이터 처리 매퍼. SQL은 Stat_SQL.xml에 있다. 날짜는 yyyy-MM-dd 문자열로 주고받는다. */
@EgovMapper("statMapper")
public interface StatMapper {

	/** 그 날짜의 집계를 모두 지운다. (다시 집계하기 전에 호출) */
	int deleteStatDaily(@Param("statDate") String statDate);

	/** 그 날짜의 접수, 완료, 반려, 취소 건수를 분류별로 세어 저장한다. */
	int insertStatDaily(@Param("statDate") String statDate);

	/**
	 * 건수가 없는 날도 사용 중인 분류마다 0건짜리 줄을 만든다. (insertStatDaily 다음에 호출)
	 * 이렇게 해야 일별 표의 날짜가 끊기지 않고, 마지막 집계 일자가 실제로 집계한 날을 가리킨다.
	 */
	int insertStatDailyZero(@Param("statDate") String statDate);

	/** 기한이 지난 진행 중 민원에 기한 초과를 표시한다. 바뀐 행 수를 돌려준다. */
	int updateOverdue();

	List<StatDailyVO> selectStatDailyList(@Param("startDate") String startDate, @Param("endDate") String endDate,
			@Param("categoryCode") String categoryCode);

	List<StatCategoryVO> selectStatCategoryList(@Param("startDate") String startDate, @Param("endDate") String endDate,
			@Param("categoryCode") String categoryCode);

	List<StatStatusVO> selectStatusCounts();

	int selectOverdueCount();

	String selectLastStatDate();

	String selectLastStatTime();

}

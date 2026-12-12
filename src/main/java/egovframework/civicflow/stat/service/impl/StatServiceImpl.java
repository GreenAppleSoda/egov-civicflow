package egovframework.civicflow.stat.service.impl;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.egovframe.rte.fdl.cmmn.EgovAbstractServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import egovframework.civicflow.stat.service.StatCategoryVO;
import egovframework.civicflow.stat.service.StatDailyVO;
import egovframework.civicflow.stat.service.StatPeriod;
import egovframework.civicflow.stat.service.StatService;
import egovframework.civicflow.stat.service.StatStatusVO;
import jakarta.annotation.Resource;

@Service("statService")
public class StatServiceImpl extends EgovAbstractServiceImpl implements StatService {

	@Resource(name = "statMapper")
	private StatMapper statMapper;

	/**
	 * 일별 통계 집계. 날짜마다 '지우고 다시 세는' 방식이라 몇 번을 실행해도 결과가 같다. (멱등)
	 * 지우지 않고 덮어쓰기만 하면, 민원의 분류가 바뀌어 더 이상 해당 없는 분류 줄이 예전 숫자로 남기 때문이다.
	 * 활동이 없는 날도 사용 중인 분류마다 0건 줄을 만들어서, 집계한 날은 항상 행이 남는다.
	 * 기간 전체를 한 트랜잭션으로 묶어서, 도중에 실패하면 지운 것까지 되돌아간다.
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public int aggregateRange(LocalDate from, LocalDate to) throws Exception {
		if (from == null || to == null || from.isAfter(to)) {
			throw new IllegalArgumentException("집계 기간이 올바르지 않습니다.");
		}
		long days = ChronoUnit.DAYS.between(from, to) + 1;
		if (days > StatPeriod.MAX_DAYS) {
			throw new IllegalArgumentException("한 번에 집계할 수 있는 기간은 최대 " + StatPeriod.MAX_DAYS + "일입니다.");
		}
		for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
			statMapper.deleteStatDaily(day.toString());
			statMapper.insertStatDaily(day.toString());
			statMapper.insertStatDailyZero(day.toString());
		}
		return (int) days;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int markOverdue() throws Exception {
		return statMapper.updateOverdue();
	}

	@Override
	public List<StatDailyVO> selectDailyList(LocalDate start, LocalDate end, String categoryCode) throws Exception {
		return statMapper.selectStatDailyList(start.toString(), end.toString(), categoryCode);
	}

	@Override
	public List<StatCategoryVO> selectCategoryList(LocalDate start, LocalDate end, String categoryCode) throws Exception {
		return statMapper.selectStatCategoryList(start.toString(), end.toString(), categoryCode);
	}

	@Override
	public List<StatStatusVO> selectStatusCounts() throws Exception {
		return statMapper.selectStatusCounts();
	}

	@Override
	public int selectOverdueCount() throws Exception {
		return statMapper.selectOverdueCount();
	}

	@Override
	public String selectLastStatDate() throws Exception {
		return statMapper.selectLastStatDate();
	}

	@Override
	public String selectLastStatTime() throws Exception {
		return statMapper.selectLastStatTime();
	}

}

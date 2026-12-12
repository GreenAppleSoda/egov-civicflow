package egovframework.civicflow.stat.batch;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import egovframework.civicflow.stat.service.StatService;
import jakarta.annotation.Resource;

/**
 * 정기 배치 (BT-01, BT-02). 매일 새벽에 실행된다.
 * - 00:05 기한 초과 표시 (BT-02)
 * - 00:10 일별 통계 집계 (BT-01): 어제까지 최근 7일을 다시 집계한다.
 *
 * 최근 7일을 매번 다시 집계하는 이유: 접수 상태인 민원은 며칠 뒤에도 분류를 수정할 수 있어서,
 * 어제 이전 날짜의 접수 건수가 나중에 달라질 수 있기 때문이다. 집계는 몇 번을 실행해도 결과가 같다.
 *
 * 실행 시각은 batch.stat.cron, batch.overdue.cron 으로 바꿀 수 있고, batch.enabled=false 로 끌 수 있다.
 * 배치가 실패해도 다른 배치와 다음 실행에는 영향이 없도록 예외는 로그로 남기고 삼킨다.
 */
@Component
@ConditionalOnProperty(name = "batch.enabled", havingValue = "true", matchIfMissing = true)
public class StatBatchScheduler {

	private static final Logger LOGGER = LoggerFactory.getLogger(StatBatchScheduler.class);

	/** 한 번 실행할 때 다시 집계하는 일수 (어제 포함) */
	public static final int RECOMPUTE_DAYS = 7;

	@Resource(name = "statService")
	private StatService statService;

	private Clock clock = Clock.system(ZoneId.of("Asia/Seoul"));

	/** 시각을 고정해서 테스트할 수 있게 한다. */
	public void setClock(Clock clock) {
		this.clock = clock;
	}

	@Scheduled(cron = "${batch.overdue.cron:0 5 0 * * *}", zone = "Asia/Seoul")
	public void markOverdue() {
		try {
			int count = statService.markOverdue();
			LOGGER.info("[BT-02] 기한 초과 표시 완료: {}건", count);
		} catch (Exception e) {
			LOGGER.error("[BT-02] 기한 초과 표시 실패", e);
		}
	}

	@Scheduled(cron = "${batch.stat.cron:0 10 0 * * *}", zone = "Asia/Seoul")
	public void aggregateDaily() {
		LocalDate yesterday = LocalDate.now(clock).minusDays(1);
		LocalDate from = yesterday.minusDays(RECOMPUTE_DAYS - 1);
		try {
			int days = statService.aggregateRange(from, yesterday);
			LOGGER.info("[BT-01] 일별 통계 집계 완료: {} ~ {} ({}일)", from, yesterday, days);
		} catch (Exception e) {
			LOGGER.error("[BT-01] 일별 통계 집계 실패: {} ~ {}", from, yesterday, e);
		}
	}

}

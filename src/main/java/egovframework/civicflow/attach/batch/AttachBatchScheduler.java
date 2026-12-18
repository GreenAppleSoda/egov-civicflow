package egovframework.civicflow.attach.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import egovframework.civicflow.attach.service.AttachService;
import jakarta.annotation.Resource;

/**
 * 첨부파일 정리 배치 (BT-03). 매일 03:30에 저장 폴더에서 DB에 없는 파일(고아 파일)을 지운다.
 *
 * 고아 파일은 등록이나 수정이 도중에 실패한 경우, 서버가 중간에 꺼진 경우 등에 생길 수 있다.
 * 기본적으로는 실패 시 바로 지우도록 만들어 두었고, 이 배치는 그래도 남은 것을 치우는 안전장치다.
 *
 * 실행 시각은 batch.attach.cron, 지우기 전에 기다리는 시간은 batch.attach.min-age-hours(기본 24시간)로 바꿀 수 있고,
 * batch.enabled=false 로 끌 수 있다. 실패해도 예외는 로그로 남기고 삼켜서 다른 배치에 영향을 주지 않는다.
 */
@Component
@ConditionalOnProperty(name = "batch.enabled", havingValue = "true", matchIfMissing = true)
public class AttachBatchScheduler {

	private static final Logger LOGGER = LoggerFactory.getLogger(AttachBatchScheduler.class);

	@Resource(name = "attachService")
	private AttachService attachService;

	@Scheduled(cron = "${batch.attach.cron:0 30 3 * * *}", zone = "Asia/Seoul")
	public void cleanupOrphanFiles() {
		try {
			int count = attachService.cleanupOrphanFiles();
			LOGGER.info("[BT-03] 첨부파일 정리 완료: 고아 파일 {}개 삭제", count);
		} catch (Exception e) {
			LOGGER.error("[BT-03] 첨부파일 정리 실패", e);
		}
	}

}

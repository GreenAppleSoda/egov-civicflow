package egovframework.civicflow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 배치 설정. @Scheduled가 붙은 메서드(StatBatchScheduler)를 정해진 시각에 실행하게 한다.
 * 배치를 끄려면 application.properties에 batch.enabled=false 를 넣는다.
 */
@Configuration
@EnableScheduling
public class EgovConfigBatch {

}

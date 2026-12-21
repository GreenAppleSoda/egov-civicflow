package egovframework.civicflow.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

/**
 * 로그인 결과 이벤트를 받아 실패 횟수를 기록한다. (SR-07)
 * Spring Security가 인증을 마치면 성공/실패 이벤트를 발행한다.
 * - 비밀번호가 틀리면(BadCredentials) 실패 1회를 기록한다. 없는 아이디도 같은 이벤트로 오지만 DB에서는 아무 행도 바뀌지 않는다.
 * - 잠긴 계정(Locked), 비활성 계정(Disabled)의 시도는 다른 종류의 이벤트라서 횟수에 더하지 않는다.
 * 기록에 실패해도(예: DB 오류) 로그인 흐름을 깨지 않도록 예외는 로그로 남기고 삼킨다.
 */
@Component
public class LoginAttemptListener {

	private static final Logger LOGGER = LoggerFactory.getLogger(LoginAttemptListener.class);

	@Resource(name = "loginAttemptService")
	private LoginAttemptService loginAttemptService;

	@EventListener
	public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
		try {
			loginAttemptService.recordFailure(event.getAuthentication().getName());
		} catch (RuntimeException e) {
			LOGGER.error("로그인 실패 횟수를 기록하지 못했습니다.", e);
		}
	}

	@EventListener
	public void onSuccess(AuthenticationSuccessEvent event) {
		try {
			loginAttemptService.recordSuccess(event.getAuthentication().getName());
		} catch (RuntimeException e) {
			LOGGER.error("로그인 실패 횟수를 초기화하지 못했습니다.", e);
		}
	}

}

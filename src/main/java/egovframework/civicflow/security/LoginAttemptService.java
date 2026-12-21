package egovframework.civicflow.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import egovframework.civicflow.user.service.impl.UserMapper;
import jakarta.annotation.Resource;

/**
 * 로그인 시도 제한 (SR-07). 연속으로 maxFailures번 실패하면 lockMinutes분 동안 계정을 잠근다.
 * 기본값은 5회, 15분이고, application.properties의 security.login.max-failures, security.login.lock-minutes로 바꿀 수 있다.
 *
 * - 실제 횟수 증가와 잠금은 DB의 UPDATE 한 문장이 처리한다. (동시에 시도해도 횟수가 어긋나지 않는다.)
 * - 잠긴 계정은 Spring Security가 비밀번호를 비교하기 전에 거절하므로, 잠긴 동안에는 맞는 비밀번호도 통하지 않고 횟수도 늘지 않는다.
 * - 없는 아이디로 실패해도 아무 행도 바뀌지 않는다. (오류 없이 지나간다.)
 */
@Service("loginAttemptService")
public class LoginAttemptService {

	@Resource(name = "userMapper")
	private UserMapper userMapper;

	@Value("${security.login.max-failures:5}")
	private int maxFailures = 5;

	@Value("${security.login.lock-minutes:15}")
	private int lockMinutes = 15;

	public int getMaxFailures() {
		return maxFailures;
	}

	public int getLockMinutes() {
		return lockMinutes;
	}

	/** 비밀번호가 틀려서 로그인에 실패했다. */
	public void recordFailure(String loginId) {
		if (isUsable(loginId)) {
			userMapper.updateLoginFailure(loginId, maxFailures, lockMinutes);
		}
	}

	/** 로그인에 성공했다. 쌓인 실패 횟수와 남은 잠금을 지운다. */
	public void recordSuccess(String loginId) {
		if (isUsable(loginId)) {
			userMapper.resetLoginFailure(loginId);
		}
	}

	/** 비어 있거나, 컬럼 길이(30자)를 넘어서 존재할 수 없는 아이디는 DB에 보내지 않는다. */
	private boolean isUsable(String loginId) {
		return loginId != null && !loginId.isBlank() && loginId.length() <= 30;
	}

}

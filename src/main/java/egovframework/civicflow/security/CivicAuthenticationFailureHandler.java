package egovframework.civicflow.security;

import java.io.IOException;

import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 실패 시 로그인 화면으로 돌려보낸다. 잠긴 계정(SR-07)은 안내 문구가 다르므로 사유를 구분해서 알려 준다.
 * - 잠김: /login.do?error=locked
 * - 그 외(비밀번호 오류, 없는 아이디, 비활성 계정): /login.do?error=failed
 *   아이디가 없는지, 비밀번호가 틀렸는지, 비활성인지는 구분하지 않는다. (계정 존재 여부 노출 방지)
 */
public class CivicAuthenticationFailureHandler implements AuthenticationFailureHandler {

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		String reason = (exception instanceof LockedException) ? "locked" : "failed";
		response.sendRedirect(request.getContextPath() + "/login.do?error=" + reason);
	}

}

package egovframework.civicflow.security;

import java.io.IOException;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 실패 시 로그인 화면으로 돌려보낸다. 사유에 따라 안내 문구가 다르므로 사유를 구분해서 알려 준다.
 * - 잠김: /login.do?error=locked (SR-07. 비밀번호를 비교하기 전에 확인하므로, 맞는 비밀번호도 거절된다.)
 * - 비활성: /login.do?error=disabled (CivicAuthenticationProvider가 비밀번호가 맞은 뒤에만 확인하므로,
 *   이 사유는 비밀번호를 아는 사람에게만 보인다.)
 * - 그 외(비밀번호 오류, 없는 아이디): /login.do?error=failed
 *   아이디가 없는지, 비밀번호가 틀렸는지는 구분하지 않는다. (계정 존재 여부 노출 방지)
 */
public class CivicAuthenticationFailureHandler implements AuthenticationFailureHandler {

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		String reason;
		if (exception instanceof LockedException) {
			reason = "locked";
		} else if (exception instanceof DisabledException) {
			reason = "disabled";
		} else {
			reason = "failed";
		}
		response.sendRedirect(request.getContextPath() + "/login.do?error=" + reason);
	}

}

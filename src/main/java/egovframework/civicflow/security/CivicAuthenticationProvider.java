package egovframework.civicflow.security;

import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsChecker;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 로그인 인증기. 계정 상태를 확인하는 순서를 Spring Security 기본값에서 바꾼다.
 *
 * 기본 순서: 사용자 조회 -> [잠김, 비활성, 만료 확인] -> 비밀번호 비교
 *   비활성을 비밀번호보다 먼저 확인하면, 비밀번호를 모르는 사람이 아무 비밀번호로나 남의 아이디를 입력해 봐도
 *   "비활성 계정"이라는 사실이 드러난다.
 *
 * 이 인증기의 순서: 사용자 조회 -> [잠김, 만료 확인] -> 비밀번호 비교 -> [비활성, 비밀번호 만료 확인]
 *   - 잠김(SR-07)은 비밀번호를 비교하기 전에 확인한다. 그래야 잠긴 동안에는 비밀번호를 계속 대입해 볼 수 없다.
 *   - 비활성은 비밀번호가 맞은 뒤에 확인한다. 정당한 사용자(비밀번호를 아는 사람)에게만 "비활성화된 계정"이라고
 *     알려 주므로, 비밀번호를 잊었다고 착각해 재설정을 시도하며 헤매는 일이 없고, 비밀번호를 모르는 사람에게는
 *     계정이 있는지 없는지, 비활성인지 알려지지 않는다. (비활성 계정에 틀린 비밀번호를 넣으면 일반 실패 안내와 같다.)
 */
public class CivicAuthenticationProvider extends DaoAuthenticationProvider {

	public CivicAuthenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
		setUserDetailsService(userDetailsService);
		setPasswordEncoder(passwordEncoder);
		setPreAuthenticationChecks(new PreChecks());
		setPostAuthenticationChecks(new PostChecks());
	}

	/** 비밀번호를 비교하기 전의 확인: 잠긴 계정, 만료된 계정 */
	public static class PreChecks implements UserDetailsChecker {
		@Override
		public void check(UserDetails user) {
			if (!user.isAccountNonLocked()) {
				throw new LockedException("계정이 잠겨 있습니다.");
			}
			if (!user.isAccountNonExpired()) {
				throw new AccountExpiredException("계정이 만료되었습니다.");
			}
		}
	}

	/** 비밀번호가 맞은 뒤의 확인: 비활성 계정, 만료된 비밀번호 */
	public static class PostChecks implements UserDetailsChecker {
		@Override
		public void check(UserDetails user) {
			if (!user.isEnabled()) {
				throw new DisabledException("비활성화된 계정입니다.");
			}
			if (!user.isCredentialsNonExpired()) {
				throw new CredentialsExpiredException("비밀번호가 만료되었습니다.");
			}
		}
	}

}

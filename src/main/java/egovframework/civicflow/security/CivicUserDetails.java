package egovframework.civicflow.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * 로그인한 사용자 정보. 세션에 저장되며 컨트롤러에서 @AuthenticationPrincipal로 받는다.
 * 비밀번호 해시는 인증이 끝나면 지운다. (CredentialsContainer)
 */
public class CivicUserDetails implements UserDetails, CredentialsContainer {

	private static final long serialVersionUID = 1L;

	private static final Map<String, String> ROLE_NAMES = Map.of(
			"CITIZEN", "민원인", "OFFICER", "담당자", "ADMIN", "관리자");

	private final Long userId;
	private final String loginId;
	private final String userName;
	private final String role;
	private final boolean enabled;
	private final boolean accountNonLocked;
	private String passwordHash;

	public CivicUserDetails(Long userId, String loginId, String passwordHash, String userName, String role, boolean enabled) {
		this(userId, loginId, passwordHash, userName, role, enabled, true);
	}

	/** accountNonLocked가 false이면 연속 로그인 실패로 잠긴 계정이다. (SR-07) */
	public CivicUserDetails(Long userId, String loginId, String passwordHash, String userName, String role,
			boolean enabled, boolean accountNonLocked) {
		this.accountNonLocked = accountNonLocked;
		this.userId = userId;
		this.loginId = loginId;
		this.passwordHash = passwordHash;
		this.userName = userName;
		this.role = role;
		this.enabled = enabled;
	}

	public Long getUserId() {
		return userId;
	}

	public String getUserName() {
		return userName;
	}

	/** CITIZEN / OFFICER / ADMIN */
	public String getRole() {
		return role;
	}

	/** 화면 표시용 역할 이름 (민원인, 담당자, 관리자) */
	public String getRoleName() {
		return ROLE_NAMES.getOrDefault(role, role);
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		// Spring Security의 hasRole("ADMIN")은 "ROLE_ADMIN" 권한을 찾는다.
		return List.of(new SimpleGrantedAuthority("ROLE_" + role));
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return loginId;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	/** 연속 로그인 실패로 잠긴 계정이면 false. Spring Security는 비밀번호를 비교하기 전에 이것부터 확인한다. */
	@Override
	public boolean isAccountNonLocked() {
		return accountNonLocked;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	/** 비활성(use_yn = N) 계정은 로그인할 수 없다. */
	@Override
	public boolean isEnabled() {
		return enabled;
	}

	@Override
	public void eraseCredentials() {
		this.passwordHash = null;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof CivicUserDetails other && Objects.equals(loginId, other.loginId);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(loginId);
	}

}

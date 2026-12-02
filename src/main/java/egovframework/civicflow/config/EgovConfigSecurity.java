package egovframework.civicflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 인증(로그인) 설정 (FR-C-01, SR-01, SR-02, SR-04).
 * - 로그인하지 않으면 정적 파일과 로그인 화면 외에는 접근할 수 없다.
 * - 비밀번호는 BCrypt 해시로 비교한다. (users.password_hash)
 * - CSRF 보호가 켜져 있다. POST 폼은 th:action을 써야 토큰이 자동으로 들어간다.
 * 역할별 접근 제어(BR-02)는 다음 단계에서 추가한다.
 */
@Configuration
@EnableWebSecurity
public class EgovConfigSecurity {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				// 화면 꾸미기용 정적 파일 (EgovConfigWeb의 리소스 핸들러와 같은 범위)
				.requestMatchers("/css/**", "/js/**", "/images/**", "/img/**", "/favicon.ico", "/.well-known/**").permitAll()
				// 로그인 화면, 오류 화면
				.requestMatchers("/login.do", "/error").permitAll()
				// 나머지는 로그인 필요
				.anyRequest().authenticated())
			.formLogin(form -> form
				.loginPage("/login.do")
				.loginProcessingUrl("/login.do")
				.usernameParameter("loginId")
				.passwordParameter("password")
				// 로그인 전에 가려던 주소가 있으면 그곳으로, 없으면 민원 목록으로 이동한다.
				.defaultSuccessUrl("/complaint/list.do")
				.failureUrl("/login.do?error")
				.permitAll())
			.logout(logout -> logout
				// CSRF 보호 때문에 로그아웃은 POST로 요청한다. (화면의 로그아웃 버튼이 폼으로 보낸다.)
				.logoutUrl("/logout.do")
				.logoutSuccessUrl("/login.do?logout")
				.invalidateHttpSession(true)
				.deleteCookies("JSESSIONID"));

		return http.build();
	}

}
package egovframework.civicflow.config;

import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.accept.HeaderContentNegotiationStrategy;

import egovframework.civicflow.security.CivicAuthenticationFailureHandler;
import egovframework.civicflow.security.CivicAuthenticationProvider;

/**
 * 인증(로그인) 설정 (FR-C-01, SR-01, SR-02, SR-04).
 * - 로그인하지 않으면 정적 파일과 로그인 화면 외에는 접근할 수 없다.
 * - 비밀번호는 BCrypt 해시로 비교한다. (users.password_hash)
 * - CSRF 보호가 켜져 있다. POST 폼은 th:action을 써야 토큰이 자동으로 들어간다.
 * 역할별 접근 제어(BR-02): 민원 등록은 민원인만, 민원 조회 범위는 컨트롤러와 SQL이 역할별로 제한한다.
 */
@Configuration
@EnableWebSecurity
public class EgovConfigSecurity {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/**
	 * 로그인 인증기. 이 빈이 있으면 Spring Security가 기본 인증기 대신 이것을 쓴다.
	 * 잠긴 계정은 비밀번호를 비교하기 전에, 비활성 계정은 비밀번호가 맞은 뒤에 확인하도록 순서를 바꾼 인증기이다.
	 * (자세한 이유는 CivicAuthenticationProvider 설명 참고)
	 */
	@Bean
	public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
		return new CivicAuthenticationProvider(userDetailsService, passwordEncoder);
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

		// '로그인 후 돌아갈 주소'로 저장하는 요청을 화면(HTML)을 여는 GET 요청으로만 제한한다.
		// 제한하지 않으면 로그인 화면이 불러오는 글꼴(.woff)처럼 로그인 전에 막힌 파일 요청이 '돌아갈 주소'를 덮어써서,
		// 로그인에 성공한 뒤 원래 화면 대신 그 파일로 이동(다운로드 창)하게 된다.
		// 브라우저가 화면을 열 때는 Accept 헤더에 text/html이 있고, 글꼴·이미지 요청은 */* 또는 image/* 이다.
		MediaTypeRequestMatcher htmlPage = new MediaTypeRequestMatcher(new HeaderContentNegotiationStrategy(), MediaType.TEXT_HTML);
		htmlPage.setIgnoredMediaTypes(Set.of(MediaType.ALL));
		RequestMatcher getOnly = request -> "GET".equals(request.getMethod());

		HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
		requestCache.setRequestMatcher(new AndRequestMatcher(getOnly, htmlPage));

		http
			.authorizeHttpRequests(auth -> auth
				// 화면 꾸미기용 정적 파일. 글꼴 파일이 있는 폴더도 여기에 있어야 로그인 화면에서 글꼴이 보인다.
				// (EgovConfigWeb의 리소스 핸들러 범위 + 글꼴 폴더)
				.requestMatchers("/css/**", "/js/**", "/images/**", "/img/**", "/fonts/**", "/favicon.ico", "/.well-known/**").permitAll()
				// 로그인 화면, 오류 화면
				.requestMatchers("/login.do", "/error").permitAll()
				// 회원가입 화면과 아이디 중복 확인 (로그인하기 전에 쓰는 기능)
				.requestMatchers("/signup.do", "/signup/check-id.do").permitAll()
				// 관리 기능(/admin/**)은 관리자만. 담당자 배정 등이 여기에 속한다.
				.requestMatchers("/admin/**").hasRole("ADMIN")
				// 처리 기능(/officer/**)은 담당자만. 처리 시작, 답변·완료, 반려가 여기에 속한다.
				.requestMatchers("/officer/**").hasRole("OFFICER")
				// 민원인 기능(/citizen/**)은 민원인만. 접수 상태 민원의 수정과 취소가 여기에 속한다.
				.requestMatchers("/citizen/**").hasRole("CITIZEN")
				// 민원 등록은 민원인만 (BR-02). 화면에서 버튼을 숨기는 것과 별개로 서버가 직접 막는다.
				.requestMatchers("/complaint/register.do").hasRole("CITIZEN")
				// 나머지는 로그인 필요 (조회 범위는 컨트롤러와 SQL에서 역할별로 제한한다)
				.anyRequest().authenticated())
			.requestCache(cache -> cache.requestCache(requestCache))
			// 권한이 없을 때 기본 403 화면 대신 우리 오류 화면으로 안내한다.
			.exceptionHandling(handling -> handling.accessDeniedPage("/access-denied.do"))
			.formLogin(form -> form
				.loginPage("/login.do")
				.loginProcessingUrl("/login.do")
				.usernameParameter("loginId")
				.passwordParameter("password")
				// 로그인 전에 가려던 화면이 있으면 그곳으로, 없으면 민원 목록으로 이동한다.
				.defaultSuccessUrl("/complaint/list.do")
				// 실패하면 로그인 화면으로 돌려보낸다. 잠긴 계정(SR-07)은 안내가 달라서 사유를 구분해 알린다.
				.failureHandler(new CivicAuthenticationFailureHandler())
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

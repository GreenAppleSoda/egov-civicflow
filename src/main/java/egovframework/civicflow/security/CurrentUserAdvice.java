package egovframework.civicflow.security;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** 모든 화면에서 로그인한 사용자(loginUser)를 쓸 수 있게 모델에 넣어 준다. 로그인 전에는 null이다. */
@ControllerAdvice
public class CurrentUserAdvice {

	@ModelAttribute("loginUser")
	public CivicUserDetails loginUser(@AuthenticationPrincipal CivicUserDetails user) {
		return user;
	}

}

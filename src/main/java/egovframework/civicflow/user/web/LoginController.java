package egovframework.civicflow.user.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import egovframework.civicflow.security.CivicUserDetails;

@Controller
public class LoginController {

	/**
	 * 로그인 화면. 로그인 처리(POST /login.do)는 Spring Security가 한다.
	 * 이미 로그인한 사용자가 접속하면 민원 목록으로 보낸다.
	 */
	@GetMapping("/login.do")
	public String loginView(@AuthenticationPrincipal CivicUserDetails loginUser) {
		if (loginUser != null) {
			return "redirect:/complaint/list.do";
		}
		return "login/login";
	}

}

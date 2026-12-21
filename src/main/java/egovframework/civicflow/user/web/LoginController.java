package egovframework.civicflow.user.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

import egovframework.civicflow.security.CivicUserDetails;
import egovframework.civicflow.security.LoginAttemptService;
import jakarta.annotation.Resource;

@Controller
public class LoginController {

	@Resource(name = "loginAttemptService")
	private LoginAttemptService loginAttemptService;

	/**
	 * 로그인 화면. 로그인 처리(POST /login.do)는 Spring Security가 한다.
	 * 이미 로그인한 사용자가 접속하면 민원 목록으로 보낸다.
	 * 잠긴 계정 안내에 쓸 잠금 시간(분)을 화면에 전달한다.
	 */
	@GetMapping("/login.do")
	public String loginView(@AuthenticationPrincipal CivicUserDetails loginUser, ModelMap model) {
		if (loginUser != null) {
			return "redirect:/complaint/list.do";
		}
		model.addAttribute("lockMinutes", loginAttemptService.getLockMinutes());
		return "login/login";
	}

}

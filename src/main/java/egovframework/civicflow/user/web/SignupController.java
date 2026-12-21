package egovframework.civicflow.user.web;

import java.util.Objects;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import egovframework.civicflow.security.CivicUserDetails;
import egovframework.civicflow.user.service.PasswordPolicy;
import egovframework.civicflow.user.service.SignupResult;
import egovframework.civicflow.user.service.SignupVO;
import egovframework.civicflow.user.service.UserService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/** 회원가입 (FR-C-01). 로그인하기 전에 쓰는 화면이라 EgovConfigSecurity에서 접근을 허용해 두었다. */
@Controller
public class SignupController {

	@Resource(name = "userService")
	private UserService userService;

	/** 회원가입 화면. 이미 로그인한 사용자는 민원 목록으로 보낸다. */
	@GetMapping("/signup.do")
	public String signupView(@AuthenticationPrincipal CivicUserDetails loginUser, ModelMap model) {
		if (loginUser != null) {
			return "redirect:/complaint/list.do";
		}
		model.addAttribute("signupVO", new SignupVO());
		return "signup/signup";
	}

	/**
	 * 회원가입 처리.
	 * 1) 입력 형식(SignupVO의 검증)  2) 비밀번호 정책  3) 비밀번호 확인 일치  4) 아이디, 이메일 중복
	 * 오류가 있으면 입력한 값(비밀번호는 제외)을 유지한 채 화면을 다시 보여 주고, 성공하면 로그인 화면으로 이동한다.
	 * 역할은 서비스가 민원인으로 정하므로 요청에 role 같은 값을 넣어도 반영되지 않는다.
	 */
	@PostMapping("/signup.do")
	public String signup(@AuthenticationPrincipal CivicUserDetails loginUser,
			@Valid @ModelAttribute("signupVO") SignupVO signupVO, BindingResult bindingResult) throws Exception {

		if (loginUser != null) {
			return "redirect:/complaint/list.do";
		}

		if (!bindingResult.hasFieldErrors("password")) {
			String policyError = PasswordPolicy.validate(signupVO.getPassword(), signupVO.getLoginId(), signupVO.getUserName());
			if (policyError != null) {
				bindingResult.rejectValue("password", "policy", policyError);
			}
		}
		if (!bindingResult.hasFieldErrors("passwordConfirm")
				&& !Objects.equals(signupVO.getPassword(), signupVO.getPasswordConfirm())) {
			bindingResult.rejectValue("passwordConfirm", "mismatch", "비밀번호가 서로 다릅니다.");
		}
		if (bindingResult.hasErrors()) {
			return "signup/signup";
		}

		SignupResult result = userService.signup(signupVO);
		switch (result) {
			case DUPLICATE_LOGIN_ID:
				bindingResult.rejectValue("loginId", "duplicate", "이미 사용 중인 아이디입니다.");
				return "signup/signup";
			case DUPLICATE_EMAIL:
				bindingResult.rejectValue("email", "duplicate", "이미 가입된 이메일입니다.");
				return "signup/signup";
			case DONE:
			default:
				return "redirect:/login.do?registered";
		}
	}

	/**
	 * 아이디 중복 확인 (가입 화면의 '중복 확인' 버튼). 형식이 맞고 아직 쓰이지 않은 아이디인지 JSON으로 알려 준다.
	 * 가입할 때 서버가 다시 확인하므로, 이 결과는 화면 안내용이다.
	 * 누구나 아이디가 있는지 물어볼 수 있다는 점은 회원가입 화면의 특성이다.
	 */
	@GetMapping("/signup/check-id.do")
	public ResponseEntity<String> checkLoginId(@RequestParam(name = "loginId", required = false) String loginId) throws Exception {
		String body;
		if (!SignupVO.isValidLoginId(loginId)) {
			body = json(false, "아이디는 영문 소문자로 시작하고, 영문 소문자·숫자·밑줄(_)로 4~20자여야 합니다.");
		} else if (userService.isLoginIdAvailable(loginId)) {
			body = json(true, "사용할 수 있는 아이디입니다.");
		} else {
			body = json(false, "이미 사용 중인 아이디입니다.");
		}

		HttpHeaders headers = new HttpHeaders();
		headers.add("Content-Type", "application/json;charset=UTF-8");
		headers.add("Cache-Control", "no-store");
		return new ResponseEntity<>(body, headers, HttpStatus.OK);
	}

	/** 안내 문구는 이 클래스의 고정 문장이고 사용자 입력은 담기지 않는다. 그래도 따옴표와 역슬래시는 이스케이프한다. */
	private String json(boolean available, String message) {
		String escaped = message.replace("\\", "\\\\").replace("\"", "\\\"");
		return "{\"available\":" + available + ",\"message\":\"" + escaped + "\"}";
	}

}

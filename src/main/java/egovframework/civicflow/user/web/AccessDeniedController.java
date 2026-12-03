package egovframework.civicflow.user.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpServletResponse;

@Controller
public class AccessDeniedController {

	/**
	 * 권한이 없는 화면에 접근했을 때(또는 CSRF 토큰이 맞지 않을 때) Spring Security가 이 주소로 이동시킨다.
	 * 이동은 서버 내부 forward라서 원래 요청이 POST일 수도 있으므로 모든 요청 방식을 받는다.
	 * 어떤 이유로 거절되었는지(권한인지 토큰인지)는 화면에 자세히 알려 주지 않는다.
	 */
	@RequestMapping("/access-denied.do")
	public String accessDenied(ModelMap model, HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);
		model.addAttribute("errorTitle", "접근할 수 없습니다");
		model.addAttribute("errorMessage", "이 화면을 볼 수 있는 권한이 없거나, 화면을 연 뒤 시간이 지나 요청이 만료되었습니다. 목록에서 다시 시도해 주세요.");
		return "common/error";
	}

}

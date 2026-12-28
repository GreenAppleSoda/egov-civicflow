package egovframework.civicflow.user.web;

import java.util.List;
import java.util.Objects;

import org.egovframe.rte.fdl.property.EgovPropertyService;
import org.egovframe.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import egovframework.civicflow.security.CivicUserDetails;
import egovframework.civicflow.user.service.PasswordPolicy;
import egovframework.civicflow.user.service.SignupResult;
import egovframework.civicflow.user.service.UserActionResult;
import egovframework.civicflow.user.service.UserCreateVO;
import egovframework.civicflow.user.service.UserManageService;
import egovframework.civicflow.user.service.UserSearchVO;
import egovframework.civicflow.user.service.UserVO;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * 관리자의 사용자 관리 (FR-A-01): 목록, 상세, 담당자·관리자 계정 생성, 활성/비활성, 잠금 해제.
 * /admin/** 은 관리자만 접근할 수 있다. (EgovConfigSecurity) 이 컨트롤러도 역할을 한 번 더 확인한다.
 */
@Controller
public class UserManageController {

	@Resource(name = "userManageService")
	private UserManageService userManageService;

	@Resource(name = "propertiesService")
	private EgovPropertyService propertiesService;

	/** 사용자 목록. 검색 조건은 UserSearchVO가 허용된 값만 남긴다. */
	@GetMapping("/admin/user/list.do")
	public String list(@AuthenticationPrincipal CivicUserDetails loginUser,
			@ModelAttribute("searchVO") UserSearchVO searchVO, BindingResult bindingResult,
			ModelMap model, HttpServletResponse response) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		// pageIndex 등에 숫자가 아닌 값이 들어와 바인딩에 실패하면 기본 조건으로 조회한다.
		if (bindingResult.hasErrors()) {
			searchVO = new UserSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		searchVO.setPageUnit(propertiesService.getInt("pageUnit"));
		searchVO.setPageSize(propertiesService.getInt("pageSize"));

		PaginationInfo paginationInfo = new PaginationInfo();
		paginationInfo.setCurrentPageNo(searchVO.getPageIndex());
		paginationInfo.setRecordCountPerPage(searchVO.getPageUnit());
		paginationInfo.setPageSize(searchVO.getPageSize());

		searchVO.setFirstIndex(paginationInfo.getFirstRecordIndex());
		searchVO.setRecordCountPerPage(paginationInfo.getRecordCountPerPage());

		paginationInfo.setTotalRecordCount(userManageService.selectUserListTotCnt(searchVO));
		List<UserVO> resultList = userManageService.selectUserList(searchVO);

		model.addAttribute("resultList", resultList);
		model.addAttribute("paginationInfo", paginationInfo);
		return "user/userList";
	}

	/** 사용자 상세. 없는 번호이면 404 */
	@GetMapping("/admin/user/detail.do")
	public String detail(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "userId", required = false) String userIdParam,
			@ModelAttribute("searchVO") UserSearchVO searchVO, BindingResult bindingResult,
			ModelMap model, HttpServletResponse response) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		if (bindingResult.hasErrors()) {
			searchVO = new UserSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		Long userId = toLong(userIdParam);
		UserVO user = (userId == null) ? null : userManageService.selectUserDetail(userId);
		if (user == null) {
			return notFound(model, response);
		}
		model.addAttribute("user", user);
		return "user/userDetail";
	}

	/** 계정 생성 화면 */
	@GetMapping("/admin/user/create.do")
	public String createView(@AuthenticationPrincipal CivicUserDetails loginUser, ModelMap model, HttpServletResponse response) {
		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		model.addAttribute("userCreateVO", new UserCreateVO());
		return "user/userCreate";
	}

	/**
	 * 담당자 또는 관리자 계정을 만든다. 검증 순서와 안내 방식은 회원가입과 같다.
	 * 비밀번호는 관리자가 정하는 초기 비밀번호이므로 같은 비밀번호 정책(SR-06)을 적용한다.
	 */
	@PostMapping("/admin/user/create.do")
	public String create(@AuthenticationPrincipal CivicUserDetails loginUser,
			@Valid @ModelAttribute("userCreateVO") UserCreateVO vo, BindingResult bindingResult,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}

		if (!bindingResult.hasFieldErrors("password")) {
			String policyError = PasswordPolicy.validate(vo.getPassword(), vo.getLoginId(), vo.getUserName());
			if (policyError != null) {
				bindingResult.rejectValue("password", "policy", policyError);
			}
		}
		if (!bindingResult.hasFieldErrors("passwordConfirm") && !Objects.equals(vo.getPassword(), vo.getPasswordConfirm())) {
			bindingResult.rejectValue("passwordConfirm", "mismatch", "비밀번호가 서로 다릅니다.");
		}
		if (bindingResult.hasErrors()) {
			return "user/userCreate";
		}

		SignupResult result = userManageService.createUser(vo);
		switch (result) {
			case DUPLICATE_LOGIN_ID:
				bindingResult.rejectValue("loginId", "duplicate", "이미 사용 중인 아이디입니다.");
				return "user/userCreate";
			case DUPLICATE_EMAIL:
				bindingResult.rejectValue("email", "duplicate", "이미 가입된 이메일입니다.");
				return "user/userCreate";
			case DONE:
			default:
				redirectAttributes.addFlashAttribute("message",
						("OFFICER".equals(vo.getUserRole()) ? "담당자" : "관리자") + " 계정 '" + vo.getLoginId() + "'을(를) 만들었습니다.");
				return "redirect:/admin/user/list.do";
		}
	}

	/** 계정을 사용하게(Y) 하거나 비활성화(N)한다. */
	@PostMapping("/admin/user/status.do")
	public String status(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "userId", required = false) String userIdParam,
			@RequestParam(name = "useYn", required = false) String useYn,
			@ModelAttribute("searchVO") UserSearchVO searchVO, BindingResult bindingResult,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		if (bindingResult.hasErrors()) {
			searchVO = new UserSearchVO();
		}
		Long userId = toLong(userIdParam);
		if (userId == null) {
			return notFound(model, response);
		}
		addContext(redirectAttributes, searchVO, userId);

		if (!"Y".equals(useYn) && !"N".equals(useYn)) {
			redirectAttributes.addFlashAttribute("errorMessage", "올바르지 않은 요청입니다.");
			return "redirect:/admin/user/detail.do";
		}

		UserActionResult result = userManageService.changeUseYn(userId, useYn, loginUser.getUserId());
		switch (result) {
			case NOT_FOUND:
				return notFound(model, response);
			case DONE:
				redirectAttributes.addFlashAttribute("message", "Y".equals(useYn)
						? "계정을 다시 사용하도록 했습니다."
						: "계정을 비활성화했습니다. 이 계정은 더 이상 로그인할 수 없습니다.");
				break;
			case SELF:
				redirectAttributes.addFlashAttribute("errorMessage", "본인 계정은 비활성화할 수 없습니다.");
				break;
			case LAST_ADMIN:
				redirectAttributes.addFlashAttribute("errorMessage", "사용 중인 마지막 관리자 계정은 비활성화할 수 없습니다. 다른 관리자 계정을 먼저 만들어 주세요.");
				break;
			case HAS_IN_PROGRESS:
				UserVO detail = userManageService.selectUserDetail(userId);
				int count = (detail == null) ? 0 : detail.getInProgressCount();
				redirectAttributes.addFlashAttribute("errorMessage", "처리중인 민원이 " + count + "건 있어 비활성화할 수 없습니다. 처리가 끝난 뒤에 다시 시도해 주세요.");
				break;
			case NO_CHANGE:
			default:
				redirectAttributes.addFlashAttribute("message", "이미 같은 상태입니다.");
				break;
		}
		return "redirect:/admin/user/detail.do";
	}

	/** 연속 로그인 실패로 잠긴 계정을 푼다. */
	@PostMapping("/admin/user/unlock.do")
	public String unlock(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "userId", required = false) String userIdParam,
			@ModelAttribute("searchVO") UserSearchVO searchVO, BindingResult bindingResult,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		if (bindingResult.hasErrors()) {
			searchVO = new UserSearchVO();
		}
		Long userId = toLong(userIdParam);
		if (userId == null) {
			return notFound(model, response);
		}
		addContext(redirectAttributes, searchVO, userId);

		UserActionResult result = userManageService.unlock(userId);
		switch (result) {
			case NOT_FOUND:
				return notFound(model, response);
			case DONE:
				redirectAttributes.addFlashAttribute("message", "잠금을 해제했습니다. 이 계정은 바로 로그인할 수 있습니다.");
				break;
			default:
				redirectAttributes.addFlashAttribute("message", "잠겨 있지 않거나 지울 실패 기록이 없습니다.");
				break;
		}
		return "redirect:/admin/user/detail.do";
	}

	/** 처리 후 상세로 돌아갈 때 쓸 사용자 번호와 목록의 검색 조건을 redirect 파라미터로 담는다. */
	private void addContext(RedirectAttributes redirectAttributes, UserSearchVO searchVO, Long userId) {
		redirectAttributes.addAttribute("userId", userId);
		redirectAttributes.addAttribute("pageIndex", searchVO.getPageIndex());
		redirectAttributes.addAttribute("searchRole", searchVO.getSearchRole());
		redirectAttributes.addAttribute("searchStatus", searchVO.getSearchStatus());
		redirectAttributes.addAttribute("searchKeyword", searchVO.getSearchKeyword());
	}

	private String notFound(ModelMap model, HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_NOT_FOUND);
		model.addAttribute("errorTitle", "사용자를 찾을 수 없습니다");
		model.addAttribute("errorMessage", "존재하지 않는 사용자이거나 잘못된 주소입니다.");
		return "common/error";
	}

	private String forbidden(ModelMap model, HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);
		model.addAttribute("errorTitle", "접근할 수 없습니다");
		model.addAttribute("errorMessage", "이 작업을 할 수 있는 권한이 없습니다.");
		return "common/error";
	}

	private Long toLong(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Long.valueOf(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

}

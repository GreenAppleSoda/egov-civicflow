package egovframework.civicflow.complaint.web;

import java.util.List;

import org.egovframe.rte.fdl.property.EgovPropertyService;
import org.egovframe.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintRegisterVO;
import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintService;
import egovframework.civicflow.complaint.service.ComplaintVO;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
public class ComplaintController {

	/**
	 * 임시: 아직 로그인이 없어서 민원 등록자를 데모 민원인(citizen1, user_id 4)으로 고정한다.
	 * 로그인 단계에서 로그인한 사용자의 ID로 바꾼다. (화면에서 받은 값은 쓰지 않는다.)
	 */
	private static final Long TEMP_REQUESTER_ID = 4L;

	@Resource(name = "complaintService")
	private ComplaintService complaintService;

	@Resource(name = "propertiesService")
	private EgovPropertyService propertiesService;

	/**
	 * 서버가 계산하거나 로그인 정보로 정해야 하는 값은 요청 파라미터로 받지 않는다.
	 * (예: ?requesterId=4 로 다른 사람의 민원을 조회하는 것을 막는다.)
	 */
	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setDisallowedFields("requesterId", "officerId", "complaintId",
				"firstIndex", "lastIndex", "recordCountPerPage", "pageUnit", "pageSize");
	}

	/**
	 * 첫 화면(/): 민원 목록으로 보낸다.
	 * 로그인 전이면 Spring Security가 먼저 로그인 화면으로 보내고, 로그인 후에는 이 주소를 거쳐 목록으로 이동한다.
	 * (템플릿 샘플 컨트롤러의 "/" 매핑은 이 매핑과 겹치므로 삭제해야 한다.)
	 */
	@GetMapping("/")
	public String home() {
		return "redirect:/complaint/list.do";
	}

	/**
	 * 민원 목록을 조회한다. (FR-C-03, 상태·분류 필터, 제목 검색, 페이징)
	 *
	 * 임시: 아직 로그인이 없어서 역할별 조회 범위(BR-02)를 적용하지 않고 전체 민원을 보여 준다.
	 * 로그인 단계에서 민원인이면 requesterId, 담당자면 officerId를 로그인 사용자로 설정한다.
	 */
	@GetMapping("/complaint/list.do")
	public String selectComplaintList(@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model) throws Exception {

		// pageIndex 등에 숫자가 아닌 값이 들어와 바인딩에 실패하면 기본 조건으로 조회한다.
		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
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

		int totCnt = complaintService.selectComplaintListTotCnt(searchVO);
		paginationInfo.setTotalRecordCount(totCnt);

		List<ComplaintVO> resultList = complaintService.selectComplaintList(searchVO);

		model.addAttribute("resultList", resultList);
		model.addAttribute("paginationInfo", paginationInfo);
		model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
		model.addAttribute("statusList", complaintService.selectCodeList("COMPLAINT_STATUS"));

		return "complaint/complaintList";
	}

	/**
	 * 민원 상세를 조회한다. (FR-C-04, 기본 정보, 처리 이력, 답변)
	 * 목록에서 넘어온 검색 조건(searchVO)은 '목록으로' 버튼에서 그대로 되돌려 주려고 함께 받는다.
	 *
	 * 임시: 목록과 같이 아직 조회 권한(BR-02)을 적용하지 않는다. 로그인 단계에서 본인 민원인지 확인한다.
	 */
	@GetMapping("/complaint/detail.do")
	public String selectComplaintDetail(
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response) throws Exception {

		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		// 번호가 없거나 숫자가 아니어도 오류 화면(500)이 아니라 '찾을 수 없음'(404)으로 안내한다.
		Long complaintId = toLong(complaintIdParam);
		ComplaintDetailVO complaint = (complaintId == null) ? null : complaintService.selectComplaint(complaintId);

		if (complaint == null) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			model.addAttribute("errorTitle", "민원을 찾을 수 없습니다");
			model.addAttribute("errorMessage", "존재하지 않는 민원이거나 잘못된 주소입니다.");
			return "common/error";
		}

		model.addAttribute("complaint", complaint);
		model.addAttribute("historyList", complaintService.selectComplaintHistoryList(complaintId));
		model.addAttribute("answer", complaintService.selectComplaintAnswer(complaintId));

		return "complaint/complaintDetail";
	}

	/** 민원 등록 화면 (FR-C-02) */
	@GetMapping("/complaint/register.do")
	public String registerView(ModelMap model) throws Exception {
		model.addAttribute("registerVO", new ComplaintRegisterVO());
		model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
		return "complaint/complaintRegister";
	}

	/**
	 * 민원을 등록한다. 입력 오류가 있으면 입력한 값을 유지한 채 등록 화면을 다시 보여 주고,
	 * 성공하면 상세 화면으로 이동(redirect)한다. (새로고침해도 다시 등록되지 않는다.)
	 */
	@PostMapping("/complaint/register.do")
	public String register(@Valid @ModelAttribute("registerVO") ComplaintRegisterVO registerVO,
			BindingResult bindingResult, ModelMap model, RedirectAttributes redirectAttributes) throws Exception {

		// 분류는 화면의 선택 목록에서 고르지만 요청은 조작될 수 있으므로, 실제 사용 중인 코드인지 서버에서 확인한다.
		if (!bindingResult.hasFieldErrors("categoryCode") && !complaintService.isActiveCategory(registerVO.getCategoryCode())) {
			bindingResult.rejectValue("categoryCode", "invalid", "분류를 선택해 주세요.");
		}

		if (bindingResult.hasErrors()) {
			model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
			return "complaint/complaintRegister";
		}

		// 등록자는 요청 값이 아니라 서버가 정한 값을 쓴다. (임시: 데모 민원인)
		registerVO.setRequesterId(TEMP_REQUESTER_ID);
		Long complaintId = complaintService.insertComplaint(registerVO);

		redirectAttributes.addFlashAttribute("message", "민원이 등록되었습니다.");
		redirectAttributes.addAttribute("complaintId", complaintId);
		return "redirect:/complaint/detail.do";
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
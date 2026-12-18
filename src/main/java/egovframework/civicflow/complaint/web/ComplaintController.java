package egovframework.civicflow.complaint.web;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.egovframe.rte.fdl.property.EgovPropertyService;
import org.egovframe.rte.ptl.mvc.tags.ui.pagination.PaginationInfo;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import egovframework.civicflow.attach.service.AttachFileVO;
import egovframework.civicflow.attach.service.AttachService;
import egovframework.civicflow.attach.service.UploadedFile;
import egovframework.civicflow.attach.web.MultipartUploadedFile;
import egovframework.civicflow.complaint.service.ComplaintAccessPolicy;
import egovframework.civicflow.complaint.service.ComplaintActionResult;
import egovframework.civicflow.complaint.service.ComplaintActions;
import egovframework.civicflow.complaint.service.ComplaintAssignResult;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintModifyVO;
import egovframework.civicflow.complaint.service.ComplaintRegisterVO;
import egovframework.civicflow.complaint.service.ComplaintScope;
import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintService;
import egovframework.civicflow.complaint.service.ComplaintVO;
import egovframework.civicflow.complaint.service.OfficerVO;
import egovframework.civicflow.security.CivicUserDetails;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
public class ComplaintController {

	@Resource(name = "complaintService")
	private ComplaintService complaintService;

	@Resource(name = "propertiesService")
	private EgovPropertyService propertiesService;

	@Resource(name = "attachService")
	private AttachService attachService;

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
	 */
	@GetMapping("/")
	public String home() {
		return "redirect:/complaint/list.do";
	}

	/**
	 * 민원 목록을 조회한다. (FR-C-03, 상태·분류 필터, 제목 검색, 페이징)
	 * 조회 범위는 로그인한 사용자의 역할로 서버가 정한다. (BR-02)
	 * 민원인은 본인 민원, 담당자는 배정된 민원, 관리자는 전체이다.
	 */
	@GetMapping("/complaint/list.do")
	public String selectComplaintList(@AuthenticationPrincipal CivicUserDetails loginUser,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model) throws Exception {

		// pageIndex 등에 숫자가 아닌 값이 들어와 바인딩에 실패하면 기본 조건으로 조회한다.
		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		// 조회 범위는 검색 조건을 정리한 뒤에 마지막으로 덮어쓴다. (요청 값이 범위를 바꾸지 못하게)
		ComplaintScope scope = ComplaintAccessPolicy.scopeOf(loginUser.getRole(), loginUser.getUserId());
		searchVO.setRequesterId(scope.requesterId());
		searchVO.setOfficerId(scope.officerId());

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

		model.addAttribute("listTitle", ComplaintAccessPolicy.listTitle(loginUser.getRole()));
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
	 * 조회 범위 밖의 민원은 없는 민원과 똑같이 '찾을 수 없음'(404)으로 응답한다. (BR-02)
	 * 403으로 응답하면 해당 번호의 민원이 존재한다는 사실이 드러나기 때문이다.
	 */
	@GetMapping("/complaint/detail.do")
	public String selectComplaintDetail(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response) throws Exception {

		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		ComplaintScope scope = ComplaintAccessPolicy.scopeOf(loginUser.getRole(), loginUser.getUserId());

		// 번호가 없거나 숫자가 아니어도 오류 화면(500)이 아니라 '찾을 수 없음'(404)으로 안내한다.
		Long complaintId = toLong(complaintIdParam);
		ComplaintDetailVO complaint = (complaintId == null) ? null : complaintService.selectComplaint(complaintId, scope);

		if (complaint == null) {
			return notFound(model, response);
		}

		// 여기까지 왔다면 이 사용자가 볼 수 있는 민원이므로 이력과 답변을 이어서 조회한다.
		model.addAttribute("complaint", complaint);
		model.addAttribute("historyList", complaintService.selectComplaintHistoryList(complaintId));
		model.addAttribute("answer", complaintService.selectComplaintAnswer(complaintId));
		model.addAttribute("attachList", attachService.selectAttachList(complaintId));

		// 이 사용자가 이 민원에 할 수 있는 처리(배정, 처리 시작, 답변·완료, 반려)를 화면에 알려 준다.
		// 화면의 표시 여부일 뿐이고, 실제 처리는 URL 규칙과 서비스가 다시 확인한다.
		ComplaintActions actions = ComplaintAccessPolicy.actionsOf(loginUser.getRole(), complaint.getStatus());
		model.addAttribute("actions", actions);

		// 담당자를 지정(재지정)할 수 있을 때는 고를 수 있는 담당자 목록을 함께 준다. 재배정일 때는 현재 담당자를 뺀다.
		if (actions.isCanAssign()) {
			List<OfficerVO> officerList = new ArrayList<>(complaintService.selectActiveOfficerList());
			officerList.removeIf(o -> o.getOfficerId().equals(complaint.getOfficerId()));
			model.addAttribute("officerList", officerList);
		}

		return "complaint/complaintDetail";
	}

	/**
	 * 담당자를 배정하거나 재배정한다. (FR-A-04, BR-09) 관리자만 접근할 수 있다. (EgovConfigSecurity의 /admin/** 규칙)
	 * 처리 후에는 상세 화면으로 이동(redirect)하고, 결과 문구는 한 번만 보이는 안내(flash)로 전달한다.
	 * 목록에서 넘어온 검색 조건은 상세의 '목록으로' 버튼에서 돌아갈 수 있도록 그대로 이어서 보낸다.
	 */
	@PostMapping("/admin/complaint/assign.do")
	public String assign(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@RequestParam(name = "officerId", required = false) String officerIdParam,
			@RequestParam(name = "memo", required = false) String memo,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {

		// URL 규칙이 이미 막고 있지만, 이 메서드가 다른 경로로 열리더라도 관리자가 아니면 처리하지 않는다.
		if (!"ADMIN".equals(loginUser.getRole())) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			model.addAttribute("errorTitle", "접근할 수 없습니다");
			model.addAttribute("errorMessage", "이 작업을 할 수 있는 권한이 없습니다.");
			return "common/error";
		}

		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
		}

		Long complaintId = toLong(complaintIdParam);
		if (complaintId == null) {
			return notFound(model, response);
		}

		// 상세로 돌아갈 때 목록의 검색 조건을 유지한다.
		addSearchContext(redirectAttributes, searchVO, complaintId);

		Long officerId = toLong(officerIdParam);
		if (officerId == null) {
			redirectAttributes.addFlashAttribute("errorMessage", "배정할 담당자를 선택해 주세요.");
			return "redirect:/complaint/detail.do";
		}
		if (memo != null && memo.length() > 500) {
			redirectAttributes.addFlashAttribute("errorMessage", "메모는 500자 이내로 입력해 주세요.");
			return "redirect:/complaint/detail.do";
		}

		ComplaintAssignResult result = complaintService.assignOfficer(complaintId, officerId, memo, loginUser.getUserId());

		if (result == ComplaintAssignResult.NOT_FOUND) {
			return notFound(model, response);
		}
		if (result == ComplaintAssignResult.ASSIGNED || result == ComplaintAssignResult.REASSIGNED) {
			redirectAttributes.addFlashAttribute("message", assignMessage(result));
		} else {
			redirectAttributes.addFlashAttribute("errorMessage", assignMessage(result));
		}
		return "redirect:/complaint/detail.do";
	}

	/** 처리 시작 (FR-O-02). 담당자만 접근할 수 있다. (EgovConfigSecurity의 /officer/** 규칙) */
	@PostMapping("/officer/complaint/start.do")
	public String start(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {
		return handleAction(loginUser, "OFFICER", complaintIdParam, searchVO, bindingResult, model, response, redirectAttributes,
				id -> complaintService.startProcessing(id, loginUser.getUserId()),
				"처리를 시작했습니다.", null);
	}

	/** 답변 등록과 처리 완료 (FR-O-03, BR-03). 답변이 없으면 완료할 수 없다. */
	@PostMapping("/officer/complaint/complete.do")
	public String complete(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@RequestParam(name = "answer", required = false) String answer,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {
		return handleAction(loginUser, "OFFICER", complaintIdParam, searchVO, bindingResult, model, response, redirectAttributes,
				id -> complaintService.completeComplaint(id, loginUser.getUserId(), answer),
				"답변을 등록하고 처리를 완료했습니다.", "답변 내용을 입력해 주세요. (4000자 이내)");
	}

	/** 담당자의 반려 (FR-O-04, BR-03). 사유가 없으면 반려할 수 없다. */
	@PostMapping("/officer/complaint/reject.do")
	public String rejectByOfficer(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@RequestParam(name = "reason", required = false) String reason,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {
		return handleAction(loginUser, "OFFICER", complaintIdParam, searchVO, bindingResult, model, response, redirectAttributes,
				id -> complaintService.rejectByOfficer(id, loginUser.getUserId(), reason),
				"민원을 반려했습니다.", "반려 사유를 입력해 주세요. (500자 이내)");
	}

	/** 관리자의 반려 (BR-03): 아직 배정되지 않은 접수 민원만 반려할 수 있다. */
	@PostMapping("/admin/complaint/reject.do")
	public String rejectByAdmin(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@RequestParam(name = "reason", required = false) String reason,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {
		return handleAction(loginUser, "ADMIN", complaintIdParam, searchVO, bindingResult, model, response, redirectAttributes,
				id -> complaintService.rejectByAdmin(id, loginUser.getUserId(), reason),
				"민원을 반려했습니다.", "반려 사유를 입력해 주세요. (500자 이내)");
	}

	/** 민원 취소 (FR-C-05, BR-05). 민원인이 본인의 접수 상태 민원만 취소할 수 있다. */
	@PostMapping("/citizen/complaint/cancel.do")
	public String cancel(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {
		return handleAction(loginUser, "CITIZEN", complaintIdParam, searchVO, bindingResult, model, response, redirectAttributes,
				id -> complaintService.cancelComplaint(id, loginUser.getUserId()),
				"민원을 취소했습니다.", null);
	}

	/**
	 * 민원 수정 화면 (FR-C-05). 본인이 등록한 접수 상태의 민원만 열 수 있다.
	 * 다른 사람의 민원이거나 없는 번호이면 '찾을 수 없음'(404), 접수 상태가 아니면 상세로 돌려보내 안내한다. (BR-05)
	 */
	@GetMapping("/citizen/complaint/modify.do")
	public String modifyView(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO,
			BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes) throws Exception {

		if (!"CITIZEN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		Long complaintId = toLong(complaintIdParam);
		ComplaintScope scope = ComplaintAccessPolicy.scopeOf(loginUser.getRole(), loginUser.getUserId());
		ComplaintDetailVO complaint = (complaintId == null) ? null : complaintService.selectComplaint(complaintId, scope);
		if (complaint == null) {
			return notFound(model, response);
		}

		if (!"RECEIVED".equals(complaint.getStatus())) {
			addSearchContext(redirectAttributes, searchVO, complaintId);
			redirectAttributes.addFlashAttribute("errorMessage", MODIFY_STATE_MESSAGE);
			return "redirect:/complaint/detail.do";
		}

		ComplaintModifyVO modifyVO = new ComplaintModifyVO();
		modifyVO.setComplaintId(complaint.getComplaintId());
		modifyVO.setCategoryCode(complaint.getCategoryCode());
		modifyVO.setTitle(complaint.getTitle());
		modifyVO.setContent(complaint.getContent());

		model.addAttribute("modifyVO", modifyVO);
		model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
		// 본인의 접수 상태 민원임을 위에서 확인했으므로, 기존 첨부파일 목록을 보여 줄 수 있다.
		model.addAttribute("attachList", attachService.selectAttachList(complaintId));
		model.addAttribute("checkedIds", new ArrayList<Long>());
		return "complaint/complaintModify";
	}

	/**
	 * 민원 내용을 수정한다. 등록과 같은 검증을 하고, 입력 오류가 있으면 입력한 값을 유지한 채 수정 화면을 다시 보여 준다.
	 * 성공하면 상세로 이동(redirect)한다. (새로고침해도 다시 저장되지 않는다.)
	 */
	@PostMapping("/citizen/complaint/modify.do")
	public String modify(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "complaintId", required = false) String complaintIdParam,
			@Valid @ModelAttribute("modifyVO") ComplaintModifyVO modifyVO, BindingResult bindingResult,
			@ModelAttribute("searchVO") ComplaintSearchVO searchVO, BindingResult searchBindingResult,
			@RequestParam(name = "files", required = false) MultipartFile[] files,
			@RequestParam(name = "deleteFileIds", required = false) String[] deleteFileIds,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"CITIZEN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}
		if (searchBindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
			model.addAttribute("searchVO", searchVO);
		}

		Long complaintId = toLong(complaintIdParam);
		if (complaintId == null) {
			return notFound(model, response);
		}
		// 민원 번호와 수정자는 요청 값으로 자동 바인딩하지 않으므로 서버가 직접 정한다.
		modifyVO.setComplaintId(complaintId);
		modifyVO.setRequesterId(loginUser.getUserId());

		// 분류는 화면의 선택 목록에서 고르지만 요청은 조작될 수 있으므로, 실제 사용 중인 코드인지 서버에서 확인한다.
		if (!bindingResult.hasFieldErrors("categoryCode") && !complaintService.isActiveCategory(modifyVO.getCategoryCode())) {
			bindingResult.rejectValue("categoryCode", "invalid", "분류를 선택해 주세요.");
		}
		// 새 파일과 삭제할 파일 번호. 삭제 번호에서 숫자가 아닌 값(조작)은 버린다.
		List<UploadedFile> uploads = MultipartUploadedFile.listOf(files);
		List<Long> deleteIds = parseIds(deleteFileIds);

		List<AttachFileVO> existing = null;
		if (!uploads.isEmpty() || !deleteIds.isEmpty()) {
			// 파일을 건드리는 요청이므로, 먼저 본인의 접수 상태 민원인지 확인한다. 다른 사람의 민원이면 파일 정보를 읽지 않는다.
			ComplaintDetailVO owned = complaintService.selectComplaint(complaintId,
					ComplaintAccessPolicy.scopeOf(loginUser.getRole(), loginUser.getUserId()));
			if (owned == null) {
				return notFound(model, response);
			}
			if (!"RECEIVED".equals(owned.getStatus())) {
				addSearchContext(redirectAttributes, searchVO, complaintId);
				redirectAttributes.addFlashAttribute("errorMessage", MODIFY_STATE_MESSAGE);
				return "redirect:/complaint/detail.do";
			}

			// 남는 파일(기존 - 삭제) + 새 파일이 규칙에 맞는지 확인한다. 삭제 번호는 이 민원의 파일만 인정한다.
			existing = attachService.selectAttachList(complaintId);
			Set<Long> existingIds = new LinkedHashSet<>();
			for (AttachFileVO file : existing) {
				existingIds.add(file.getFileId());
			}
			deleteIds.retainAll(existingIds);
			String fileError = attachService.validateFiles(existing.size() - deleteIds.size(), uploads);
			if (fileError != null) {
				bindingResult.reject("invalidFile", fileError + " (파일은 다시 선택해 주세요.)");
			}
		}

		if (bindingResult.hasErrors()) {
			return redisplayModify(loginUser, complaintId, deleteIds, existing, model, response);
		}

		ComplaintActionResult result = complaintService.modifyComplaint(modifyVO, uploads, deleteIds);
		if (result == ComplaintActionResult.NOT_FOUND) {
			return notFound(model, response);
		}

		addSearchContext(redirectAttributes, searchVO, complaintId);
		switch (result) {
			case DONE:
				redirectAttributes.addFlashAttribute("message", "민원을 수정했습니다.");
				break;
			case NO_CHANGE:
				redirectAttributes.addFlashAttribute("message", "변경된 내용이 없습니다.");
				break;
			case INVALID_INPUT:
				redirectAttributes.addFlashAttribute("errorMessage", "입력한 내용을 확인해 주세요.");
				break;
			case INVALID_STATE:
			default:
				redirectAttributes.addFlashAttribute("errorMessage", MODIFY_STATE_MESSAGE);
				break;
		}
		return "redirect:/complaint/detail.do";
	}

	/**
	 * 입력 오류로 수정 화면을 다시 보여 줄 때 필요한 값(분류 목록, 기존 첨부파일 목록, 삭제 체크 상태)을 담는다.
	 * 기존 첨부파일 목록을 아직 확인하지 않았다면 먼저 본인의 민원인지 확인한다. (남의 민원의 파일 이름이 보이지 않게)
	 */
	private String redisplayModify(CivicUserDetails loginUser, Long complaintId, List<Long> checkedIds,
			List<AttachFileVO> existing, ModelMap model, HttpServletResponse response) throws Exception {
		List<AttachFileVO> attachList = existing;
		if (attachList == null) {
			ComplaintDetailVO owned = complaintService.selectComplaint(complaintId,
					ComplaintAccessPolicy.scopeOf(loginUser.getRole(), loginUser.getUserId()));
			if (owned == null) {
				return notFound(model, response);
			}
			attachList = attachService.selectAttachList(complaintId);
		}
		model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
		model.addAttribute("attachList", attachList);
		model.addAttribute("checkedIds", checkedIds);
		return "complaint/complaintModify";
	}

	/** 삭제할 파일 번호를 숫자로 바꾼다. 숫자가 아니거나 비어 있는 값은 버리고, 중복은 한 번만 둔다. */
	private List<Long> parseIds(String[] values) {
		Set<Long> ids = new LinkedHashSet<>();
		if (values != null) {
			for (String value : values) {
				Long id = toLong(value);
				if (id != null) {
					ids.add(id);
				}
			}
		}
		return new ArrayList<>(ids);
	}

	private static final String MODIFY_STATE_MESSAGE =
			"접수 상태의 민원만 수정할 수 있습니다. 이미 담당자가 배정되었거나 처리가 진행되었을 수 있습니다.";

	private String forbidden(ModelMap model, HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);
		model.addAttribute("errorTitle", "접근할 수 없습니다");
		model.addAttribute("errorMessage", "이 작업을 할 수 있는 권한이 없습니다.");
		return "common/error";
	}

	/** 서비스의 처리 한 번을 나타낸다. (민원 번호를 받아 결과를 돌려준다.) */
	private interface ActionCall {
		ComplaintActionResult run(Long complaintId) throws Exception;
	}

	/**
	 * 처리 시작, 완료, 반려 요청의 공통 흐름.
	 * 1) 호출한 사용자의 역할 확인 (URL 규칙과 별개의 이중 확인)  2) 민원 번호 확인
	 * 3) 서비스 호출  4) 결과 문구를 한 번만 보이는 안내(flash)로 전달하고 상세로 이동(redirect)
	 * 처리 후 상세의 '목록으로' 버튼이 같은 검색 조건으로 돌아가도록 검색 조건을 이어서 보낸다.
	 */
	private String handleAction(CivicUserDetails loginUser, String requiredRole, String complaintIdParam,
			ComplaintSearchVO searchVO, BindingResult bindingResult, ModelMap model, HttpServletResponse response,
			RedirectAttributes redirectAttributes, ActionCall call, String doneMessage, String invalidInputMessage)
			throws Exception {

		if (!requiredRole.equals(loginUser.getRole())) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			model.addAttribute("errorTitle", "접근할 수 없습니다");
			model.addAttribute("errorMessage", "이 작업을 할 수 있는 권한이 없습니다.");
			return "common/error";
		}

		if (bindingResult.hasErrors()) {
			searchVO = new ComplaintSearchVO();
		}

		Long complaintId = toLong(complaintIdParam);
		if (complaintId == null) {
			return notFound(model, response);
		}
		addSearchContext(redirectAttributes, searchVO, complaintId);

		ComplaintActionResult result = call.run(complaintId);
		switch (result) {
			case NOT_FOUND:
				return notFound(model, response);
			case DONE:
				redirectAttributes.addFlashAttribute("message", doneMessage);
				break;
			case INVALID_INPUT:
				redirectAttributes.addFlashAttribute("errorMessage", invalidInputMessage);
				break;
			case INVALID_STATE:
			default:
				redirectAttributes.addFlashAttribute("errorMessage",
						"처리할 수 없는 상태입니다. 이미 처리되었거나 그 사이에 다른 사람이 상태를 바꿨을 수 있습니다. 최신 상태를 확인해 주세요.");
				break;
		}
		return "redirect:/complaint/detail.do";
	}

	/** 처리 후 상세로 돌아갈 때 쓸 민원 번호와 목록의 검색 조건을 redirect 파라미터로 담는다. */
	private void addSearchContext(RedirectAttributes redirectAttributes, ComplaintSearchVO searchVO, Long complaintId) {
		redirectAttributes.addAttribute("complaintId", complaintId);
		redirectAttributes.addAttribute("pageIndex", searchVO.getPageIndex());
		redirectAttributes.addAttribute("searchStatus", searchVO.getSearchStatus());
		redirectAttributes.addAttribute("searchCategory", searchVO.getSearchCategory());
		redirectAttributes.addAttribute("searchKeyword", searchVO.getSearchKeyword());
	}

	private String notFound(ModelMap model, HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_NOT_FOUND);
		model.addAttribute("errorTitle", "민원을 찾을 수 없습니다");
		model.addAttribute("errorMessage", "존재하지 않는 민원이거나 잘못된 주소입니다.");
		return "common/error";
	}

	private String assignMessage(ComplaintAssignResult result) {
		return switch (result) {
			case ASSIGNED -> "담당자를 배정했습니다.";
			case REASSIGNED -> "담당자를 재배정했습니다.";
			case INVALID_STATE -> "담당자를 바꿀 수 없는 상태이거나, 그 사이에 다른 사람이 먼저 처리했습니다. 최신 상태를 확인해 주세요.";
			case INVALID_OFFICER -> "선택한 담당자를 배정할 수 없습니다. (담당자가 아니거나 사용할 수 없는 계정입니다.)";
			case SAME_OFFICER -> "현재 담당자와 같은 사람입니다. 다른 담당자를 선택해 주세요.";
			case NOT_FOUND -> "민원을 찾을 수 없습니다.";
		};
	}

	/** 민원 등록 화면 (FR-C-02). 접근은 민원인만 가능하다. (EgovConfigSecurity에서 차단) */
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
	public String register(@AuthenticationPrincipal CivicUserDetails loginUser,
			@Valid @ModelAttribute("registerVO") ComplaintRegisterVO registerVO,
			BindingResult bindingResult,
			@RequestParam(name = "files", required = false) MultipartFile[] files,
			ModelMap model, RedirectAttributes redirectAttributes) throws Exception {

		// 분류는 화면의 선택 목록에서 고르지만 요청은 조작될 수 있으므로, 실제 사용 중인 코드인지 서버에서 확인한다.
		if (!bindingResult.hasFieldErrors("categoryCode") && !complaintService.isActiveCategory(registerVO.getCategoryCode())) {
			bindingResult.rejectValue("categoryCode", "invalid", "분류를 선택해 주세요.");
		}

		// 첨부파일은 개수, 크기, 확장자, 내용을 확인한다. 브라우저가 보내는 파일 형식(Content-Type)은 믿지 않는다. (BR-07, SR-03)
		List<UploadedFile> uploads = MultipartUploadedFile.listOf(files);
		if (!uploads.isEmpty()) {
			String fileError = attachService.validateFiles(0, uploads);
			if (fileError != null) {
				bindingResult.reject("invalidFile", fileError + " (파일은 다시 선택해 주세요.)");
			}
		}

		if (bindingResult.hasErrors()) {
			model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
			return "complaint/complaintRegister";
		}

		// 등록자는 요청 값이 아니라 로그인한 사용자로 정한다.
		registerVO.setRequesterId(loginUser.getUserId());
		Long complaintId = complaintService.insertComplaint(registerVO, uploads);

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

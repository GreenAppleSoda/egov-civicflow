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

import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintService;
import egovframework.civicflow.complaint.service.ComplaintVO;
import jakarta.annotation.Resource;

@Controller
public class ComplaintController {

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
		binder.setDisallowedFields("requesterId", "officerId",
				"firstIndex", "lastIndex", "recordCountPerPage", "pageUnit", "pageSize");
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

}

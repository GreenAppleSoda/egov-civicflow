package egovframework.civicflow.stat.web;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import egovframework.civicflow.attach.service.AttachService;
import egovframework.civicflow.complaint.service.ComplaintService;
import egovframework.civicflow.security.CivicUserDetails;
import egovframework.civicflow.stat.service.StatDailyVO;
import egovframework.civicflow.stat.service.StatPeriod;
import egovframework.civicflow.stat.service.StatService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;

/** 관리자 통계 화면 (FR-A-05)과 배치 수동 실행. /admin/** 은 관리자만 접근할 수 있다. (EgovConfigSecurity) */
@Controller
public class StatController {

	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	@Resource(name = "statService")
	private StatService statService;

	@Resource(name = "complaintService")
	private ComplaintService complaintService;

	@Resource(name = "attachService")
	private AttachService attachService;

	/**
	 * 통계 화면: 선택한 기간의 일별, 분류별 통계와 현재 상태별 건수, 기한 초과 건수.
	 * 기간을 지정하지 않으면 어제까지 30일을 보여 준다. 날짜가 잘못되었거나 너무 길면 안전한 기간으로 바로잡는다.
	 */
	@GetMapping("/admin/stat/list.do")
	public String list(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "startDate", required = false) String startDate,
			@RequestParam(name = "endDate", required = false) String endDate,
			@RequestParam(name = "searchCategory", required = false) String searchCategory,
			ModelMap model, HttpServletResponse response) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}

		LocalDate today = LocalDate.now(KOREA);
		StatPeriod period = StatPeriod.of(startDate, endDate, today);
		String category = normalizeCategory(searchCategory);

		List<StatDailyVO> dailyList = statService.selectDailyList(period.getStart(), period.getEnd(), category);

		model.addAttribute("startDate", period.getStartText());
		model.addAttribute("endDate", period.getEndText());
		model.addAttribute("searchCategory", category);
		model.addAttribute("categoryList", complaintService.selectCodeList("COMPLAINT_CATEGORY"));
		model.addAttribute("dailyList", dailyList);
		model.addAttribute("total", total(dailyList));
		model.addAttribute("categoryStats", statService.selectCategoryList(period.getStart(), period.getEnd(), category));
		model.addAttribute("statusCounts", statService.selectStatusCounts());
		model.addAttribute("overdueCount", statService.selectOverdueCount());
		model.addAttribute("lastStatDate", statService.selectLastStatDate());
		model.addAttribute("lastStatTime", statService.selectLastStatTime());
		// 수동 집계 폼의 기본 기간: 최근 90일 (오늘 포함)
		model.addAttribute("aggregateStart", today.minusDays(89).toString());
		model.addAttribute("aggregateEnd", today.toString());
		return "stat/statList";
	}

	/** 일별 통계 집계를 수동으로 실행한다. (BT-01) 같은 기간을 다시 실행해도 결과가 같다. */
	@PostMapping("/admin/stat/aggregate.do")
	public String aggregate(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "startDate", required = false) String startDate,
			@RequestParam(name = "endDate", required = false) String endDate,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}

		StatPeriod period = StatPeriod.of(startDate, endDate, LocalDate.now(KOREA));
		int days = statService.aggregateRange(period.getStart(), period.getEnd());

		redirectAttributes.addFlashAttribute("message",
				days + "일치 통계를 집계했습니다. (" + period.getStartText() + " ~ " + period.getEndText() + ")");
		return "redirect:/admin/stat/list.do";
	}

	/** 기한 초과 표시를 수동으로 실행한다. (BT-02) */
	@PostMapping("/admin/stat/overdue.do")
	public String markOverdue(@AuthenticationPrincipal CivicUserDetails loginUser,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}

		int count = statService.markOverdue();
		redirectAttributes.addFlashAttribute("message", "기한이 지난 진행 중 민원 " + count + "건에 기한 초과를 표시했습니다.");
		return "redirect:/admin/stat/list.do";
	}

	/** 첨부파일 정리를 수동으로 실행한다. (BT-03) 저장 폴더에서 DB에 없고 충분히 오래된 파일을 지운다. */
	@PostMapping("/admin/stat/attach-cleanup.do")
	public String cleanupAttachFiles(@AuthenticationPrincipal CivicUserDetails loginUser,
			ModelMap model, HttpServletResponse response, RedirectAttributes redirectAttributes) throws Exception {

		if (!"ADMIN".equals(loginUser.getRole())) {
			return forbidden(model, response);
		}

		int count = attachService.cleanupOrphanFiles();
		redirectAttributes.addFlashAttribute("message", "DB에 없는 첨부파일(고아 파일) " + count + "개를 삭제했습니다.");
		return "redirect:/admin/stat/list.do";
	}

	/** 분류 코드는 공통코드 형식(대문자, 숫자, 밑줄)만 인정하고, 아니면 전체로 본다. */
	private String normalizeCategory(String value) {
		return (value != null && value.matches("[A-Z0-9_]{1,30}")) ? value : "";
	}

	private StatDailyVO total(List<StatDailyVO> dailyList) {
		StatDailyVO total = new StatDailyVO();
		total.setStatDate("합계");
		for (StatDailyVO row : dailyList) {
			total.setReceivedCnt(total.getReceivedCnt() + row.getReceivedCnt());
			total.setCompletedCnt(total.getCompletedCnt() + row.getCompletedCnt());
			total.setRejectedCnt(total.getRejectedCnt() + row.getRejectedCnt());
			total.setCanceledCnt(total.getCanceledCnt() + row.getCanceledCnt());
		}
		return total;
	}

	private String forbidden(ModelMap model, HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);
		model.addAttribute("errorTitle", "접근할 수 없습니다");
		model.addAttribute("errorMessage", "이 작업을 할 수 있는 권한이 없습니다.");
		return "common/error";
	}

}

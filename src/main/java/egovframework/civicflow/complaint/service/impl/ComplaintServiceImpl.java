package egovframework.civicflow.complaint.service.impl;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.egovframe.rte.fdl.cmmn.EgovAbstractServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import egovframework.civicflow.attach.service.AttachService;
import egovframework.civicflow.attach.service.UploadedFile;
import egovframework.civicflow.common.CodeVO;
import egovframework.civicflow.complaint.service.ComplaintActionResult;
import egovframework.civicflow.complaint.service.ComplaintAnswerVO;
import egovframework.civicflow.complaint.service.ComplaintAssignResult;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintHistoryVO;
import egovframework.civicflow.complaint.service.ComplaintModifyVO;
import egovframework.civicflow.complaint.service.ComplaintRegisterVO;
import egovframework.civicflow.complaint.service.ComplaintScope;
import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintService;
import egovframework.civicflow.complaint.service.ComplaintVO;
import egovframework.civicflow.complaint.service.OfficerVO;
import jakarta.annotation.Resource;

@Service("complaintService")
public class ComplaintServiceImpl extends EgovAbstractServiceImpl implements ComplaintService {

	@Resource(name = "complaintMapper")
	private ComplaintMapper complaintMapper;

	@Resource(name = "attachService")
	private AttachService attachService;

	@Override
	public List<ComplaintVO> selectComplaintList(ComplaintSearchVO searchVO) throws Exception {
		return complaintMapper.selectComplaintList(searchVO);
	}

	@Override
	public int selectComplaintListTotCnt(ComplaintSearchVO searchVO) throws Exception {
		return complaintMapper.selectComplaintListTotCnt(searchVO);
	}

	@Override
	public ComplaintDetailVO selectComplaint(Long complaintId, ComplaintScope scope) throws Exception {
		return complaintMapper.selectComplaint(complaintId, scope.requesterId(), scope.officerId());
	}

	@Override
	public List<ComplaintHistoryVO> selectComplaintHistoryList(Long complaintId) throws Exception {
		return complaintMapper.selectComplaintHistoryList(complaintId);
	}

	@Override
	public ComplaintAnswerVO selectComplaintAnswer(Long complaintId) throws Exception {
		return complaintMapper.selectComplaintAnswer(complaintId);
	}

	@Override
	public List<CodeVO> selectCodeList(String groupCode) throws Exception {
		return complaintMapper.selectCodeList(groupCode);
	}

	@Override
	public List<OfficerVO> selectActiveOfficerList() throws Exception {
		return complaintMapper.selectActiveOfficerList();
	}

	/**
	 * 담당자 배정·재배정. 민원 변경과 이력 저장을 한 트랜잭션으로 묶는다.
	 * 변경 SQL은 '현재 상태(와 현재 담당자)가 예상한 그대로일 때만' 바뀌도록 조건을 걸어서,
	 * 읽은 뒤 저장하기 전에 다른 사람이 먼저 바꿨다면 0건이 갱신되고 INVALID_STATE로 끝낸다.
	 * 실패 결과는 아무것도 저장하지 않은 상태에서만 돌려주므로 롤백이 필요하지 않다.
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintAssignResult assignOfficer(Long complaintId, Long officerId, String memo, Long actorId) throws Exception {
		if (memo != null && memo.length() > 500) {
			throw new IllegalArgumentException("메모는 500자 이내여야 합니다.");
		}

		ComplaintDetailVO complaint = complaintMapper.selectComplaint(complaintId, null, null);
		if (complaint == null) {
			return ComplaintAssignResult.NOT_FOUND;
		}

		String status = complaint.getStatus();
		boolean firstAssign = "RECEIVED".equals(status);
		if (!firstAssign && !"ASSIGNED".equals(status)) {
			return ComplaintAssignResult.INVALID_STATE;
		}

		if (complaintMapper.countActiveOfficer(officerId) == 0) {
			return ComplaintAssignResult.INVALID_OFFICER;
		}

		if (firstAssign) {
			if (complaintMapper.updateComplaintAssign(complaintId, officerId) != 1) {
				return ComplaintAssignResult.INVALID_STATE;
			}
		} else {
			if (officerId.equals(complaint.getOfficerId())) {
				return ComplaintAssignResult.SAME_OFFICER;
			}
			if (complaintMapper.updateComplaintReassign(complaintId, officerId, complaint.getOfficerId()) != 1) {
				return ComplaintAssignResult.INVALID_STATE;
			}
		}

		// 이력: 최초 배정은 접수 -> 배정, 재배정은 배정 -> 배정(새 담당자와 사유 기록)
		ComplaintHistoryVO history = new ComplaintHistoryVO();
		history.setComplaintId(complaintId);
		history.setFromStatus(firstAssign ? "RECEIVED" : "ASSIGNED");
		history.setToStatus("ASSIGNED");
		history.setActorId(actorId);
		history.setOfficerId(officerId);
		String trimmed = (memo == null) ? "" : memo.trim();
		history.setMemo(trimmed.isEmpty() ? (firstAssign ? "최초 배정" : "재배정") : trimmed);
		complaintMapper.insertComplaintHistory(history);

		return firstAssign ? ComplaintAssignResult.ASSIGNED : ComplaintAssignResult.REASSIGNED;
	}

	/**
	 * 처리 시작. 담당자 본인에게 배정된 민원만 조회되도록 담당자 범위로 읽어서,
	 * 없는 민원과 남의 민원을 구분하지 않고 NOT_FOUND로 돌려준다. (BR-02)
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintActionResult startProcessing(Long complaintId, Long officerId) throws Exception {
		ComplaintDetailVO complaint = complaintMapper.selectComplaint(complaintId, null, officerId);
		if (complaint == null) {
			return ComplaintActionResult.NOT_FOUND;
		}
		if (!"ASSIGNED".equals(complaint.getStatus())) {
			return ComplaintActionResult.INVALID_STATE;
		}
		if (complaintMapper.updateComplaintStatus(complaintId, "ASSIGNED", "IN_PROGRESS", officerId) != 1) {
			return ComplaintActionResult.INVALID_STATE;
		}
		saveHistory(complaintId, "ASSIGNED", "IN_PROGRESS", officerId, officerId, "처리 시작");
		return ComplaintActionResult.DONE;
	}

	/**
	 * 답변 등록과 완료. 답변 저장, 상태 변경(종결 일시 기록), 이력 저장을 한 트랜잭션으로 묶는다.
	 * 입력 검증과 상태 변경 조건 확인을 모두 통과한 뒤에만 저장하므로, 실패 결과는 아무것도 저장하지 않은 상태에서 돌려준다.
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintActionResult completeComplaint(Long complaintId, Long officerId, String answerContent) throws Exception {
		ComplaintDetailVO complaint = complaintMapper.selectComplaint(complaintId, null, officerId);
		if (complaint == null) {
			return ComplaintActionResult.NOT_FOUND;
		}
		if (!"IN_PROGRESS".equals(complaint.getStatus())) {
			return ComplaintActionResult.INVALID_STATE;
		}
		String content = cleanText(answerContent, 4000);
		if (content == null) {
			return ComplaintActionResult.INVALID_INPUT;
		}
		if (complaintMapper.updateComplaintClose(complaintId, "IN_PROGRESS", "COMPLETED", officerId) != 1) {
			return ComplaintActionResult.INVALID_STATE;
		}
		complaintMapper.insertComplaintAnswer(complaintId, officerId, content);
		saveHistory(complaintId, "IN_PROGRESS", "COMPLETED", officerId, officerId, "답변 등록 및 처리 완료");
		return ComplaintActionResult.DONE;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintActionResult rejectByOfficer(Long complaintId, Long officerId, String reason) throws Exception {
		ComplaintDetailVO complaint = complaintMapper.selectComplaint(complaintId, null, officerId);
		if (complaint == null) {
			return ComplaintActionResult.NOT_FOUND;
		}
		String from = complaint.getStatus();
		if (!"ASSIGNED".equals(from) && !"IN_PROGRESS".equals(from)) {
			return ComplaintActionResult.INVALID_STATE;
		}
		String cleaned = cleanText(reason, 500);
		if (cleaned == null) {
			return ComplaintActionResult.INVALID_INPUT;
		}
		if (complaintMapper.updateComplaintClose(complaintId, from, "REJECTED", officerId) != 1) {
			return ComplaintActionResult.INVALID_STATE;
		}
		saveHistory(complaintId, from, "REJECTED", officerId, officerId, cleaned);
		return ComplaintActionResult.DONE;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintActionResult rejectByAdmin(Long complaintId, Long adminId, String reason) throws Exception {
		ComplaintDetailVO complaint = complaintMapper.selectComplaint(complaintId, null, null);
		if (complaint == null) {
			return ComplaintActionResult.NOT_FOUND;
		}
		if (!"RECEIVED".equals(complaint.getStatus())) {
			return ComplaintActionResult.INVALID_STATE;
		}
		String cleaned = cleanText(reason, 500);
		if (cleaned == null) {
			return ComplaintActionResult.INVALID_INPUT;
		}
		// 접수 상태에는 담당자가 없으므로 담당자 조건 없이 상태만 확인한다.
		if (complaintMapper.updateComplaintClose(complaintId, "RECEIVED", "REJECTED", null) != 1) {
			return ComplaintActionResult.INVALID_STATE;
		}
		saveHistory(complaintId, "RECEIVED", "REJECTED", adminId, null, cleaned);
		return ComplaintActionResult.DONE;
	}

	/**
	 * 민원 취소. 본인이 등록한 민원만 조회되도록 등록자 범위로 읽어서, 없는 민원과 남의 민원을 구분하지 않고 NOT_FOUND로 돌려준다.
	 * 변경 SQL에도 등록자와 접수 상태 조건이 들어 있어서, 읽은 뒤 담당자가 배정되는 등 상태가 바뀌었다면 취소되지 않는다.
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintActionResult cancelComplaint(Long complaintId, Long requesterId) throws Exception {
		ComplaintDetailVO complaint = complaintMapper.selectComplaint(complaintId, requesterId, null);
		if (complaint == null) {
			return ComplaintActionResult.NOT_FOUND;
		}
		if (!"RECEIVED".equals(complaint.getStatus())) {
			return ComplaintActionResult.INVALID_STATE;
		}
		if (complaintMapper.updateComplaintCancel(complaintId, requesterId) != 1) {
			return ComplaintActionResult.INVALID_STATE;
		}
		saveHistory(complaintId, "RECEIVED", "CANCELED", requesterId, null, "민원인 취소");
		return ComplaintActionResult.DONE;
	}

	/**
	 * 민원 내용 수정. 입력 검증, 상태 확인, 변경 여부 확인을 모두 통과한 뒤에만 저장한다.
	 * 수정과 이력 저장은 한 트랜잭션이다.
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public ComplaintActionResult modifyComplaint(ComplaintModifyVO vo) throws Exception {
		ComplaintDetailVO complaint = complaintMapper.selectComplaint(vo.getComplaintId(), vo.getRequesterId(), null);
		if (complaint == null) {
			return ComplaintActionResult.NOT_FOUND;
		}
		if (!"RECEIVED".equals(complaint.getStatus())) {
			return ComplaintActionResult.INVALID_STATE;
		}

		String title = cleanText(vo.getTitle(), 200);
		String content = cleanText(vo.getContent(), 4000);
		if (title == null || content == null || vo.getCategoryCode() == null || !isActiveCategory(vo.getCategoryCode())) {
			return ComplaintActionResult.INVALID_INPUT;
		}

		// 줄바꿈 표기(\r\n, \n)만 다른 경우는 같은 내용으로 본다.
		if (vo.getCategoryCode().equals(complaint.getCategoryCode())
				&& title.equals(complaint.getTitle())
				&& Objects.equals(normalizeLineBreak(content), normalizeLineBreak(complaint.getContent()))) {
			return ComplaintActionResult.NO_CHANGE;
		}

		if (complaintMapper.updateComplaintContent(vo.getComplaintId(), vo.getRequesterId(), vo.getCategoryCode(), title, content) != 1) {
			return ComplaintActionResult.INVALID_STATE;
		}
		saveHistory(vo.getComplaintId(), "RECEIVED", "RECEIVED", vo.getRequesterId(), null, "민원 내용 수정");
		return ComplaintActionResult.DONE;
	}

	private String normalizeLineBreak(String value) {
		return value == null ? null : value.replace("\r\n", "\n");
	}

	/** 앞뒤 공백을 지운 문자열을 돌려준다. 비어 있거나 최대 길이를 넘으면 null (입력 오류) */
	private String cleanText(String value, int maxLength) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		if (trimmed.isEmpty() || trimmed.length() > maxLength) {
			return null;
		}
		return trimmed;
	}

	private void saveHistory(Long complaintId, String from, String to, Long actorId, Long officerId, String memo) throws Exception {
		ComplaintHistoryVO history = new ComplaintHistoryVO();
		history.setComplaintId(complaintId);
		history.setFromStatus(from);
		history.setToStatus(to);
		history.setActorId(actorId);
		history.setOfficerId(officerId);
		history.setMemo(memo);
		complaintMapper.insertComplaintHistory(history);
	}

	@Override
	public boolean isActiveCategory(String categoryCode) throws Exception {
		return complaintMapper.countActiveCode("COMPLAINT_CATEGORY", categoryCode) > 0;
	}

	/**
	 * 민원 INSERT와 최초 이력 INSERT는 둘 다 성공하거나 둘 다 취소되어야 하므로 하나의 트랜잭션으로 묶는다.
	 * (둘 중 하나가 실패하면 이력 없는 민원, 민원 없는 이력이 남지 않는다.)
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long insertComplaint(ComplaintRegisterVO vo) throws Exception {
		return insertComplaint(vo, Collections.emptyList());
	}

	/**
	 * 민원 등록 + 첨부파일. 순서는 민원 -> 최초 이력 -> 첨부파일이다.
	 * 첨부파일을 마지막에 저장하므로, 앞 단계가 실패하면 디스크에는 아무것도 쓰이지 않고,
	 * 첨부파일 저장 중에 실패하면 AttachService가 이번에 쓴 파일을 지우며 예외가 트랜잭션을 되돌린다.
	 * (커밋 자체가 실패하는 극히 드문 경우에 남는 파일은 정리 배치의 대상이다.)
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long insertComplaint(ComplaintRegisterVO vo, List<UploadedFile> files) throws Exception {
		List<UploadedFile> uploads = (files == null) ? Collections.emptyList() : files;
		if (!uploads.isEmpty()) {
			// 화면에서 확인하지만, 서비스를 다른 곳에서 호출해도 규칙에 맞지 않는 파일이 저장되지 않게 다시 확인한다.
			String error = attachService.validateFiles(0, uploads);
			if (error != null) {
				throw new IllegalArgumentException(error);
			}
		}

		Long complaintId = insertComplaintRow(vo);

		if (!uploads.isEmpty()) {
			attachService.saveFiles(complaintId, uploads);
		}
		return complaintId;
	}

	/** 민원과 최초 이력을 저장하고 새 민원 ID를 돌려준다. */
	private Long insertComplaintRow(ComplaintRegisterVO vo) throws Exception {
		// 컨트롤러에서 한 번 검증하지만, 서비스를 다른 곳에서 호출해도 잘못된 분류가 저장되지 않게 다시 확인한다.
		if (!isActiveCategory(vo.getCategoryCode())) {
			throw new IllegalArgumentException("사용할 수 없는 민원 분류입니다: " + vo.getCategoryCode());
		}

		// 1) 민원 저장 (상태는 접수, 처리 기한은 접수일 + 7일, 생성된 ID가 vo에 채워진다)
		complaintMapper.insertComplaint(vo);

		// 2) 최초 이력 저장 (이전 상태 없음 -> 접수, 처리자는 등록한 민원인)
		ComplaintHistoryVO history = new ComplaintHistoryVO();
		history.setComplaintId(vo.getComplaintId());
		history.setFromStatus(null);
		history.setToStatus("RECEIVED");
		history.setActorId(vo.getRequesterId());
		history.setOfficerId(null);
		history.setMemo("민원 등록");
		complaintMapper.insertComplaintHistory(history);

		return vo.getComplaintId();
	}

}

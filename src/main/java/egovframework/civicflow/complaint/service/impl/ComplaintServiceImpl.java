package egovframework.civicflow.complaint.service.impl;

import java.util.List;

import org.egovframe.rte.fdl.cmmn.EgovAbstractServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import egovframework.civicflow.common.CodeVO;
import egovframework.civicflow.complaint.service.ComplaintAnswerVO;
import egovframework.civicflow.complaint.service.ComplaintAssignResult;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintHistoryVO;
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

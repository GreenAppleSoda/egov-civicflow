package egovframework.civicflow.complaint.service.impl;

import java.util.List;

import org.egovframe.rte.fdl.cmmn.EgovAbstractServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import egovframework.civicflow.common.CodeVO;
import egovframework.civicflow.complaint.service.ComplaintAnswerVO;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintHistoryVO;
import egovframework.civicflow.complaint.service.ComplaintRegisterVO;
import egovframework.civicflow.complaint.service.ComplaintScope;
import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintService;
import egovframework.civicflow.complaint.service.ComplaintVO;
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

package egovframework.civicflow.complaint.service.impl;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.egovframe.rte.psl.dataaccess.mapper.EgovMapper;

import egovframework.civicflow.common.CodeVO;
import egovframework.civicflow.complaint.service.ComplaintAnswerVO;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintHistoryVO;
import egovframework.civicflow.complaint.service.ComplaintRegisterVO;
import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintVO;
import egovframework.civicflow.complaint.service.OfficerVO;

/** 민원 데이터 처리 매퍼. SQL은 Complaint_SQL.xml에 있다. (namespace = 이 인터페이스의 전체 이름) */
@EgovMapper("complaintMapper")
public interface ComplaintMapper {

	List<ComplaintVO> selectComplaintList(ComplaintSearchVO searchVO) throws Exception;

	int selectComplaintListTotCnt(ComplaintSearchVO searchVO) throws Exception;

	/** requesterId, officerId가 null이 아니면 그 범위 안의 민원만 조회한다. */
	ComplaintDetailVO selectComplaint(@Param("complaintId") Long complaintId,
			@Param("requesterId") Long requesterId, @Param("officerId") Long officerId) throws Exception;

	List<ComplaintHistoryVO> selectComplaintHistoryList(@Param("complaintId") Long complaintId) throws Exception;

	ComplaintAnswerVO selectComplaintAnswer(@Param("complaintId") Long complaintId) throws Exception;

	List<CodeVO> selectCodeList(@Param("groupCode") String groupCode) throws Exception;

	int countActiveCode(@Param("groupCode") String groupCode, @Param("code") String code) throws Exception;

	/** 민원을 저장하고 생성된 ID를 vo.complaintId에 채운다. */
	int insertComplaint(ComplaintRegisterVO vo) throws Exception;

	int insertComplaintHistory(ComplaintHistoryVO vo) throws Exception;

	/** 사용 중인 담당자 계정 목록 (배정 선택용) */
	List<OfficerVO> selectActiveOfficerList() throws Exception;

	/** 사용 중인 담당자 계정이면 1, 아니면 0 */
	int countActiveOfficer(@Param("userId") Long userId) throws Exception;

	/**
	 * 현재 상태가 fromStatus일 때만 toStatus로 바꾼다. officerId가 있으면 그 담당자의 민원일 때만 바꾼다.
	 * 바뀐 행이 없으면 0 (그 사이 상태가 바뀜)
	 */
	int updateComplaintStatus(@Param("complaintId") Long complaintId, @Param("fromStatus") String fromStatus,
			@Param("toStatus") String toStatus, @Param("officerId") Long officerId) throws Exception;

	/** updateComplaintStatus와 같고, 종결 일시(closed_at)도 함께 기록한다. (완료, 반려) */
	int updateComplaintClose(@Param("complaintId") Long complaintId, @Param("fromStatus") String fromStatus,
			@Param("toStatus") String toStatus, @Param("officerId") Long officerId) throws Exception;

	int insertComplaintAnswer(@Param("complaintId") Long complaintId, @Param("officerId") Long officerId,
			@Param("content") String content) throws Exception;

	/**
	 * 본인이 등록한 접수 상태의 민원 행을 잠그고(SELECT ... FOR UPDATE) 1을 돌려준다. 아니면 0.
	 * 수정 도중에 관리자가 담당자를 배정하거나 같은 사용자가 다른 창에서 수정해도, 이 트랜잭션이 끝날 때까지 기다리게 한다.
	 */
	int lockReceivedComplaint(@Param("complaintId") Long complaintId, @Param("requesterId") Long requesterId) throws Exception;

	/** 본인이 등록한 접수 상태의 민원 내용을 바꾼다. 바뀐 행이 없으면 0 (그 사이 상태가 바뀜) */
	int updateComplaintContent(@Param("complaintId") Long complaintId, @Param("requesterId") Long requesterId,
			@Param("categoryCode") String categoryCode, @Param("title") String title, @Param("content") String content) throws Exception;

	/** 본인이 등록한 접수 상태의 민원을 취소로 바꾸고 종결 일시를 기록한다. 바뀐 행이 없으면 0 */
	int updateComplaintCancel(@Param("complaintId") Long complaintId, @Param("requesterId") Long requesterId) throws Exception;

	/** 접수 상태인 민원을 배정 상태로 바꾸며 담당자를 지정한다. 바뀐 행이 없으면 0 (그 사이 상태가 바뀜) */
	int updateComplaintAssign(@Param("complaintId") Long complaintId, @Param("officerId") Long officerId) throws Exception;

	/** 배정 상태이고 담당자가 currentOfficerId인 민원의 담당자를 바꾼다. 바뀐 행이 없으면 0 (그 사이 바뀜) */
	int updateComplaintReassign(@Param("complaintId") Long complaintId, @Param("officerId") Long officerId,
			@Param("currentOfficerId") Long currentOfficerId) throws Exception;

}

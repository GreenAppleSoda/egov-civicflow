package egovframework.civicflow.complaint.service.impl;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.egovframe.rte.psl.dataaccess.mapper.EgovMapper;

import egovframework.civicflow.common.CodeVO;
import egovframework.civicflow.complaint.service.ComplaintAnswerVO;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintHistoryVO;
import egovframework.civicflow.complaint.service.ComplaintSearchVO;
import egovframework.civicflow.complaint.service.ComplaintVO;

/** 민원 데이터 처리 매퍼. SQL은 Complaint_SQL.xml에 있다. (namespace = 이 인터페이스의 전체 이름) */
@EgovMapper("complaintMapper")
public interface ComplaintMapper {

	List<ComplaintVO> selectComplaintList(ComplaintSearchVO searchVO) throws Exception;

	int selectComplaintListTotCnt(ComplaintSearchVO searchVO) throws Exception;

	ComplaintDetailVO selectComplaint(@Param("complaintId") Long complaintId) throws Exception;

	List<ComplaintHistoryVO> selectComplaintHistoryList(@Param("complaintId") Long complaintId) throws Exception;

	ComplaintAnswerVO selectComplaintAnswer(@Param("complaintId") Long complaintId) throws Exception;

	List<CodeVO> selectCodeList(@Param("groupCode") String groupCode) throws Exception;

}

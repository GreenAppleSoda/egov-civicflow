package egovframework.civicflow.complaint.service.impl;

import java.util.List;

import org.egovframe.rte.fdl.cmmn.EgovAbstractServiceImpl;
import org.springframework.stereotype.Service;

import egovframework.civicflow.common.CodeVO;
import egovframework.civicflow.complaint.service.ComplaintAnswerVO;
import egovframework.civicflow.complaint.service.ComplaintDetailVO;
import egovframework.civicflow.complaint.service.ComplaintHistoryVO;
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
	public ComplaintDetailVO selectComplaint(Long complaintId) throws Exception {
		return complaintMapper.selectComplaint(complaintId);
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

}

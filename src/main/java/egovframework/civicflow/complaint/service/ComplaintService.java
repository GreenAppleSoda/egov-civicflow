package egovframework.civicflow.complaint.service;

import java.util.List;

import egovframework.civicflow.common.CodeVO;

public interface ComplaintService {

	/**
	 * 민원 목록을 조회한다. (페이징)
	 * @param searchVO - 검색 조건과 페이징 값
	 * @return 민원 목록
	 */
	List<ComplaintVO> selectComplaintList(ComplaintSearchVO searchVO) throws Exception;

	/**
	 * 검색 조건에 맞는 민원의 총 건수를 조회한다.
	 * @param searchVO - 검색 조건
	 * @return 총 건수
	 */
	int selectComplaintListTotCnt(ComplaintSearchVO searchVO) throws Exception;

	/**
	 * 민원 한 건을 조회한다. 조회 범위(scope) 안에 있는 민원만 돌려준다. (BR-02)
	 * 없는 민원이거나 볼 권한이 없는 민원이면 구분하지 않고 똑같이 null을 돌려준다.
	 * (다른 사람의 민원 번호가 존재하는지 알아내지 못하게 하기 위함)
	 * @param complaintId - 민원 ID
	 * @param scope - 로그인 사용자가 볼 수 있는 범위
	 * @return 민원 상세 (없거나 볼 수 없으면 null)
	 */
	ComplaintDetailVO selectComplaint(Long complaintId, ComplaintScope scope) throws Exception;

	/**
	 * 민원의 처리 이력을 오래된 순으로 조회한다.
	 * @param complaintId - 민원 ID
	 * @return 처리 이력
	 */
	List<ComplaintHistoryVO> selectComplaintHistoryList(Long complaintId) throws Exception;

	/**
	 * 민원의 답변을 조회한다.
	 * @param complaintId - 민원 ID
	 * @return 답변 (아직 없으면 null)
	 */
	ComplaintAnswerVO selectComplaintAnswer(Long complaintId) throws Exception;

	/**
	 * 사용 중인 민원 분류 코드인지 확인한다.
	 * @param categoryCode - 분류 코드
	 * @return 사용 중인 분류이면 true
	 */
	boolean isActiveCategory(String categoryCode) throws Exception;

	/**
	 * 민원을 등록한다. 민원과 최초 처리 이력(접수)을 한 트랜잭션으로 저장한다. (FR-C-02, BR-01, BR-06)
	 * @param vo - 등록할 정보 (분류, 제목, 내용, 등록자)
	 * @return 새로 만들어진 민원 ID
	 */
	Long insertComplaint(ComplaintRegisterVO vo) throws Exception;

	/**
	 * 공통코드 목록을 조회한다. (사용 중인 코드만, 정렬 순서대로)
	 * @param groupCode - 코드 그룹 (예: COMPLAINT_CATEGORY)
	 * @return 코드 목록
	 */
	List<CodeVO> selectCodeList(String groupCode) throws Exception;

}

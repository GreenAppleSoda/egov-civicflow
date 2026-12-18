package egovframework.civicflow.complaint.service;

import java.util.List;

import egovframework.civicflow.attach.service.UploadedFile;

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
	 * 민원을 등록하면서 첨부파일도 저장한다. (FR-C-02, BR-07, BR-08)
	 * 민원, 최초 이력, 첨부파일 정보 저장이 한 트랜잭션이고, 어느 하나라도 실패하면 이번에 디스크에 쓴 파일도 지운다.
	 * 첨부파일 규칙(개수, 크기, 확장자, 내용)에 맞지 않으면 아무것도 저장하지 않고 IllegalArgumentException을 던진다.
	 * (화면에서는 AttachService.validateFiles로 먼저 확인해 안내한다.)
	 * @param files - 첨부파일 (없으면 빈 목록 또는 null)
	 */
	Long insertComplaint(ComplaintRegisterVO vo, List<UploadedFile> files) throws Exception;

	/**
	 * 담당자로 배정할 수 있는 사람(사용 중인 담당자 계정)의 목록을 조회한다.
	 * @return 담당자 목록 (이름순)
	 */
	List<OfficerVO> selectActiveOfficerList() throws Exception;

	/**
	 * 담당자를 배정하거나 재배정한다. (FR-A-04, BR-09)
	 * - 접수 상태: 담당자를 지정하고 상태를 배정으로 바꾼다. 이력은 접수 -> 배정.
	 * - 배정 상태: 담당자만 바꾸고 상태는 유지한다. 이력은 배정 -> 배정(새 담당자 기록).
	 * - 그 외 상태(처리중, 완료, 반려, 취소)에서는 담당자를 바꿀 수 없다.
	 * 민원 변경과 이력 저장은 한 트랜잭션이다.
	 * @param complaintId - 민원 ID
	 * @param officerId - 배정할 담당자 ID
	 * @param memo - 이력에 남길 메모 (비어 있으면 기본 문구)
	 * @param actorId - 처리한 관리자 ID
	 * @return 처리 결과
	 */
	ComplaintAssignResult assignOfficer(Long complaintId, Long officerId, String memo, Long actorId) throws Exception;

	/**
	 * 처리 시작 (FR-O-02): 배정된 민원을 처리중으로 바꾼다. 담당자 본인에게 배정된 민원만 처리할 수 있다.
	 * 배정 -> 처리중
	 */
	ComplaintActionResult startProcessing(Long complaintId, Long officerId) throws Exception;

	/**
	 * 답변 등록과 처리 완료 (FR-O-03, BR-03): 답변을 저장하고 민원을 완료로 바꾼다.
	 * 답변 저장, 상태 변경, 이력 저장은 한 트랜잭션이다. 완료하면 종결 일시가 기록되고 더 이상 바꿀 수 없다. (BR-04)
	 * 처리중 -> 완료
	 */
	ComplaintActionResult completeComplaint(Long complaintId, Long officerId, String answerContent) throws Exception;

	/**
	 * 담당자의 반려 (FR-O-04, BR-03): 사유를 이력에 남기고 반려로 종결한다.
	 * 배정 또는 처리중 -> 반려
	 */
	ComplaintActionResult rejectByOfficer(Long complaintId, Long officerId, String reason) throws Exception;

	/**
	 * 관리자의 반려 (BR-03): 아직 배정되지 않은 접수 민원을 사유와 함께 반려한다.
	 * 접수 -> 반려
	 */
	ComplaintActionResult rejectByAdmin(Long complaintId, Long adminId, String reason) throws Exception;

	/**
	 * 민원 취소 (FR-C-05, BR-05): 본인이 등록한 접수 상태의 민원을 취소로 종결한다. 종결 일시가 기록된다.
	 * 접수 -> 취소
	 */
	ComplaintActionResult cancelComplaint(Long complaintId, Long requesterId) throws Exception;

	/**
	 * 민원 내용 수정 (FR-C-05, BR-05, BR-10): 본인이 등록한 접수 상태의 민원의 분류, 제목, 내용을 고친다.
	 * 상태는 그대로이고, 수정했다는 사실은 처리 이력(접수 -> 접수)에 남긴다.
	 * 현재 내용과 같으면 저장하지 않고 NO_CHANGE를 돌려준다.
	 */
	ComplaintActionResult modifyComplaint(ComplaintModifyVO vo) throws Exception;

	/**
	 * 민원 내용과 첨부파일을 함께 수정한다. (FR-C-05, BR-05, BR-07, BR-10)
	 * - 시작할 때 민원 행을 잠가서, 수정하는 동안 배정 등으로 상태가 바뀌거나 다른 창에서 동시에 수정하지 못하게 한다.
	 * - 삭제할 파일 번호는 이 민원의 파일만 인정한다. (다른 민원의 번호는 무시)
	 * - 남는 파일과 새 파일의 합이 3개를 넘거나 새 파일이 규칙에 맞지 않으면 INVALID_INPUT이고 아무것도 저장하지 않는다.
	 * - 글과 파일 모두 바뀐 것이 없으면 NO_CHANGE, 파일만 바뀌어도 DONE이며 이력(접수 -> 접수)에 남는다.
	 * - 삭제한 파일은 커밋 뒤에 디스크에서 지우고, 롤백되면 이번에 쓴 새 파일을 지운다.
	 * @param files - 새로 추가할 파일 (없으면 빈 목록 또는 null)
	 * @param deleteFileIds - 삭제할 기존 파일 번호 (없으면 빈 목록 또는 null)
	 */
	ComplaintActionResult modifyComplaint(ComplaintModifyVO vo, List<UploadedFile> files, List<Long> deleteFileIds) throws Exception;

	/**
	 * 공통코드 목록을 조회한다. (사용 중인 코드만, 정렬 순서대로)
	 * @param groupCode - 코드 그룹 (예: COMPLAINT_CATEGORY)
	 * @return 코드 목록
	 */
	List<CodeVO> selectCodeList(String groupCode) throws Exception;

}

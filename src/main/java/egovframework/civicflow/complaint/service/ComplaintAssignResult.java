package egovframework.civicflow.complaint.service;

/** 담당자 배정·재배정 처리 결과. 실패 사유별로 화면에 알려 줄 문구가 다르다. */
public enum ComplaintAssignResult {

	/** 접수 상태의 민원에 담당자를 처음 배정했다. (접수 -> 배정) */
	ASSIGNED,

	/** 배정 상태의 민원에서 담당자를 바꿨다. (상태는 그대로, BR-09) */
	REASSIGNED,

	/** 없는 민원 */
	NOT_FOUND,

	/** 접수 또는 배정 상태가 아니거나, 처리 도중에 다른 사람이 먼저 바꿨다. */
	INVALID_STATE,

	/** 선택한 사람이 없거나, 담당자 역할이 아니거나, 비활성 계정이다. */
	INVALID_OFFICER,

	/** 재배정인데 현재 담당자와 같은 사람을 골랐다. */
	SAME_OFFICER

}

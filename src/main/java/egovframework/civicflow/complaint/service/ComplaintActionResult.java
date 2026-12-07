package egovframework.civicflow.complaint.service;

/** 처리 시작, 완료, 반려 같은 상태 변경 처리의 결과. 실패 사유별로 화면에 알려 줄 문구가 다르다. */
public enum ComplaintActionResult {

	/** 처리되었다. */
	DONE,

	/** 없는 민원이거나, 이 사용자가 처리할 수 있는 민원이 아니다. (둘을 구분하지 않는다.) */
	NOT_FOUND,

	/** 지금 상태에서는 할 수 없는 처리이거나, 처리 도중에 다른 사람이 먼저 상태를 바꿨다. */
	INVALID_STATE,

	/** 답변이나 반려 사유, 수정할 내용이 비어 있거나 너무 길다. (분류가 사용할 수 없는 값인 경우 포함) */
	INVALID_INPUT,

	/** 수정할 내용이 현재 내용과 같아서 저장하지 않았다. */
	NO_CHANGE

}

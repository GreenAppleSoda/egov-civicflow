package egovframework.civicflow.user.service;

/** 사용자 관리 처리(활성/비활성, 잠금 해제)의 결과. 실패 사유별로 화면의 안내 문구가 다르다. */
public enum UserActionResult {

	/** 처리되었다. */
	DONE,

	/** 없는 사용자 */
	NOT_FOUND,

	/** 본인 계정은 비활성화할 수 없다. (스스로 로그인할 수 없게 되는 것을 막는다.) */
	SELF,

	/** 사용 중인 마지막 관리자 계정은 비활성화할 수 없다. (관리할 사람이 없어지는 것을 막는다.) */
	LAST_ADMIN,

	/** 처리중인 민원이 있는 담당자는 비활성화할 수 없다. (처리중 민원은 재배정할 수 없어 멈추게 된다.) */
	HAS_IN_PROGRESS,

	/** 이미 같은 상태라서 바꿀 것이 없다. */
	NO_CHANGE

}

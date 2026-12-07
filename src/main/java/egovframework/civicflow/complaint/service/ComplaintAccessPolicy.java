package egovframework.civicflow.complaint.service;

/**
 * 역할별 민원 조회 범위를 정하는 규칙 (BR-02).
 * - 민원인(CITIZEN): 본인이 등록한 민원
 * - 담당자(OFFICER): 본인에게 배정된 민원
 * - 관리자(ADMIN): 전체
 * 알 수 없는 역할이나 사용자 정보가 없으면 볼 수 있는 범위를 넓게 잡지 않고 예외로 막는다. (fail closed)
 */
public final class ComplaintAccessPolicy {

	private ComplaintAccessPolicy() {
	}

	public static ComplaintScope scopeOf(String role, Long userId) {
		if (role == null || userId == null) {
			throw new IllegalArgumentException("로그인 사용자 정보가 없습니다.");
		}
		return switch (role) {
			case "CITIZEN" -> new ComplaintScope(userId, null);
			case "OFFICER" -> new ComplaintScope(null, userId);
			case "ADMIN" -> ComplaintScope.ALL;
			default -> throw new IllegalArgumentException("알 수 없는 역할입니다: " + role);
		};
	}

	/**
	 * 역할과 민원 상태로 할 수 있는 처리를 정한다. (요구사항 4.1 상태 전이표)
	 * - 관리자: 접수 -> 배정, 배정 상태의 재배정, 접수 -> 반려
	 * - 담당자: 배정 -> 처리중, 처리중 -> 완료, 배정 또는 처리중 -> 반려
	 * - 민원인: 접수 상태에서만 내용 수정, 접수 -> 취소 (BR-05)
	 * - 종결 상태(완료, 반려, 취소)에서는 누구도 처리할 수 없다. (BR-04)
	 * 민원인과 담당자는 본인의 민원만 볼 수 있으므로(조회 범위), 여기서는 소유 여부를 따로 보지 않는다.
	 */
	public static ComplaintActions actionsOf(String role, String status) {
		if (role == null || status == null) {
			return ComplaintActions.NONE;
		}
		boolean received = "RECEIVED".equals(status);
		boolean assigned = "ASSIGNED".equals(status);
		boolean inProgress = "IN_PROGRESS".equals(status);
		boolean admin = "ADMIN".equals(role);
		boolean officer = "OFFICER".equals(role);
		boolean citizen = "CITIZEN".equals(role);
		return new ComplaintActions(
				admin && (received || assigned),
				officer && assigned,
				officer && inProgress,
				officer && (assigned || inProgress),
				admin && received,
				citizen && received,
				citizen && received);
	}

	/** 목록 화면의 제목 (역할에 따라 무엇을 보고 있는지 알려 준다.) */
	public static String listTitle(String role) {
		return switch (role == null ? "" : role) {
			case "CITIZEN" -> "내 민원 목록";
			case "OFFICER" -> "배정된 민원 목록";
			case "ADMIN" -> "전체 민원 목록";
			default -> "민원 목록";
		};
	}

}

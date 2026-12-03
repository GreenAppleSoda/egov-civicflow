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

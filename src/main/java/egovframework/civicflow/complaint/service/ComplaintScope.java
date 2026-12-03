package egovframework.civicflow.complaint.service;

/**
 * 로그인한 사용자가 볼 수 있는 민원의 범위 (BR-02).
 * requesterId가 있으면 그 사람이 등록한 민원만, officerId가 있으면 그 사람에게 배정된 민원만 볼 수 있다.
 * 둘 다 null이면 전체를 볼 수 있다.
 */
public record ComplaintScope(Long requesterId, Long officerId) {

	/** 전체 민원 (관리자) */
	public static final ComplaintScope ALL = new ComplaintScope(null, null);

}

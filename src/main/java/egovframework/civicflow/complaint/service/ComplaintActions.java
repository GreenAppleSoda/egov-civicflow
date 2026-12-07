package egovframework.civicflow.complaint.service;

/**
 * 로그인한 사용자가 이 민원에 대해 할 수 있는 처리 (요구사항 4.1의 상태 전이표와 BR-05).
 * 상세 화면이 어떤 버튼과 입력란을 보여 줄지 정하는 데 쓴다.
 * 화면의 표시 여부일 뿐이고, 실제 허용 여부는 URL 규칙과 서비스가 다시 확인한다.
 */
public final class ComplaintActions {

	public static final ComplaintActions NONE = new ComplaintActions(false, false, false, false, false, false, false);

	private final boolean canAssign;
	private final boolean canStart;
	private final boolean canComplete;
	private final boolean canRejectByOfficer;
	private final boolean canRejectByAdmin;
	private final boolean canModify;
	private final boolean canCancel;

	public ComplaintActions(boolean canAssign, boolean canStart, boolean canComplete,
			boolean canRejectByOfficer, boolean canRejectByAdmin, boolean canModify, boolean canCancel) {
		this.canAssign = canAssign;
		this.canStart = canStart;
		this.canComplete = canComplete;
		this.canRejectByOfficer = canRejectByOfficer;
		this.canRejectByAdmin = canRejectByAdmin;
		this.canModify = canModify;
		this.canCancel = canCancel;
	}

	/** 담당자 배정, 재배정 (관리자, 접수 또는 배정 상태) */
	public boolean isCanAssign() {
		return canAssign;
	}

	/** 처리 시작 (담당자, 배정 상태) */
	public boolean isCanStart() {
		return canStart;
	}

	/** 답변 등록과 처리 완료 (담당자, 처리중 상태) */
	public boolean isCanComplete() {
		return canComplete;
	}

	/** 반려 (담당자, 배정 또는 처리중 상태) */
	public boolean isCanRejectByOfficer() {
		return canRejectByOfficer;
	}

	/** 반려 (관리자, 접수 상태) */
	public boolean isCanRejectByAdmin() {
		return canRejectByAdmin;
	}

	/** 내용 수정 (민원인, 접수 상태) */
	public boolean isCanModify() {
		return canModify;
	}

	/** 취소 (민원인, 접수 상태) */
	public boolean isCanCancel() {
		return canCancel;
	}

}

package egovframework.civicflow.user.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 (users 테이블의 한 행).
 * passwordHash는 로그인 검증에만 쓰고 화면이나 로그에 내보내지 않는다. (toString을 만들지 않는다.)
 */
@Getter
@Setter
public class UserVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long userId;
	private String loginId;
	private String passwordHash;
	private String userName;
	private String email;

	/** 연락처 (선택). 없으면 null */
	private String phone;

	/** CITIZEN / OFFICER / ADMIN */
	private String userRole;

	/** 사용 여부 (Y/N). N이면 로그인할 수 없다. */
	private String useYn;

	/** 계정이 잠겨 있는지 (Y/N). 연속 로그인 실패로 잠긴 시간이 아직 지나지 않았으면 Y. DB 시각으로 판단한다. */
	private String lockedYn;

	/** 연속 로그인 실패 횟수 (관리 화면) */
	private int loginFailCount;

	/** 가입 일시 (yyyy-MM-dd HH:mm) */
	private String createdDateTime;

	/** 잠긴 경우 잠금이 풀리는 시각 (yyyy-MM-dd HH:mm). 잠겨 있지 않으면 null */
	private String lockedUntilText;

	/** 담당자에게 배정된 상태(배정)의 민원 수 (상세 화면) */
	private int assignedCount;

	/** 담당자가 처리중인 민원 수 (상세 화면) */
	private int inProgressCount;

	/** 화면에 보일 역할 이름 */
	public String getRoleName() {
		if ("CITIZEN".equals(userRole)) {
			return "민원인";
		}
		if ("OFFICER".equals(userRole)) {
			return "담당자";
		}
		if ("ADMIN".equals(userRole)) {
			return "관리자";
		}
		return userRole;
	}

	/** 상태 구분 코드: 비활성(INACTIVE)이 잠김(LOCKED)보다 우선한다. */
	public String getStatusCode() {
		if ("N".equals(useYn)) {
			return "INACTIVE";
		}
		return "Y".equals(lockedYn) ? "LOCKED" : "ACTIVE";
	}

	/** 화면에 보일 상태 이름 */
	public String getStatusText() {
		String code = getStatusCode();
		if ("INACTIVE".equals(code)) {
			return "비활성";
		}
		return "LOCKED".equals(code) ? "잠김" : "사용";
	}

}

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

}

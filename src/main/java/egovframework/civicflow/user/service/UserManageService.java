package egovframework.civicflow.user.service;

import java.util.List;

/** 관리자의 사용자 관리 (FR-A-01). */
public interface UserManageService {

	int selectUserListTotCnt(UserSearchVO searchVO) throws Exception;

	/** 사용자 목록 (최신 가입순). 비밀번호 해시는 조회하지 않는다. */
	List<UserVO> selectUserList(UserSearchVO searchVO) throws Exception;

	/** 사용자 한 명의 상세. 담당자의 배정/처리중 민원 수도 함께 채운다. 없으면 null */
	UserVO selectUserDetail(Long userId) throws Exception;

	/**
	 * 담당자 또는 관리자 계정을 만든다. 비밀번호 정책, 아이디/이메일 중복 확인, 해시 저장은 회원가입과 같은 규칙이다.
	 * 담당자와 관리자가 아닌 역할이면 IllegalArgumentException이다.
	 */
	SignupResult createUser(UserCreateVO vo) throws Exception;

	/**
	 * 계정을 사용하게(Y) 하거나 비활성화(N)한다. 비활성 계정은 로그인할 수 없다.
	 * 비활성화는 다음 경우에 거절한다: 본인 계정(SELF), 사용 중인 마지막 관리자(LAST_ADMIN), 처리중인 민원이 있는 담당자(HAS_IN_PROGRESS)
	 * @param actorId - 처리하는 관리자
	 */
	UserActionResult changeUseYn(Long targetId, String useYn, Long actorId) throws Exception;

	/** 연속 로그인 실패로 잠긴 계정을 풀고 실패 횟수를 지운다. 풀 것이 없으면 NO_CHANGE */
	UserActionResult unlock(Long targetId) throws Exception;

}

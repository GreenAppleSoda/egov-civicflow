package egovframework.civicflow.user.service.impl;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.egovframe.rte.psl.dataaccess.mapper.EgovMapper;

import egovframework.civicflow.user.service.UserSearchVO;
import egovframework.civicflow.user.service.UserVO;

/** 사용자 데이터 처리 매퍼. SQL은 User_SQL.xml에 있다. */
@EgovMapper("userMapper")
public interface UserMapper {

	/** 로그인 아이디로 사용자를 조회한다. (없으면 null) 잠금 여부(lockedYn)도 함께 채운다. */
	UserVO selectUserByLoginId(@Param("loginId") String loginId);

	/** 이 아이디의 사용자 수 (0 또는 1) */
	int countByLoginId(@Param("loginId") String loginId);

	/** 이 이메일의 사용자 수 (0 또는 1) */
	int countByEmail(@Param("email") String email);

	/** 사용자를 저장하고 생성된 ID를 user.userId에 채운다. */
	int insertUser(UserVO user);

	/**
	 * 로그인 실패를 기록한다. 연속 실패가 maxFailures에 이르면 lockMinutes분 동안 계정을 잠근다. (SR-07)
	 * 횟수 증가와 잠금을 한 문장으로 처리해서, 동시에 여러 번 시도해도 횟수가 어긋나지 않는다.
	 * 없는 아이디면 아무 행도 바뀌지 않는다.
	 */
	int updateLoginFailure(@Param("loginId") String loginId, @Param("maxFailures") int maxFailures,
			@Param("lockMinutes") int lockMinutes);

	/** 로그인에 성공하면 실패 횟수와 잠금을 지운다. 지울 것이 없으면 아무 행도 바뀌지 않는다. */
	int resetLoginFailure(@Param("loginId") String loginId);

	/** 사용자 목록의 총 건수 (검색 조건 적용) */
	int selectUserListTotCnt(UserSearchVO searchVO);

	/** 사용자 목록 한 페이지 (최신 가입순). 비밀번호 해시는 조회하지 않는다. */
	List<UserVO> selectUserList(UserSearchVO searchVO);

	/** 사용자 한 명의 상세 + 담당자의 배정/처리중 민원 수. 없으면 null */
	UserVO selectUserDetail(@Param("userId") Long userId);

	/** 사용 중인 관리자의 ID를 잠그고(FOR UPDATE) 돌려준다. 마지막 관리자 보호에 쓴다. */
	List<Long> selectActiveAdminIdsForUpdate();

	int updateUseYn(@Param("userId") Long userId, @Param("useYn") String useYn);

	/** 실패 횟수와 잠금을 지운다. 지울 것이 없으면 0 */
	int unlockUser(@Param("userId") Long userId);

}

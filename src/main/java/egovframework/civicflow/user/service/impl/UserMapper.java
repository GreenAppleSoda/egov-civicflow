package egovframework.civicflow.user.service.impl;

import org.apache.ibatis.annotations.Param;
import org.egovframe.rte.psl.dataaccess.mapper.EgovMapper;

import egovframework.civicflow.user.service.UserVO;

/** 사용자 데이터 처리 매퍼. SQL은 User_SQL.xml에 있다. */
@EgovMapper("userMapper")
public interface UserMapper {

	/** 로그인 아이디로 사용자를 조회한다. (없으면 null) */
	UserVO selectUserByLoginId(@Param("loginId") String loginId);

}

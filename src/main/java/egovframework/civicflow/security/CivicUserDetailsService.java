package egovframework.civicflow.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import egovframework.civicflow.user.service.UserVO;
import egovframework.civicflow.user.service.impl.UserMapper;
import jakarta.annotation.Resource;

/**
 * 로그인 시 Spring Security가 호출해 users 테이블에서 사용자를 불러오는 서비스.
 * 비밀번호 비교는 여기서 하지 않는다. (PasswordEncoder가 입력값과 저장된 해시를 비교한다.)
 */
@Service("civicUserDetailsService")
public class CivicUserDetailsService implements UserDetailsService {

	@Resource(name = "userMapper")
	private UserMapper userMapper;

	@Override
	public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
		UserVO user = userMapper.selectUserByLoginId(loginId);
		if (user == null) {
			throw new UsernameNotFoundException("사용자를 찾을 수 없습니다.");
		}
		return new CivicUserDetails(user.getUserId(), user.getLoginId(), user.getPasswordHash(),
				user.getUserName(), user.getUserRole(), "Y".equals(user.getUseYn()), !"Y".equals(user.getLockedYn()));
	}

}

package egovframework.civicflow.user.service.impl;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import egovframework.civicflow.user.service.PasswordPolicy;
import egovframework.civicflow.user.service.SignupResult;
import egovframework.civicflow.user.service.SignupVO;
import egovframework.civicflow.user.service.UserService;
import egovframework.civicflow.user.service.UserVO;
import jakarta.annotation.Resource;

@Service("userService")
public class UserServiceImpl implements UserService {

	@Resource(name = "userMapper")
	private UserMapper userMapper;

	@Resource(name = "passwordEncoder")
	private PasswordEncoder passwordEncoder;

	@Override
	public SignupResult signup(SignupVO vo) throws Exception {
		return createAccount(vo, "CITIZEN");
	}

	@Override
	public SignupResult createAccount(SignupVO vo, String role) throws Exception {
		if (!"CITIZEN".equals(role) && !"OFFICER".equals(role) && !"ADMIN".equals(role)) {
			throw new IllegalArgumentException("허용되지 않은 역할입니다.");
		}
		// 컨트롤러가 이미 확인하지만, 이 서비스를 다른 곳에서 호출해도 규칙에 맞지 않는 계정이 만들어지지 않게 다시 확인한다.
		if (!SignupVO.isValidLoginId(vo.getLoginId())) {
			throw new IllegalArgumentException("아이디 형식이 올바르지 않습니다.");
		}
		String policyError = PasswordPolicy.validate(vo.getPassword(), vo.getLoginId(), vo.getUserName());
		if (policyError != null) {
			throw new IllegalArgumentException(policyError);
		}

		String email = vo.getEmail().toLowerCase(Locale.ROOT);
		if (userMapper.countByLoginId(vo.getLoginId()) > 0) {
			return SignupResult.DUPLICATE_LOGIN_ID;
		}
		if (userMapper.countByEmail(email) > 0) {
			return SignupResult.DUPLICATE_EMAIL;
		}

		UserVO user = new UserVO();
		user.setLoginId(vo.getLoginId());
		user.setPasswordHash(passwordEncoder.encode(vo.getPassword()));
		user.setUserName(vo.getUserName());
		user.setEmail(email);
		user.setPhone(vo.getPhone());
		user.setUserRole(role);
		user.setUseYn("Y");

		try {
			userMapper.insertUser(user);
		} catch (DataIntegrityViolationException e) {
			// 위의 확인과 저장 사이에 같은 아이디나 이메일로 먼저 가입한 사람이 있으면 UNIQUE 제약에 걸린다.
			if (userMapper.countByLoginId(vo.getLoginId()) > 0) {
				return SignupResult.DUPLICATE_LOGIN_ID;
			}
			if (userMapper.countByEmail(email) > 0) {
				return SignupResult.DUPLICATE_EMAIL;
			}
			throw e;
		}
		return SignupResult.DONE;
	}

	@Override
	public boolean isLoginIdAvailable(String loginId) throws Exception {
		return SignupVO.isValidLoginId(loginId) && userMapper.countByLoginId(loginId) == 0;
	}

}

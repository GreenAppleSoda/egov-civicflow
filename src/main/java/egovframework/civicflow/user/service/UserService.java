package egovframework.civicflow.user.service;

public interface UserService {

	/**
	 * 민원인 계정을 만든다. (FR-C-01)
	 * - 역할은 항상 민원인(CITIZEN), 사용 여부는 Y로 정한다. 입력값으로는 바꿀 수 없다.
	 * - 비밀번호는 BCrypt 해시로만 저장한다. (SR-01)
	 * - 아이디와 이메일은 중복될 수 없다. 확인과 저장 사이에 다른 사람이 먼저 가입한 경우도 DB의 UNIQUE 제약으로 걸러 같은 결과로 돌려준다.
	 * - 아이디 형식과 비밀번호 정책에 맞지 않으면 아무것도 저장하지 않고 IllegalArgumentException을 던진다.
	 *   (화면에서는 컨트롤러가 먼저 확인해 안내한다.)
	 */
	SignupResult signup(SignupVO vo) throws Exception;

	/** 아이디를 쓸 수 있는지(형식이 맞고 아직 없는지) 확인한다. 아이디 중복 확인 버튼에서 쓴다. */
	boolean isLoginIdAvailable(String loginId) throws Exception;

}

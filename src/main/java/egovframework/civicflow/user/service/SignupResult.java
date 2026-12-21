package egovframework.civicflow.user.service;

/** 회원가입 처리 결과. 실패 사유별로 화면의 안내 위치와 문구가 다르다. */
public enum SignupResult {

	/** 가입이 완료되었다. */
	DONE,

	/** 이미 사용 중인 아이디 */
	DUPLICATE_LOGIN_ID,

	/** 이미 가입된 이메일 */
	DUPLICATE_EMAIL

}

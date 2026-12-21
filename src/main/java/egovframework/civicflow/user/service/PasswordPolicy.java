package egovframework.civicflow.user.service;

import java.util.Locale;

/**
 * 비밀번호 정책 (SR-06). 회원가입에서 쓴다. 화면의 실시간 안내(signup.js)도 같은 규칙을 쓰지만, 최종 확인은 항상 이 클래스가 한다.
 *
 * 1) 영문, 숫자, 특수문자만 쓸 수 있다. (공백, 한글 불가)
 * 2) 8~20자
 * 3) 영문 대문자, 영문 소문자, 숫자, 특수문자 중 3종류 이상. 단, 10자 이상이면 2종류 이상. (공공기관 비밀번호 작성 규칙을 참고)
 * 4) 같은 문자를 3번 이상 연속으로 쓸 수 없다. (aaa, 111)
 * 5) 아이디나 이름(영문)을 포함할 수 없다.
 * 맞지 않으면 사용자에게 보여 줄 안내 문구를, 모두 맞으면 null을 돌려준다.
 */
public final class PasswordPolicy {

	public static final int MIN_LENGTH = 8;
	public static final int MAX_LENGTH = 20;

	private PasswordPolicy() {
	}

	public static String validate(String password, String loginId, String userName) {
		if (password == null || password.isEmpty()) {
			return "비밀번호를 입력해 주세요.";
		}

		boolean lower = false;
		boolean upper = false;
		boolean digit = false;
		boolean special = false;
		for (char c : password.toCharArray()) {
			if (c < 0x21 || c > 0x7E) {
				return "비밀번호에는 공백이나 한글을 쓸 수 없습니다. 영문, 숫자, 특수문자만 쓸 수 있습니다.";
			}
			if (c >= 'a' && c <= 'z') {
				lower = true;
			} else if (c >= 'A' && c <= 'Z') {
				upper = true;
			} else if (c >= '0' && c <= '9') {
				digit = true;
			} else {
				special = true;
			}
		}

		if (password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
			return "비밀번호는 " + MIN_LENGTH + "~" + MAX_LENGTH + "자로 입력해 주세요.";
		}

		int kinds = (lower ? 1 : 0) + (upper ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0);
		if (password.length() >= 10) {
			if (kinds < 2) {
				return "영문 대문자, 소문자, 숫자, 특수문자 중 2가지 이상을 섞어 주세요.";
			}
		} else if (kinds < 3) {
			return "영문 대문자, 소문자, 숫자, 특수문자 중 3가지 이상을 섞어 주세요. (10자 이상이면 2가지 이상)";
		}

		for (int i = 2; i < password.length(); i++) {
			if (password.charAt(i) == password.charAt(i - 1) && password.charAt(i) == password.charAt(i - 2)) {
				return "같은 문자를 3번 이상 연속으로 쓸 수 없습니다.";
			}
		}

		String lowered = password.toLowerCase(Locale.ROOT);
		if (loginId != null && loginId.length() >= 3 && lowered.contains(loginId.toLowerCase(Locale.ROOT))) {
			return "비밀번호에 아이디를 포함할 수 없습니다.";
		}
		if (userName != null) {
			String name = userName.replace(" ", "").toLowerCase(Locale.ROOT);
			if (name.length() >= 3 && lowered.contains(name)) {
				return "비밀번호에 이름을 포함할 수 없습니다.";
			}
		}
		return null;
	}

}

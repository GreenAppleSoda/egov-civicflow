package egovframework.civicflow.user.service;

import java.io.Serializable;
import java.util.Locale;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 회원가입 입력값 (FR-C-01). 사용자가 직접 입력하는 값만 담는다.
 * 역할(role), 사용 여부, 사용자 ID 같은 값은 이 객체에 없으므로, 요청에 끼워 넣어도 저장되지 않는다.
 * 비밀번호의 복잡도 규칙은 PasswordPolicy가 확인하고, 이 객체는 형식만 확인한다.
 * 비밀번호는 로그나 화면에 내보내지 않는다. (toString을 만들지 않는다.)
 */
@Getter
@Setter
public class SignupVO implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 아이디 형식: 영문 소문자로 시작, 영문 소문자·숫자·밑줄, 4~20자 */
	public static final String LOGIN_ID_REGEX = "[a-z][a-z0-9_]{3,19}";

	@NotBlank(message = "아이디를 입력해 주세요.")
	@Pattern(regexp = "|" + LOGIN_ID_REGEX, message = "아이디는 영문 소문자로 시작하고, 영문 소문자·숫자·밑줄(_)로 4~20자여야 합니다.")
	private String loginId;

	@NotBlank(message = "비밀번호를 입력해 주세요.")
	@Size(max = 100, message = "비밀번호가 너무 깁니다.")
	private String password;

	@NotBlank(message = "비밀번호를 한 번 더 입력해 주세요.")
	@Size(max = 100, message = "비밀번호가 너무 깁니다.")
	private String passwordConfirm;

	@NotBlank(message = "이름을 입력해 주세요.")
	@Pattern(regexp = "|[가-힣A-Za-z ]{2,50}", message = "이름은 한글 또는 영문 2~50자로 입력해 주세요.")
	private String userName;

	@NotBlank(message = "이메일을 입력해 주세요.")
	@Size(max = 100, message = "이메일은 100자 이내로 입력해 주세요.")
	@Pattern(regexp = "|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}", message = "이메일 형식이 올바르지 않습니다.")
	private String email;

	/** 선택 입력. 비어 있으면 저장하지 않는다. */
	@Pattern(regexp = "|0[0-9]{1,2}-?[0-9]{3,4}-?[0-9]{4}", message = "연락처는 010-1234-5678 형식으로 입력해 주세요.")
	private String phone;

	/** 아이디 형식이 맞는지 확인한다. (아이디 중복 확인 요청에서도 쓴다.) */
	public static boolean isValidLoginId(String value) {
		return value != null && value.matches(LOGIN_ID_REGEX);
	}

	/** 앞뒤 공백은 저장하지 않는다. */
	public void setLoginId(String loginId) {
		this.loginId = (loginId == null) ? null : loginId.trim();
	}

	public void setUserName(String userName) {
		this.userName = (userName == null) ? null : userName.trim();
	}

	/** 이메일은 소문자로 맞춘다. (대소문자만 다른 이메일로 중복 가입하지 못하게) */
	public void setEmail(String email) {
		this.email = (email == null) ? null : email.trim().toLowerCase(Locale.ROOT);
	}

	/** 비어 있으면 null (저장하지 않음) */
	public void setPhone(String phone) {
		String trimmed = (phone == null) ? "" : phone.trim();
		this.phone = trimmed.isEmpty() ? null : trimmed;
	}

}

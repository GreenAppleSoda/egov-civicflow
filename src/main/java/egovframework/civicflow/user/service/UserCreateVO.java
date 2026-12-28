package egovframework.civicflow.user.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * 관리자가 만드는 계정의 입력값. 가입 입력(SignupVO)과 같은 검증에 역할 선택이 더해진다.
 * 만들 수 있는 역할은 담당자(OFFICER)와 관리자(ADMIN)뿐이다. 민원인은 직접 가입한다.
 * 이 객체는 /admin/** 주소(관리자만 접근)에서만 받으므로 역할을 입력으로 받아도 안전하다.
 */
@Getter
@Setter
public class UserCreateVO extends SignupVO {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "역할을 선택해 주세요.")
	@Pattern(regexp = "|OFFICER|ADMIN", message = "역할은 담당자 또는 관리자만 선택할 수 있습니다.")
	private String userRole;

}

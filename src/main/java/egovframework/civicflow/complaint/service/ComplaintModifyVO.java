package egovframework.civicflow.complaint.service;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 민원 수정 입력값 (FR-C-05). 등록과 같은 검증 규칙을 쓴다.
 * 사용자가 입력하는 값(분류, 제목, 내용)에만 검증을 건다.
 * complaintId, requesterId는 요청 파라미터로 자동 바인딩하지 않고(컨트롤러의 @InitBinder에서 차단) 컨트롤러가 직접 설정한다.
 */
@Getter
@Setter
public class ComplaintModifyVO implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "분류를 선택해 주세요.")
	@Pattern(regexp = "[A-Z0-9_]{0,30}", message = "분류를 선택해 주세요.")
	private String categoryCode;

	@NotBlank(message = "제목을 입력해 주세요.")
	@Size(max = 200, message = "제목은 200자 이내로 입력해 주세요.")
	private String title;

	@NotBlank(message = "내용을 입력해 주세요.")
	@Size(max = 4000, message = "내용은 4000자 이내로 입력해 주세요.")
	private String content;

	/** 서버가 설정: 수정할 민원 */
	private Long complaintId;

	/** 서버가 설정: 로그인한 민원인 (본인 민원만 수정할 수 있다) */
	private Long requesterId;

	/** 앞뒤 공백은 저장하지 않는다. */
	public void setTitle(String title) {
		this.title = (title == null) ? null : title.trim();
	}

	public void setContent(String content) {
		this.content = (content == null) ? null : content.trim();
	}

}

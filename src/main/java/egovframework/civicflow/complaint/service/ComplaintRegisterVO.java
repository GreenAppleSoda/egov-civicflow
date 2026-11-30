package egovframework.civicflow.complaint.service;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 민원 등록 입력값 (FR-C-02).
 * 사용자가 입력하는 값(분류, 제목, 내용)에만 검증을 건다.
 * requesterId, complaintId는 서버가 정하는 값이라 요청 파라미터로 받지 않는다. (컨트롤러의 @InitBinder에서 차단)
 */
@Getter
@Setter
public class ComplaintRegisterVO implements Serializable {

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

	/** 서버가 설정: 등록한 민원인 */
	private Long requesterId;

	/** 저장 후 채워지는 새 민원 ID */
	private Long complaintId;

	/** 앞뒤 공백은 저장하지 않는다. */
	public void setTitle(String title) {
		this.title = (title == null) ? null : title.trim();
	}

	public void setContent(String content) {
		this.content = (content == null) ? null : content.trim();
	}

}

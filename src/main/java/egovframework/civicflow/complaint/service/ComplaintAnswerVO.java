package egovframework.civicflow.complaint.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 민원 답변 (민원당 1건). */
@Getter
@Setter
public class ComplaintAnswerVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long answerId;

	private Long officerId;
	private String officerName;

	private String content;

	/** 답변 일시 (yyyy-MM-dd HH:mm) */
	private String createdDateTime;

}

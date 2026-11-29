package egovframework.civicflow.complaint.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 민원 목록의 한 행. 화면 표시용 이름(분류명, 상태명, 이름)을 함께 담는다. */
@Getter
@Setter
public class ComplaintVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long complaintId;

	private String categoryCode;
	private String categoryName;

	private String title;

	private String status;
	private String statusName;

	private Long requesterId;
	private String requesterName;

	private Long officerId;
	private String officerName;

	/** 처리 기한 (yyyy-MM-dd) */
	private String dueDate;

	/** 기한 초과 여부 (Y/N) */
	private String overdueYn;

	/** 접수일 (yyyy-MM-dd) */
	private String createdDate;

}

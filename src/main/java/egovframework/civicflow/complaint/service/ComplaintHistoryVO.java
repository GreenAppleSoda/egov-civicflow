package egovframework.civicflow.complaint.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 민원 처리 이력 한 줄 (BR-01, BR-09). */
@Getter
@Setter
public class ComplaintHistoryVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long historyId;

	/** 민원 ID (이력을 저장할 때 필요) */
	private Long complaintId;

	/** 이전 상태 (최초 등록은 null) */
	private String fromStatus;
	private String fromStatusName;

	private String toStatus;
	private String toStatusName;

	/** 처리한 사용자 */
	private Long actorId;
	private String actorName;
	private String actorRoleName;

	/** 배정, 재배정 대상 담당자 */
	private Long officerId;
	private String officerName;

	private String memo;

	/** 처리 일시 (yyyy-MM-dd HH:mm) */
	private String createdDateTime;

	/** 재배정 여부: 배정 -> 배정이면 상태는 그대로이고 담당자만 바뀐 행이다 (BR-09). */
	public boolean isReassign() {
		return "ASSIGNED".equals(fromStatus) && "ASSIGNED".equals(toStatus);
	}

	/** 수정 여부: 접수 -> 접수이면 상태는 그대로이고 민원인이 내용을 고친 행이다 (BR-10). */
	public boolean isModify() {
		return "RECEIVED".equals(fromStatus) && "RECEIVED".equals(toStatus);
	}

	/** 화면에 보여 줄 처리 내용 (예: "접수 → 배정 (담당: 김담당)", "재배정 → 이담당") */
	public String getChangeText() {
		if (isReassign()) {
			return "재배정" + (officerName != null ? " → " + officerName : "");
		}
		if (isModify()) {
			return "민원 내용 수정";
		}
		if (fromStatus == null) {
			return nameOf(toStatusName, toStatus);
		}
		String text = nameOf(fromStatusName, fromStatus) + " → " + nameOf(toStatusName, toStatus);
		if ("ASSIGNED".equals(toStatus) && officerName != null) {
			text += " (담당: " + officerName + ")";
		}
		return text;
	}

	private static String nameOf(String name, String code) {
		return name != null ? name : code;
	}

}

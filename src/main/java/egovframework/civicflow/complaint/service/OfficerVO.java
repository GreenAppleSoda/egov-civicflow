package egovframework.civicflow.complaint.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 배정할 수 있는 담당자 한 명 (선택 목록용). */
@Getter
@Setter
public class OfficerVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long officerId;
	private String officerName;

}

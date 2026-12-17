package egovframework.civicflow.attach.service;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/** 첨부파일 한 건 (attach_file 테이블의 행). */
@Getter
@Setter
public class AttachFileVO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long fileId;
	private Long complaintId;

	/** 사용자가 올린 원본 파일명 (정리한 값). 화면 표시와 다운로드 이름에만 쓴다. */
	private String originalName;

	/** 디스크에 저장된 이름 (UUID.확장자) */
	private String storedName;

	/** 크기(바이트) */
	private long fileSize;

	/** MIME 타입 (확장자로 정한 값) */
	private String contentType;

	/** 등록 일시 (yyyy-MM-dd HH:mm) */
	private String createdDateTime;

	/** 화면 표시용 크기 (예: 245.0KB) */
	public String getSizeText() {
		return AttachPolicy.sizeText(fileSize);
	}

}

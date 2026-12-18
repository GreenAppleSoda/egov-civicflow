package egovframework.civicflow.attach.service;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;

import egovframework.civicflow.complaint.service.ComplaintScope;

public interface AttachService {

	/**
	 * 올리려는 파일이 규칙(개수, 크기, 확장자, 내용)에 맞는지 확인한다. (BR-07, SR-03)
	 * 아무것도 저장하지 않으므로 화면의 입력 오류 안내에 쓸 수 있다.
	 * @param existingCount - 이미 등록된 첨부파일 개수 (등록 때는 0)
	 * @param files - 올리려는 파일
	 * @return 맞지 않으면 사용자에게 보여 줄 안내 문구, 모두 맞으면 null
	 */
	String validateFiles(int existingCount, List<UploadedFile> files) throws IOException;

	/**
	 * 파일을 디스크에 저장하고 attach_file에 기록한다. (BR-08: 디스크 이름은 UUID)
	 * 호출하는 쪽의 트랜잭션 안에서 실행된다. 도중에 실패하면 이번 호출에서 디스크에 쓴 파일은 지우고 예외를 던진다.
	 * 규칙 확인은 validateFiles로 먼저 해야 한다.
	 */
	List<AttachFileVO> saveFiles(Long complaintId, List<UploadedFile> files) throws Exception;

	/** 민원의 첨부파일 목록 (등록 순서) */
	List<AttachFileVO> selectAttachList(Long complaintId) throws Exception;

	/**
	 * 첨부파일 한 건을 조회한다. 조회 범위(scope) 안에 있는 민원의 파일만 돌려준다. (BR-02)
	 * 없는 파일이거나 볼 권한이 없는 민원의 파일이면 구분하지 않고 null이다.
	 */
	AttachFileVO selectAttach(Long fileId, ComplaintScope scope) throws Exception;

	/**
	 * 민원의 첨부파일을 삭제한다. (수정 화면에서 삭제를 선택한 파일)
	 * 이 민원에 속한 파일만 지운다. 다른 민원의 파일 번호나 없는 번호는 무시한다.
	 * DB 행은 호출한 쪽의 트랜잭션 안에서 지우고, 디스크의 파일은 커밋이 끝난 뒤에 지운다.
	 * (커밋 전에 지우면, 이후 롤백될 때 DB에는 파일이 남아 있는데 디스크에는 없는 상태가 된다.)
	 * @return 지운 파일 수
	 */
	int deleteFiles(Long complaintId, List<Long> fileIds) throws Exception;

	/**
	 * 고아 파일 정리 (BT-03): 저장 폴더에 있지만 DB에 없는 파일을 지운다.
	 * 등록이 한창 진행 중인 파일을 지우지 않도록, 설정한 시간(batch.attach.min-age-hours, 기본 24시간)보다
	 * 오래된 파일만 지운다. UUID 형식 이름이 아닌 파일은 건드리지 않는다.
	 * @return 지운 파일 수
	 */
	int cleanupOrphanFiles() throws Exception;

	/** 지정한 시간보다 오래된 고아 파일만 지운다. (cleanupOrphanFiles()가 설정값으로 호출한다.) */
	int cleanupOrphanFiles(Duration minAge) throws Exception;

	/** 저장된 파일 내용을 연다. 파일이 디스크에 없으면 IOException */
	InputStream open(AttachFileVO file) throws IOException;

}

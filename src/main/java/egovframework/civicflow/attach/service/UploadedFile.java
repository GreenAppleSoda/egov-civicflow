package egovframework.civicflow.attach.service;

import java.io.IOException;
import java.io.InputStream;

/**
 * 업로드된 파일 한 개. 서비스 계층이 스프링의 MultipartFile에 직접 의존하지 않도록 필요한 것만 추린 인터페이스다.
 * (컨트롤러 쪽의 MultipartUploadedFile이 MultipartFile을 이 인터페이스로 감싼다.)
 */
public interface UploadedFile {

	/** 사용자가 올린 원본 파일명. 신뢰할 수 없는 값이므로 화면 표시와 DB 보관용으로만 쓴다. */
	String getOriginalFilename();

	/** 파일 크기(바이트) */
	long getSize();

	InputStream getInputStream() throws IOException;

}

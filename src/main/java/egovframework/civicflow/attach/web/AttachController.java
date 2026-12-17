package egovframework.civicflow.attach.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import egovframework.civicflow.attach.service.AttachFileVO;
import egovframework.civicflow.attach.service.AttachPolicy;
import egovframework.civicflow.attach.service.AttachService;
import egovframework.civicflow.complaint.service.ComplaintAccessPolicy;
import egovframework.civicflow.complaint.service.ComplaintScope;
import egovframework.civicflow.security.CivicUserDetails;

/** 첨부파일 다운로드. 로그인한 사용자가 볼 수 있는 민원의 파일만 내려받을 수 있다. (BR-02) */
@Controller
public class AttachController {

	private static final Logger LOGGER = LoggerFactory.getLogger(AttachController.class);

	@jakarta.annotation.Resource(name = "attachService")
	private AttachService attachService;

	/**
	 * 첨부파일을 내려받는다.
	 * - 파일은 번호(fileId)로만 찾는다. 사용자가 보낸 파일명이나 경로는 디스크 접근에 쓰이지 않는다.
	 * - 조회 범위 밖의 민원 파일, 없는 번호, 디스크에서 사라진 파일은 구분하지 않고 똑같이 404로 응답한다.
	 * - 항상 attachment로 보내서 브라우저가 파일을 열어 실행하지 않고 저장하게 하고, nosniff로 형식 추측도 막는다.
	 */
	@GetMapping("/complaint/file/download.do")
	public ResponseEntity<Resource> download(@AuthenticationPrincipal CivicUserDetails loginUser,
			@RequestParam(name = "fileId", required = false) String fileIdParam) throws Exception {

		Long fileId = toLong(fileIdParam);
		ComplaintScope scope = ComplaintAccessPolicy.scopeOf(loginUser.getRole(), loginUser.getUserId());
		AttachFileVO file = (fileId == null) ? null : attachService.selectAttach(fileId, scope);
		if (file == null) {
			return notFound();
		}

		InputStream in;
		try {
			in = attachService.open(file);
		} catch (IOException | IllegalArgumentException e) {
			LOGGER.error("첨부파일을 열 수 없습니다. fileId={}", fileId, e);
			return notFound();
		}

		HttpHeaders headers = new HttpHeaders();
		headers.add("Content-Type", file.getContentType() == null ? "application/octet-stream" : file.getContentType());
		headers.add("Content-Disposition", AttachPolicy.contentDisposition(file.getOriginalName()));
		headers.add("X-Content-Type-Options", "nosniff");
		return new ResponseEntity<>(new InputStreamResource(in), headers, HttpStatus.OK);
	}

	private ResponseEntity<Resource> notFound() {
		HttpHeaders headers = new HttpHeaders();
		headers.add("Content-Type", "text/plain;charset=UTF-8");
		Resource body = new ByteArrayResource("파일을 찾을 수 없습니다.".getBytes(StandardCharsets.UTF_8));
		return new ResponseEntity<>(body, headers, HttpStatus.NOT_FOUND);
	}

	private Long toLong(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Long.valueOf(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

}

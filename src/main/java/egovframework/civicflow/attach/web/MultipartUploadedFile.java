package egovframework.civicflow.attach.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import egovframework.civicflow.attach.service.UploadedFile;

/** 스프링의 MultipartFile을 서비스 계층이 쓰는 UploadedFile로 감싼다. */
public class MultipartUploadedFile implements UploadedFile {

	private final MultipartFile file;

	public MultipartUploadedFile(MultipartFile file) {
		this.file = file;
	}

	@Override
	public String getOriginalFilename() {
		return file.getOriginalFilename();
	}

	@Override
	public long getSize() {
		return file.getSize();
	}

	@Override
	public InputStream getInputStream() throws IOException {
		return file.getInputStream();
	}

	/**
	 * 폼에서 받은 파일 목록을 UploadedFile 목록으로 바꾼다.
	 * 파일을 고르지 않은 칸(이름도 없고 내용도 없는 부분)은 건너뛴다.
	 * 이름은 있는데 내용이 0바이트인 파일은 '빈 파일'로 걸러야 하므로 건너뛰지 않는다.
	 */
	public static List<UploadedFile> listOf(MultipartFile[] files) {
		List<UploadedFile> list = new ArrayList<>();
		if (files == null) {
			return list;
		}
		for (MultipartFile file : files) {
			if (file == null) {
				continue;
			}
			String name = file.getOriginalFilename();
			if ((name == null || name.isBlank()) && file.isEmpty()) {
				continue;
			}
			list.add(new MultipartUploadedFile(file));
		}
		return list;
	}

}

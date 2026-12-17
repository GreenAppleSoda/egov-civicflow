package egovframework.civicflow.attach.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import egovframework.civicflow.attach.service.AttachFileVO;
import egovframework.civicflow.attach.service.AttachPolicy;
import egovframework.civicflow.attach.service.AttachService;
import egovframework.civicflow.attach.service.UploadedFile;
import egovframework.civicflow.complaint.service.ComplaintScope;
import jakarta.annotation.Resource;

@Service("attachService")
public class AttachServiceImpl implements AttachService {

	@Resource(name = "attachMapper")
	private AttachMapper attachMapper;

	@Resource(name = "attachStorage")
	private AttachStorage attachStorage;

	@Override
	public String validateFiles(int existingCount, List<UploadedFile> files) throws IOException {
		if (files == null || files.isEmpty()) {
			return null;
		}
		if (existingCount + files.size() > AttachPolicy.MAX_FILES) {
			return "첨부파일은 최대 " + AttachPolicy.MAX_FILES + "개까지 등록할 수 있습니다.";
		}
		for (UploadedFile file : files) {
			String name = AttachPolicy.sanitizeFilename(file.getOriginalFilename());
			if (name.isEmpty()) {
				return "파일 이름을 확인할 수 없습니다.";
			}
			String ext = AttachPolicy.extensionOf(name);
			if (!AttachPolicy.isAllowedExtension(ext)) {
				return "'" + name + "' 파일은 올릴 수 없는 형식입니다. (허용: " + AttachPolicy.allowedExtensionText() + ")";
			}
			if (file.getSize() <= 0) {
				return "'" + name + "' 파일이 비어 있습니다.";
			}
			if (file.getSize() > AttachPolicy.MAX_SIZE) {
				return "'" + name + "' 파일이 " + (AttachPolicy.MAX_SIZE / (1024 * 1024)) + "MB를 넘습니다.";
			}
			byte[] header;
			try (InputStream in = file.getInputStream()) {
				header = in.readNBytes(AttachPolicy.HEADER_LENGTH);
			}
			if (!AttachPolicy.matchesSignature(ext, header, header.length)) {
				return "'" + name + "' 파일의 내용이 확장자와 맞지 않습니다.";
			}
		}
		return null;
	}

	@Override
	public List<AttachFileVO> saveFiles(Long complaintId, List<UploadedFile> files) throws Exception {
		List<AttachFileVO> saved = new ArrayList<>();
		List<String> writtenNames = new ArrayList<>();
		try {
			for (UploadedFile file : files) {
				String originalName = AttachPolicy.sanitizeFilename(file.getOriginalFilename());
				String ext = AttachPolicy.extensionOf(originalName);

				AttachStorage.Stored stored;
				try (InputStream in = file.getInputStream()) {
					stored = attachStorage.store(in, ext);
				}
				writtenNames.add(stored.getStoredName());

				AttachFileVO vo = new AttachFileVO();
				vo.setComplaintId(complaintId);
				vo.setOriginalName(originalName);
				vo.setStoredName(stored.getStoredName());
				vo.setFileSize(stored.getSize());
				vo.setContentType(AttachPolicy.contentTypeOf(ext));
				attachMapper.insertAttach(vo);
				saved.add(vo);
			}
			return saved;
		} catch (Exception | Error e) {
			// 이번 호출에서 디스크에 쓴 파일은 되돌린다. (DB 행은 호출한 쪽의 트랜잭션이 되돌린다.)
			for (String name : writtenNames) {
				attachStorage.deleteQuietly(name);
			}
			throw e;
		}
	}

	@Override
	public List<AttachFileVO> selectAttachList(Long complaintId) throws Exception {
		return attachMapper.selectAttachList(complaintId);
	}

	@Override
	public AttachFileVO selectAttach(Long fileId, ComplaintScope scope) throws Exception {
		return attachMapper.selectAttach(fileId, scope.requesterId(), scope.officerId());
	}

	@Override
	public InputStream open(AttachFileVO file) throws IOException {
		return attachStorage.open(file.getStoredName());
	}

}

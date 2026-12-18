package egovframework.civicflow.attach.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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

	/** 고아 파일 정리에서 이 시간(시간 단위)보다 새로운 파일은 지우지 않는다. */
	@Value("${batch.attach.min-age-hours:24}")
	private long minAgeHours = 24;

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
			// 호출한 쪽의 트랜잭션이 롤백되거나 커밋에 실패하면, 이번에 디스크에 쓴 파일은 남기지 않는다.
			// (예외가 saveFiles 밖에서 나는 경우도 여기서 막는다.)
			if (TransactionSynchronizationManager.isSynchronizationActive()) {
				TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
					@Override
					public void afterCompletion(int status) {
						if (status != STATUS_COMMITTED) {
							for (String name : writtenNames) {
								attachStorage.deleteQuietly(name);
							}
						}
					}
				});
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

	@Override
	public int deleteFiles(Long complaintId, List<Long> fileIds) throws Exception {
		if (fileIds == null || fileIds.isEmpty()) {
			return 0;
		}
		// 이 민원에 속한 파일만 대상으로 한다. 다른 민원의 파일 번호가 섞여 들어와도 지우지 않는다.
		List<AttachFileVO> owned = new ArrayList<>();
		for (AttachFileVO file : attachMapper.selectAttachList(complaintId)) {
			if (fileIds.contains(file.getFileId())) {
				owned.add(file);
			}
		}
		if (owned.isEmpty()) {
			return 0;
		}

		List<Long> ids = new ArrayList<>();
		List<String> storedNames = new ArrayList<>();
		for (AttachFileVO file : owned) {
			ids.add(file.getFileId());
			storedNames.add(file.getStoredName());
		}
		int deleted = attachMapper.deleteAttachByIds(complaintId, ids);

		// 디스크의 파일은 DB 변경이 커밋된 뒤에 지운다. 롤백되면 지우지 않는다.
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					for (String name : storedNames) {
						attachStorage.deleteQuietly(name);
					}
				}
			});
		} else {
			for (String name : storedNames) {
				attachStorage.deleteQuietly(name);
			}
		}
		return deleted;
	}

	@Override
	public int cleanupOrphanFiles() throws Exception {
		return cleanupOrphanFiles(Duration.ofHours(minAgeHours));
	}

	@Override
	public int cleanupOrphanFiles(Duration minAge) throws Exception {
		Path baseDir = attachStorage.getBaseDir();
		if (!Files.isDirectory(baseDir)) {
			return 0;
		}
		Instant limit = Instant.now().minus(minAge);
		int deleted = 0;
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(baseDir)) {
			for (Path path : stream) {
				String name = path.getFileName().toString();
				// 우리가 만든 형식(UUID.확장자)의 일반 파일만 대상으로 한다. 폴더, 링크, 다른 이름의 파일은 건드리지 않는다.
				if (!AttachPolicy.isValidStoredName(name) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
					continue;
				}
				// 등록이 진행 중인 새 파일일 수 있으므로 충분히 오래된 것만 지운다.
				if (Files.getLastModifiedTime(path).toInstant().isAfter(limit)) {
					continue;
				}
				if (attachMapper.countByStoredName(name) > 0) {
					continue;
				}
				if (attachStorage.deleteQuietly(name)) {
					deleted++;
				}
			}
		}
		return deleted;
	}

}

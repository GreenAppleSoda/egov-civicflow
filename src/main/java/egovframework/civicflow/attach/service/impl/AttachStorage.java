package egovframework.civicflow.attach.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import egovframework.civicflow.attach.service.AttachPolicy;

/**
 * 첨부파일을 디스크에 저장하고 읽고 지운다. (BR-08, SR-03)
 * 저장 폴더는 app.upload.dir 로 정하며(기본값 ./uploads), 파일 이름은 항상 UUID + 확장자다.
 * 이 클래스 밖에서 만든 경로나 사용자가 보낸 이름으로 디스크에 접근하는 일이 없도록,
 * 모든 접근이 resolve()를 거친다. (이름 형식 확인 + 저장 폴더 밖으로 나가는지 확인)
 */
@Component
public class AttachStorage {

	/** 저장 결과: 디스크 이름과 실제로 쓴 크기 */
	public static final class Stored {
		private final String storedName;
		private final long size;

		public Stored(String storedName, long size) {
			this.storedName = storedName;
			this.size = size;
		}

		public String getStoredName() {
			return storedName;
		}

		public long getSize() {
			return size;
		}
	}

	private final Path baseDir;

	public AttachStorage(@Value("${app.upload.dir:./uploads}") String dir) {
		this.baseDir = Paths.get(dir).toAbsolutePath().normalize();
	}

	public Path getBaseDir() {
		return baseDir;
	}

	/**
	 * 스트림의 내용을 새 UUID 이름의 파일로 저장한다.
	 * 이미 같은 이름이 있으면 덮어쓰지 않고 실패한다. 최대 크기를 넘게 읽히면 쓰던 파일을 지우고 실패한다.
	 */
	public Stored store(InputStream in, String ext) throws IOException {
		if (!AttachPolicy.isAllowedExtension(ext)) {
			throw new IllegalArgumentException("허용되지 않은 확장자입니다.");
		}
		Files.createDirectories(baseDir);
		String storedName = AttachPolicy.newStoredName(ext);
		Path target = resolve(storedName);

		long size = 0;
		try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
			byte[] buffer = new byte[8192];
			int read;
			while ((read = in.read(buffer)) != -1) {
				size += read;
				if (size > AttachPolicy.MAX_SIZE) {
					throw new IOException("파일이 허용 크기를 넘습니다.");
				}
				out.write(buffer, 0, read);
			}
		} catch (IOException | RuntimeException e) {
			Files.deleteIfExists(target);
			throw e;
		}
		return new Stored(storedName, size);
	}

	/** 저장된 파일 내용을 연다. */
	public InputStream open(String storedName) throws IOException {
		return Files.newInputStream(resolve(storedName));
	}

	/** 파일을 지운다. 없거나 지울 수 없어도 예외를 던지지 않고 결과만 돌려준다. */
	public boolean deleteQuietly(String storedName) {
		try {
			return Files.deleteIfExists(resolve(storedName));
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	/**
	 * 저장 이름을 실제 경로로 바꾼다.
	 * 1) 이름이 UUID.확장자 형식이어야 한다. (../, 절대 경로, 역슬래시, 널 문자 등은 여기서 걸러진다.)
	 * 2) 합친 경로가 저장 폴더 안에 있어야 한다.
	 */
	public Path resolve(String storedName) {
		if (!AttachPolicy.isValidStoredName(storedName)) {
			throw new IllegalArgumentException("올바르지 않은 파일 이름입니다.");
		}
		Path path = baseDir.resolve(storedName).normalize();
		if (!path.startsWith(baseDir)) {
			throw new IllegalArgumentException("저장 폴더 밖의 경로입니다.");
		}
		return path;
	}

}

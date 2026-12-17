package egovframework.civicflow.attach.service;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 첨부파일 규칙 (BR-07, BR-08, SR-03). 디스크나 DB 없이 판단하는 순수한 규칙만 모았다.
 * - 개수는 민원당 최대 3개, 크기는 개당 5MB 이하
 * - 허용된 확장자만, 그리고 파일 내용(앞부분의 시그니처)이 확장자와 맞아야 한다.
 *   확장자만 바꾼 실행 파일 같은 것을 막기 위한 것이며, 브라우저가 보내는 Content-Type은 믿지 않는다.
 * - 디스크에는 UUID 이름으로 저장하고, 사용자가 올린 원본 이름은 DB에만 둔다.
 */
public final class AttachPolicy {

	/** 민원당 첨부파일 최대 개수 */
	public static final int MAX_FILES = 3;

	/** 개당 최대 크기 (5MB) */
	public static final long MAX_SIZE = 5L * 1024 * 1024;

	/** 원본 파일명 최대 길이 (attach_file.original_name VARCHAR(255)) */
	public static final int MAX_NAME_LENGTH = 255;

	/** 내용 검사를 위해 읽는 앞부분의 크기 */
	public static final int HEADER_LENGTH = 8192;

	/** 허용 확장자와 응답에 쓸 MIME 타입. 순서는 안내 문구에 그대로 쓰인다. */
	private static final Map<String, String> CONTENT_TYPES;

	static {
		Map<String, String> m = new LinkedHashMap<>();
		m.put("jpg", "image/jpeg");
		m.put("jpeg", "image/jpeg");
		m.put("png", "image/png");
		m.put("gif", "image/gif");
		m.put("pdf", "application/pdf");
		m.put("txt", "text/plain");
		m.put("hwp", "application/x-hwp");
		m.put("hwpx", "application/vnd.hancom.hwpx");
		m.put("doc", "application/msword");
		m.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
		m.put("xls", "application/vnd.ms-excel");
		m.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		m.put("ppt", "application/vnd.ms-powerpoint");
		m.put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
		CONTENT_TYPES = Collections.unmodifiableMap(m);
	}

	/** 디스크 저장 이름: UUID + 점 + 허용 확장자 */
	private static final Pattern STORED_NAME = Pattern.compile(
			"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.[a-z0-9]{2,5}");

	/** 제어 문자와, 화면에서 글자 순서를 속이는 데 쓰이는 방향 제어 문자 */
	private static final Pattern UNSAFE_CHARS = Pattern.compile("[\\p{Cntrl}\\u200B-\\u200F\\u2028\\u2029\\u202A-\\u202E\\u2066-\\u2069]");

	private AttachPolicy() {
	}

	public static Set<String> allowedExtensions() {
		return CONTENT_TYPES.keySet();
	}

	/** 안내 문구용: "jpg, jpeg, png, ..." */
	public static String allowedExtensionText() {
		return String.join(", ", CONTENT_TYPES.keySet());
	}

	public static boolean isAllowedExtension(String ext) {
		return ext != null && CONTENT_TYPES.containsKey(ext);
	}

	/** 확장자에 해당하는 MIME 타입. 모르면 application/octet-stream */
	public static String contentTypeOf(String ext) {
		return CONTENT_TYPES.getOrDefault(ext, "application/octet-stream");
	}

	/**
	 * 파일명의 확장자를 소문자로 돌려준다. 확장자가 없으면 빈 문자열이다.
	 * 점이 없거나, 점이 맨 앞(숨김 파일)이거나, 점이 맨 끝이면 확장자가 없는 것으로 본다.
	 */
	public static String extensionOf(String filename) {
		if (filename == null) {
			return "";
		}
		String name = baseName(filename);
		int dot = name.lastIndexOf('.');
		if (dot <= 0 || dot == name.length() - 1) {
			return "";
		}
		return name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	/**
	 * 원본 파일명을 표시와 보관에 안전한 형태로 정리한다.
	 * 경로(폴더) 부분은 버리고, 제어 문자와 방향 제어 문자를 지우고, 앞뒤 공백을 제거하고, 255자로 줄인다.
	 * 이 값은 디스크 경로에 쓰이지 않는다. (디스크 이름은 UUID)
	 */
	public static String sanitizeFilename(String original) {
		if (original == null) {
			return "";
		}
		String name = UNSAFE_CHARS.matcher(baseName(original)).replaceAll("").trim();
		if (name.length() > MAX_NAME_LENGTH) {
			String ext = extensionOf(name);
			if (!ext.isEmpty() && ext.length() < 20) {
				name = name.substring(0, MAX_NAME_LENGTH - ext.length() - 1) + "." + ext;
			} else {
				name = name.substring(0, MAX_NAME_LENGTH);
			}
		}
		return name;
	}

	/** 폴더 구분자(/, \) 앞부분을 잘라낸 파일 이름 부분 */
	private static String baseName(String filename) {
		String n = filename.replace('\\', '/');
		int slash = n.lastIndexOf('/');
		return slash >= 0 ? n.substring(slash + 1) : n;
	}

	/**
	 * 파일 내용의 앞부분이 확장자와 맞는지 확인한다.
	 * @param ext - 소문자 확장자
	 * @param header - 파일 앞부분
	 * @param length - header 중 실제로 읽은 길이
	 */
	public static boolean matchesSignature(String ext, byte[] header, int length) {
		if (ext == null || header == null) {
			return false;
		}
		switch (ext) {
			case "jpg":
			case "jpeg":
				return startsWith(header, length, 0xFF, 0xD8, 0xFF);
			case "png":
				return startsWith(header, length, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
			case "gif":
				return startsWithAscii(header, length, "GIF87a") || startsWithAscii(header, length, "GIF89a");
			case "pdf":
				return startsWithAscii(header, length, "%PDF-");
			case "docx":
			case "xlsx":
			case "pptx":
			case "hwpx":
				return startsWith(header, length, 0x50, 0x4B, 0x03, 0x04);
			case "doc":
			case "xls":
			case "ppt":
			case "hwp":
				return startsWith(header, length, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
			case "txt":
				// 텍스트 파일에는 NUL(0) 바이트가 없다. 있으면 바이너리 파일이다.
				for (int i = 0; i < Math.min(length, header.length); i++) {
					if (header[i] == 0) {
						return false;
					}
				}
				return true;
			default:
				return false;
		}
	}

	private static boolean startsWith(byte[] header, int length, int... signature) {
		if (length < signature.length || header.length < signature.length) {
			return false;
		}
		for (int i = 0; i < signature.length; i++) {
			if ((header[i] & 0xFF) != signature[i]) {
				return false;
			}
		}
		return true;
	}

	private static boolean startsWithAscii(byte[] header, int length, String text) {
		byte[] sig = text.getBytes(StandardCharsets.US_ASCII);
		if (length < sig.length || header.length < sig.length) {
			return false;
		}
		for (int i = 0; i < sig.length; i++) {
			if (header[i] != sig[i]) {
				return false;
			}
		}
		return true;
	}

	/** 새 저장 이름: UUID + 확장자 (BR-08) */
	public static String newStoredName(String ext) {
		return UUID.randomUUID() + "." + ext;
	}

	/** 저장 이름이 우리가 만드는 형식(UUID.확장자)인지 확인한다. 경로 조작(../ 등)을 막는 첫 번째 관문이다. */
	public static boolean isValidStoredName(String storedName) {
		return storedName != null && STORED_NAME.matcher(storedName).matches();
	}

	/**
	 * 다운로드 응답의 Content-Disposition 값. 항상 attachment(브라우저에서 열지 않고 저장)로 보낸다.
	 * 파일명에서 줄바꿈과 따옴표를 없애 응답 헤더를 조작하지 못하게 하고,
	 * 한글 같은 문자는 filename*(RFC 5987, UTF-8 퍼센트 인코딩)으로 보낸다.
	 */
	public static String contentDisposition(String originalName) {
		String clean = sanitizeFilename(originalName);
		if (clean.isEmpty()) {
			clean = "download";
		}
		StringBuilder ascii = new StringBuilder();
		for (char c : clean.toCharArray()) {
			ascii.append((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '-' ? c : '_');
		}
		return "attachment; filename=\"" + ascii + "\"; filename*=UTF-8''" + percentEncode(clean);
	}

	private static String percentEncode(String text) {
		StringBuilder sb = new StringBuilder();
		for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
			int v = b & 0xFF;
			boolean attrChar = (v >= 'A' && v <= 'Z') || (v >= 'a' && v <= 'z') || (v >= '0' && v <= '9')
					|| "!#$&+-.^_`|~".indexOf(v) >= 0;
			if (attrChar) {
				sb.append((char) v);
			} else {
				sb.append('%').append(String.format(Locale.ROOT, "%02X", v));
			}
		}
		return sb.toString();
	}

	/** 화면 표시용 크기: 512B, 1.5KB, 2.3MB */
	public static String sizeText(long bytes) {
		if (bytes < 1024) {
			return bytes + "B";
		}
		if (bytes < 1024L * 1024) {
			return String.format(Locale.ROOT, "%.1fKB", bytes / 1024.0);
		}
		return String.format(Locale.ROOT, "%.1fMB", bytes / (1024.0 * 1024));
	}

}

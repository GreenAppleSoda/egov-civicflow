package egovframework.civicflow.stat.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * 통계 조회·집계의 기간. 화면에서 받은 날짜 문자열(yyyy-MM-dd)을 안전한 기간으로 바로잡는다.
 * - 날짜 형식이 아니거나 비어 있으면 기본값을 쓴다. (끝 날짜는 어제, 시작 날짜는 끝 날짜 기준 30일 전)
 * - 오늘보다 뒤의 날짜는 무시한다.
 * - 시작이 끝보다 뒤이면 서로 바꾼다.
 * - 한 번에 최대 366일까지만 허용한다. 넘으면 끝 날짜 기준으로 시작 날짜를 당긴다.
 */
public final class StatPeriod {

	/** 한 번에 조회, 집계할 수 있는 최대 일수 */
	public static final int MAX_DAYS = 366;

	/** 기간을 지정하지 않았을 때 보여 줄 일수 */
	public static final int DEFAULT_DAYS = 30;

	private final LocalDate start;
	private final LocalDate end;

	private StatPeriod(LocalDate start, LocalDate end) {
		this.start = start;
		this.end = end;
	}

	public static StatPeriod of(String startText, String endText, LocalDate today) {
		LocalDate start = parse(startText);
		LocalDate end = parse(endText);

		if (start != null && start.isAfter(today)) {
			start = null;
		}
		if (end != null && end.isAfter(today)) {
			end = null;
		}

		if (end == null) {
			end = today.minusDays(1);
		}
		if (start == null) {
			start = end.minusDays(DEFAULT_DAYS - 1);
		}
		if (start.isAfter(end)) {
			LocalDate swap = start;
			start = end;
			end = swap;
		}
		if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_DAYS) {
			start = end.minusDays(MAX_DAYS - 1);
		}
		return new StatPeriod(start, end);
	}

	/** yyyy-MM-dd 형식만 인정한다. 비어 있거나 형식이 다르면 null */
	static LocalDate parse(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		try {
			return LocalDate.parse(text.trim());
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	public LocalDate getStart() {
		return start;
	}

	public LocalDate getEnd() {
		return end;
	}

	public String getStartText() {
		return start.toString();
	}

	public String getEndText() {
		return end.toString();
	}

}

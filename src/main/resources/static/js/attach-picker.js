/*
 * 첨부파일 선택 목록 (등록 화면과 수정 화면이 함께 쓴다).
 *
 * 브라우저의 파일 입력은 여러 개를 고르면 "파일 2개"로만 보여 주고, 다시 고르면 앞의 선택을 지워 버린다.
 * 그래서 고른 파일을 직접 목록으로 관리한다: 여러 번에 나눠 골라도 쌓이고, 하나씩 삭제할 수 있고, 이름은 한 줄에 하나씩 보인다.
 * DataTransfer로 숨겨진 파일 입력(#files)의 내용을 항상 이 목록과 같게 맞추므로, 서버로는 이 목록의 파일이 전송된다.
 * 파일 이름은 textContent로만 넣는다. (HTML로 해석되지 않는다.)
 * 개수, 크기, 형식은 여기서도 먼저 확인해 알려 주지만, 최종 검증은 서버가 한다.
 *
 * 화면 구성 (id와 data 속성으로 연결한다)
 *   #attachPicker  data-max-files(기본 3) data-max-size(기본 5MB) data-existing(이미 등록된 첨부파일 수, 등록 화면은 0)
 *   #files         숨겨진 파일 입력 (name="files")
 *   #filePickBtn   '파일 선택' 버튼
 *   #fileEmpty     '선택된 파일이 없습니다.' 문구
 *   #fileList      선택한 새 파일 목록
 *   input.js-attach-delete  수정 화면의 기존 파일 삭제 체크박스 (있을 때만). 눌린 상태는 줄(li)의 is-deleting 클래스로 표시한다.
 *   #deleteSummary 수정 화면의 '삭제 예정 N개' 문구 (없어도 된다)
 * 남은 자리 = 최대 개수 - (기존 파일 수 - 삭제 체크한 수). 새 파일은 이 안에서만 담을 수 있다.
 */
(function () {
	'use strict';

	var ALLOWED = ['jpg', 'jpeg', 'png', 'gif', 'pdf', 'txt', 'hwp', 'hwpx', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx'];

	// 화면에서 제출 직전에 한 번 더 확인할 수 있게 공개한다. (init 전에는 항상 통과)
	window.AttachPicker = { validate: function () { return null; } };

	function sizeText(bytes) {
		if (bytes < 1024) { return bytes + 'B'; }
		if (bytes < 1024 * 1024) { return (bytes / 1024).toFixed(1) + 'KB'; }
		return (bytes / (1024 * 1024)).toFixed(1) + 'MB';
	}

	function extensionOf(name) {
		var dot = name.lastIndexOf('.');
		return (dot <= 0 || dot === name.length - 1) ? '' : name.substring(dot + 1).toLowerCase();
	}

	function sameFile(a, b) {
		return a.name === b.name && a.size === b.size && a.lastModified === b.lastModified;
	}

	// 선택한 목록을 파일 입력에 되돌려 줄 수 있는 브라우저인지 확인한다.
	function canSync() {
		try { return !!new DataTransfer(); } catch (e) { return false; }
	}

	function init() {
		var input = document.getElementById('files');
		var pickBtn = document.getElementById('filePickBtn');
		var list = document.getElementById('fileList');
		var empty = document.getElementById('fileEmpty');
		if (!input || !pickBtn || !list || !empty) { return; }

		var root = document.getElementById('attachPicker') || input;
		var maxFiles = parseInt(root.getAttribute('data-max-files'), 10) || 3;
		var maxSize = parseInt(root.getAttribute('data-max-size'), 10) || 5 * 1024 * 1024;
		var existing = parseInt(root.getAttribute('data-existing'), 10) || 0;
		var deleteBoxes = Array.prototype.slice.call(document.querySelectorAll('input.js-attach-delete'));
		var deleteSummary = document.getElementById('deleteSummary');

		var syncable = canSync();
		var selected = [];
		var countMessage = '첨부파일은 최대 ' + maxFiles + '개까지 등록할 수 있습니다.';

		function checkedCount() {
			return deleteBoxes.filter(function (box) { return box.checked; }).length;
		}

		// 삭제를 선택한 줄을 표시하고('삭제 예정'), 선택한 개수를 알려 준다. 체크박스 모양에 기대지 않고 눈에 보이게 한다.
		function refreshDeleteState() {
			deleteBoxes.forEach(function (box) {
				var row = box.closest ? box.closest('li') : null;
				if (!row) { return; }
				if (box.checked) { row.classList.add('is-deleting'); } else { row.classList.remove('is-deleting'); }
			});
			if (deleteSummary) {
				var count = checkedCount();
				deleteSummary.textContent = count > 0 ? ('삭제 예정 ' + count + '개 · 수정을 저장하면 삭제됩니다.') : '';
				deleteSummary.style.display = count > 0 ? 'block' : 'none';
			}
		}

		// 새 파일을 담을 수 있는 자리 수
		function capacity() {
			return Math.max(0, maxFiles - (existing - checkedCount()));
		}

		function render() {
			list.textContent = '';
			empty.style.display = selected.length === 0 ? '' : 'none';
			selected.forEach(function (file, index) {
				var item = document.createElement('li');
				item.className = 'file-item';

				var name = document.createElement('span');
				name.className = 'file-name';
				name.textContent = file.name;
				item.appendChild(name);

				var size = document.createElement('span');
				size.className = 'file-size';
				size.textContent = sizeText(file.size);
				item.appendChild(size);

				if (syncable) {
					var remove = document.createElement('button');
					remove.type = 'button';
					remove.className = 'krds-btn small secondary file-remove';
					remove.textContent = '삭제';
					remove.setAttribute('aria-label', file.name + ' 삭제');
					remove.addEventListener('click', function () {
						selected.splice(index, 1);
						sync();
					});
					item.appendChild(remove);
				}
				list.appendChild(item);
			});
		}

		function sync() {
			if (syncable) {
				var dt = new DataTransfer();
				selected.forEach(function (file) { dt.items.add(file); });
				input.files = dt.files;
			}
			render();
		}

		pickBtn.addEventListener('click', function () { input.click(); });

		input.addEventListener('change', function () {
			var picked = Array.prototype.slice.call(input.files);

			// 오래된 브라우저: 고른 파일을 그대로 목록으로만 보여 준다.
			if (!syncable) {
				selected = picked;
				render();
				return;
			}

			var messages = [];
			function warn(text) { if (messages.indexOf(text) < 0) { messages.push(text); } }

			picked.forEach(function (file) {
				var alreadySelected = selected.some(function (s) { return sameFile(s, file); });
				if (alreadySelected) { return; }
				if (ALLOWED.indexOf(extensionOf(file.name)) < 0) {
					warn("'" + file.name + "' 파일은 올릴 수 없는 형식입니다.");
				} else if (file.size === 0) {
					warn("'" + file.name + "' 파일이 비어 있습니다.");
				} else if (file.size > maxSize) {
					warn("'" + file.name + "' 파일이 " + Math.floor(maxSize / (1024 * 1024)) + "MB를 넘습니다.");
				} else if (selected.length >= capacity()) {
					warn(countMessage);
				} else {
					selected.push(file);
				}
			});

			sync();
			if (messages.length > 0) { alert(messages.join('\n')); }
		});

		// 기존 파일의 삭제 체크를 풀어서 자리가 모자라게 되면 되돌린다.
		deleteBoxes.forEach(function (box) {
			box.addEventListener('change', function () {
				if (selected.length > capacity()) {
					box.checked = true;
					alert(countMessage + '\n새로 추가한 파일을 먼저 삭제해 주세요.');
				}
				refreshDeleteState();
			});
		});

		window.AttachPicker = {
			validate: function () {
				return (existing - checkedCount() + selected.length > maxFiles) ? countMessage : null;
			}
		};

		render();
		refreshDeleteState();   // 입력 오류로 화면이 다시 열렸을 때처럼 처음부터 체크되어 있는 경우도 표시한다.
	}

	if (document.readyState === 'loading') {
		document.addEventListener('DOMContentLoaded', init);
	} else {
		init();
	}
})();

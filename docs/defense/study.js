(() => {
  const local = location.protocol !== 'file:';
  const root = new URL('./', document.currentScript.src);
  const endpoint = (route) => new URL('api/' + route, root);

  function element(tag, value, className) {
    const node = document.createElement(tag);
    if (value !== undefined) node.textContent = value;
    if (className) node.className = className;
    return node;
  }

  function fileHash(path, line) {
    return '#file/' + path.split('/').map(encodeURIComponent).join('/') + (line ? '?line=' + line : '');
  }

  function fileLink(path, line) {
    return new URL('index.html' + fileHash(path, line), root).href;
  }

  function rawLink(path) {
    if (!local) return new URL('../../' + path.split('/').map(encodeURIComponent).join('/'), root).href;
    const url = endpoint('source');
    url.searchParams.set('path', path);
    return url.href;
  }

  async function catalog() {
    if (!local) return null;
    try {
      const response = await fetch(endpoint('catalog'));
      if (!response.ok) return null;
      return await response.json();
    } catch {
      return null;
    }
  }

  async function showSource(target, path, line = 1) {
    target.replaceChildren(element('p', 'Загружаем исходник…', 'muted'));
    try {
      const response = await fetch(rawLink(path));
      if (!response.ok) throw new Error();
      const lines = (await response.text()).split('\n');
      const selected = Math.min(Math.max(line, 1), lines.length);
      const from = Math.max(0, selected - 5);
      const to = Math.min(lines.length, selected + 35);
      const frame = element('pre', undefined, 'source-code');
      const code = element('code');
      frame.tabIndex = 0;
      frame.setAttribute('aria-label', 'Фрагмент исходника, строки ' + (from + 1) + '–' + to);
      for (let index = from; index < to; index++) {
        const row = element('span', undefined, 'source-line');
        const number = element('span', index + 1, 'line-number');
        number.setAttribute('aria-hidden', 'true');
        if (index + 1 === selected) row.classList.add('selected-line');
        row.append(number, lines[index] || ' ');
        code.append(row);
      }
      frame.append(code);
      target.replaceChildren(frame);
    } catch {
      target.replaceChildren(element('p', 'Предпросмотр исходника доступен через локальный сервер.', 'muted'));
    }
  }

  function lessonFor(path, name) {
    return window.DefenseLessons.find(lesson => lesson.path === path && lesson.name === name);
  }

  window.DefenseStudy = { element, fileHash, fileLink, rawLink, catalog, showSource, lessonFor, local };
})();

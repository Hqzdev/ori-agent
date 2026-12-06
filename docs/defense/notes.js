(async () => {
  const { element, fileHash, rawLink, catalog, showSource, lessonFor } = window.DefenseStudy;
  const snapshotData = JSON.parse(document.getElementById('catalog').textContent);
  const live = await catalog();
  const previousRecords = new Map(snapshotData.records.map(record => [record.path, record]));
  const records = live ? live.records.map(record => {
    const previous = previousRecords.get(record.path);
    const name = record.path.split('/').at(-1);
    const directory = record.path.split('/').slice(0, -1).join('/');
    const module = previous?.module || snapshotData.records.find(item => item.path.startsWith(directory + '/'))?.module || 'Корень и общие настройки';
    return {
      ...record, name, module, state: 'present',
      description: previous?.state !== 'deleted' && previous?.description ||
        (directory ? 'Файл в каталоге ' + directory + '.' : 'Файл в корне репозитория.'),
      evidence: record.symbols.length ? record.symbols : (previous?.evidence || []).filter(([line]) => !line),
    };
  }) : snapshotData.records;
  const revision = live ? live.revision + ' и текущие правки' : snapshotData.revision;
  const mode = document.getElementById('catalog-mode');
  mode.textContent = live
    ? 'Поиск использует файлы из Git и видит текущие правки.'
    : 'Открыт сохранённый каталог. Актуальные строки и предпросмотр доступны через python3 docs/defense/serve.py.';
  if (live) document.getElementById('state').closest('label').hidden = true;
  const [query, moduleSelect, state, count, results, pager, previous, next, pageLabel, focus, reset, snapshot] =
    ['query', 'module', 'state', 'count', 'results', 'pager', 'prev', 'next', 'page', 'file-focus', 'reset', 'snapshot']
      .map(id => document.getElementById(id));
  const formatter = new Intl.NumberFormat('ru-RU');
  const PAGE_SIZE = 30;
  const deletedCount = records.filter(record => record.state === 'deleted').length;
  const presentCount = records.length - deletedCount;
  const stateNames = { present: 'В рабочей копии', modified: 'Изменён локально', untracked: 'Новый локальный файл', deleted: 'Удалён из копии' };
  const currentModules = [...new Set(records.map(record => record.module))].sort((a, b) => a.localeCompare(b, 'ru'));
  const indexed = records.map(record => ({ ...record, searchable: [record.path, record.module, record.description, ...record.evidence.map(item => item[1])].join(' ').toLocaleLowerCase('ru') }));
  const byPath = new Map(indexed.map(record => [record.path, record]));
  const byName = new Map();
  for (const record of indexed) {
    if (!byName.has(record.name)) byName.set(record.name, []);
    byName.get(record.name).push(record);
  }
  let pageIndex = 0;

  function exactFile(path) {
    return byPath.get(path) ?? (path.includes('/') ? undefined : byName.get(path)?.find(record => record.state !== 'deleted'));
  }

  function link(label, href, className) {
    const anchor = element('a', label, className);
    anchor.href = href;
    return anchor;
  }

  for (const module of currentModules) {
    const option = element('option', module);
    option.value = module;
    moduleSelect.append(option);
  }
  snapshot.textContent = revision + ' · ' + formatter.format(presentCount) + ' файлов';
  for (const container of document.querySelectorAll('[data-files]')) {
    for (const path of container.dataset.files.split('|')) {
      const record = exactFile(path);
      if (record) container.append(link(record.name, fileHash(record.path)));
    }
  }

  function renderDescription(record, selectedLine, detailed = false) {
    const body = element('div', undefined, 'result-body');
    body.append(element('p', record.description));
    if (detailed) {
      const lesson = record.evidence.find(([line, name]) => line === selectedLine && lessonFor(record.path, name));
      if (lesson) body.append(renderLesson(lessonFor(record.path, lesson[1]), lesson[1]));
      const prepared = window.DefenseLessons.filter(item => item.path === record.path);
      if (prepared.length && !lesson) {
        const list = element('ul', undefined, 'lesson-list');
        for (const item of prepared) {
          const [line] = record.evidence.find(([, name]) => name === item.name || name.endsWith(' · ' + item.name)) || [];
          const row = element('li');
          if (line && live) row.append(link(item.name + '()', fileHash(record.path, line)));
          else row.append(renderLesson(item, item.name));
          list.append(row);
        }
        body.append(list);
      }
      if (record.preview) {
        const target = element('div');
        body.append(target);
        showSource(target, record.path, selectedLine);
      }
    }
    const controls = element('div', undefined, 'source-controls');
    if (!detailed) controls.append(link('Перейти к разбору', fileHash(record.path)));
    if (record.state !== 'deleted' && (!live || record.preview)) {
      const source = link('Открыть исходник целиком', rawLink(record.path), 'open-source');
      source.target = '_blank';
      source.rel = 'noopener';
      controls.append(source);
    }
    if (controls.childElementCount) body.append(controls);
    if (record.evidence.length) {
      const details = element('details', undefined, 'lesson-list');
      const list = element('ul', undefined, 'evidence');
      const all = detailed ? record.evidence : record.evidence.slice(0, 10);
      for (const [line, name] of all) {
        const row = element('li');
        if (line && live) row.append(link(name + ' · строка ' + line, fileHash(record.path, line)));
        else row.append(element('code', name), line ? ' · строка ' + line : '');
        list.append(row);
      }
      details.append(element('summary', 'Объявления и ориентиры (' + all.length + ')'), list);
      body.append(details);
    }
    return body;
  }

  function renderLesson(lesson, name) {
    const article = element('article', undefined, 'function-study');
    const followup = element('details');
    followup.append(element('summary', lesson.followup), element('p', lesson.check));
    article.append(element('h4', name + '()'), element('p', lesson.answer), followup);
    return article;
  }

  function renderResult(record, exact) {
    const card = element('details', undefined, 'result');
    const header = element('summary', record.name);
    header.append(element('small', record.path + ' · ' + stateNames[record.state]));
    const body = renderDescription(record);
    const match = record.evidence.find(([line, name]) => line && name.toLowerCase() === exact);
    if (live && match) body.prepend(link('Открыть ' + match[1] + ' на строке ' + match[0], fileHash(record.path, match[0]), 'open-source'));
    card.append(header, body);
    return card;
  }

  function render() {
    const exact = query.value.trim().toLocaleLowerCase('ru').replace(/\(\)$/, '');
    const words = exact.split(/\s+/).filter(Boolean);
    const matches = indexed.filter(record => (!moduleSelect.value || moduleSelect.value === record.module) &&
      (!state.value || (state.value === 'deleted') === (record.state === 'deleted')) &&
      words.every(word => record.searchable.includes(word)));
    const score = record => Number(record.name.toLowerCase() === exact) * 2 +
      Number(record.evidence.some(([, name]) => name.toLowerCase() === exact));
    if (exact) matches.sort((a, b) => score(b) - score(a));
    const numberOfPages = Math.ceil(matches.length / PAGE_SIZE);
    pageIndex = Math.min(pageIndex, Math.max(0, numberOfPages - 1));
    count.textContent = 'Найдено ' + formatter.format(matches.length) + ' · в каталоге ' + formatter.format(records.length) +
      (live ? '' : ' · удалено локально ' + formatter.format(deletedCount));
    results.replaceChildren(...matches.slice(pageIndex * PAGE_SIZE, (pageIndex + 1) * PAGE_SIZE).map(record => renderResult(record, exact)));
    if (!matches.length) results.append(element('p', 'Совпадений нет. Измени запрос или статус.'));
    pageLabel.textContent = 'Страница ' + (pageIndex + 1) + ' из ' + numberOfPages;
    previous.disabled = pageIndex === 0;
    next.disabled = pageIndex + 1 >= numberOfPages;
    pager.hidden = numberOfPages < 2;
  }

  function filter() {
    pageIndex = 0;
    focus.hidden = true;
    if (location.hash.startsWith('#file/')) history.replaceState(null, '', '#files');
    render();
  }

  function applyHash() {
    const hash = location.hash;
    focus.hidden = true;
    for (const anchor of document.querySelectorAll('.sidebar a')) {
      if (anchor.hash === hash || (anchor.hash === '#files' && hash.startsWith('#file/'))) anchor.setAttribute('aria-current', 'location');
      else anchor.removeAttribute('aria-current');
    }
    if (!hash.startsWith('#file/')) return;
    const [encodedPath, lineQuery = ''] = hash.slice(6).split('?');
    const line = Number(new URLSearchParams(lineQuery).get('line')) || undefined;
    let path;
    try { path = decodeURIComponent(encodedPath); }
    catch { return; }
    const record = exactFile(path);
    if (!record) return;
    focus.replaceChildren(element('h3', record.name), element('p', record.path + ' · ' + stateNames[record.state], 'path'), renderDescription(record, line, true));
    focus.hidden = false;
    focus.tabIndex = -1;
    focus.focus({ preventScroll: true });
    focus.scrollIntoView({ block: 'start' });
  }

  document.querySelector('.filters').addEventListener('submit', event => event.preventDefault());
  query.addEventListener('input', filter);
  moduleSelect.addEventListener('change', filter);
  state.addEventListener('change', filter);
  reset.addEventListener('click', () => {
    query.value = '';
    moduleSelect.value = '';
    state.value = 'present';
    filter();
    query.focus();
  });
  for (const [button, step] of [[previous, -1], [next, 1]]) {
    button.addEventListener('click', () => {
      pageIndex += step;
      render();
      count.scrollIntoView({ block: 'center' });
    });
  }
  window.addEventListener('hashchange', applyHash);
  window.addEventListener('keydown', event => {
    if (event.key !== '/' || event.metaKey || event.ctrlKey || event.altKey ||
      event.target.closest('input, select, textarea, [contenteditable]')) return;
    event.preventDefault();
    query.focus();
  });
  render();
  applyHash();
})();
